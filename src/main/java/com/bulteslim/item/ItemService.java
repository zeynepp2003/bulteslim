package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.claim.ClaimReviewService;
import com.bulteslim.exception.InvalidItemException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.exception.StaleItemVersionException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
@Service
@Validated
public class ItemService {

    private static final ZoneId ISTANBUL =
            ZoneId.of("Europe/Istanbul");

      private final ItemRepository itemRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    private final ClaimReviewService claimReviewService;

    @PersistenceContext
    private EntityManager entityManager;

    public ItemService(
            ItemRepository itemRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate,
            ClaimReviewService claimReviewService
    ) {

        this.itemRepository = itemRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.claimReviewService = claimReviewService;
    }

    @Transactional
    public ItemResponse createItem(
            @NotNull @Positive Long userId,
            @NotNull @Valid ItemRequest request
    ) {

        verifyStudent(userId);

        validateEventDate(request.eventDate());

        validateCategory(request.categoryId());

        validateLocation(request.locationId());

        Item item = new Item(
                request.title(),
                request.description(),
                request.itemType(),
                request.categoryId(),
                request.locationId(),
                userId,
                request.eventDate()
        );

        Item savedItem = itemRepository.saveAndFlush(item);

        auditLogService.logItemCreation(
                userId,
                savedItem.getId(),
                savedItem.getItemType().name()
        );

        return ItemResponse.from(savedItem);
    }
        @Transactional
    public ItemResponse updateItem(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid UpdateItemRequest request
    ) {

        verifyStudent(userId);

        Item item = findItem(itemId);

        verifyOwnership(item, userId);

        verifyVersion(item, expectedVersion);

        validateEventDate(request.eventDate());

        validateCategory(request.categoryId());

        validateLocation(request.locationId());

        long previousVersion = item.getVersion();

        item.update(
                request.title(),
                request.description(),
                request.categoryId(),
                request.locationId(),
                request.eventDate()
        );

        Item updatedItem = itemRepository.saveAndFlush(item);
        entityManager.refresh(updatedItem);

        if (updatedItem.getVersion() != previousVersion) {

            auditLogService.logItemUpdate(
                    userId,
                    updatedItem.getId(),
                    previousVersion,
                    updatedItem.getVersion()
            );
        }

        return ItemResponse.from(updatedItem);
    }

    @Transactional
    public void removeOwnItem(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId,
            @NotNull @PositiveOrZero Long expectedVersion
    ) {

        verifyStudent(userId);

        Item item = findItem(itemId);

        verifyOwnership(item, userId);

        verifyVersion(item, expectedVersion);

        ItemStatus previousStatus = item.getStatus();

        item.removeByOwner();

        itemRepository.saveAndFlush(item);

        auditLogService.logItemRemoval(
                userId,
                itemId,
                previousStatus,
                null
        );
    }

    @Transactional
    public ItemResponse closeItem(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId,
            @NotNull @PositiveOrZero Long expectedVersion
    ) {

        verifyStudent(userId);

        Item item = findItem(itemId);

        verifyOwnership(item, userId);

        verifyVersion(item, expectedVersion);

        item.close();

        Item updatedItem = itemRepository.saveAndFlush(item);
        entityManager.refresh(updatedItem);

        auditLogService.logItemClosure(
                userId,
                itemId
        );

        return ItemResponse.from(updatedItem);
    }

        @Transactional
    public ItemResponse removeItemByStaff(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long itemId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid RemoveItemRequest request
    ) {

        verifyStaff(staffId);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        verifyVersion(item, expectedVersion);

        ItemStatus previousStatus = item.getStatus();

        item.removeByStaff(
                staffId,
                request.reason()
        );

        Item updatedItem =
                itemRepository.saveAndFlush(item);

        entityManager.refresh(updatedItem);

        claimReviewService.rejectClaimsForRemovedItem(
                staffId,
                itemId
        );

        auditLogService.logItemRemoval(
                staffId,
                itemId,
                previousStatus,
                request.reason()
        );

        return ItemResponse.from(updatedItem);
    }

    private Item findItem(Long itemId) {

        return itemRepository.findById(itemId)
                .orElseThrow(ItemNotFoundException::new);
    }

    private void verifyOwnership(
            Item item,
            Long userId
    ) {

        if (!item.getOwnerId().equals(userId)) {

            throw new AccessDeniedException(
                    "Yalnızca kendi ilanlarınız üzerinde "
                            + "işlem gerçekleştirebilirsiniz."
            );
        }
    }

    private void verifyVersion(
            Item item,
            Long expectedVersion
    ) {

        if (item.getVersion() != expectedVersion) {

            throw new StaleItemVersionException();
        }
    }

    private void verifyStaff(Long staffId) {

        boolean authorized = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STAFF'
                FOR SHARE
                """,
                Long.class,
                staffId
        ).isEmpty();

        if (!authorized) {

            throw new AccessDeniedException(
                    "Bu işlem için aktif görevli yetkisi gereklidir."
            );
        }
    }

    private void verifyStudent(Long userId) {

        boolean authorized = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STUDENT'
                FOR SHARE
                """,
                Long.class,
                userId
        ).isEmpty();

        if (!authorized) {
            throw new AccessDeniedException(
                    "Bu işlem için aktif öğrenci yetkisi gereklidir."
            );
        }
    }

    private void validateEventDate(LocalDate eventDate) {

        if (eventDate.isAfter(LocalDate.now(ISTANBUL))) {
            throw new InvalidItemException(
                    "Olay tarihi gelecekte olamaz."
            );
        }
    }

    private void validateCategory(Long categoryId) {

        boolean valid = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM categories
                WHERE id = ?
                    AND is_active = TRUE
                FOR SHARE
                """,
                Long.class,
                categoryId
        ).isEmpty();

        if (!valid) {
            throw new InvalidItemException(
                    "Geçerli ve aktif bir kategori seçilmelidir."
            );
        }
    }

    private void validateLocation(Long locationId) {

        boolean valid = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM locations
                WHERE id = ?
                    AND is_active = TRUE
                FOR SHARE
                """,
                Long.class,
                locationId
        ).isEmpty();

        if (!valid) {
            throw new InvalidItemException(
                    "Geçerli ve aktif bir konum seçilmelidir."
            );
        }
    }
}