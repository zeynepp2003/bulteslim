package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.InvalidItemException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
public class ItemService {

    private static final ZoneId ISTANBUL =
            ZoneId.of("Europe/Istanbul");

    private final ItemRepository itemRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    public ItemService(
            ItemRepository itemRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate
    ) {
        this.itemRepository = itemRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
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
                    "Yalnızca aktif öğrenciler ilan oluşturabilir."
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