package com.bulteslim.delivery;

import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.claim.Claim;
import com.bulteslim.claim.ClaimPageResponse;
import com.bulteslim.claim.ClaimRepository;
import com.bulteslim.claim.ClaimResponse;
import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;
import com.bulteslim.user.Role;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Service
@Validated
public class DeliveryService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private final DeliveryRepository deliveryRepository;

    private final ClaimRepository claimRepository;

    private final ItemRepository itemRepository;

    private final ItemReceiptRepository receiptRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    public DeliveryService(
            DeliveryRepository deliveryRepository,
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            ItemReceiptRepository receiptRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate
    ) {

        this.deliveryRepository = deliveryRepository;
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.receiptRepository = receiptRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public DeliveryResponse deliver(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long claimId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid DeliveryRequest request
    ) {

        verifyStaffForUpdate(staffId);

        Long itemId = claimRepository
                .findItemIdById(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        Claim claim = claimRepository
                .findByIdForUpdate(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        verifyVersion(claim, expectedVersion);

        verifyDeliveryConditions(item, claim);

        verifyRecipient(claim.getClaimantId());

        Delivery delivery = new Delivery(
                item.getId(),
                claim.getId(),
                claim.getClaimantId(),
                staffId,
                request.notes()
        );

        Delivery savedDelivery =
                deliveryRepository.saveAndFlush(delivery);

        claim.complete();

        claimRepository.saveAndFlush(claim);

        item.deliver();

        itemRepository.saveAndFlush(item);

        auditLogService.logClaimCompletion(
                staffId,
                claim.getId()
        );

        auditLogService.logItemDelivery(
                staffId,
                item.getId()
        );

        auditLogService.logDeliveryCompletion(
                staffId,
                savedDelivery.getId(),
                item.getId(),
                claim.getId(),
                claim.getClaimantId()
        );

        return DeliveryResponse.from(savedDelivery);
    }

    @Transactional(readOnly = true)
    public ClaimPageResponse listPendingDeliveries(
            @NotNull @Positive Long staffId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyReadRole(staffId, Role.STAFF);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("reviewedAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Claim> claims = claimRepository
                .findPendingDeliveries(pageRequest);

        return ClaimPageResponse.from(
                claims.map(ClaimResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public DeliveryPageResponse listDeliveries(
            @NotNull @Positive Long staffId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyReadRole(staffId, Role.STAFF);

        Page<Delivery> deliveries = deliveryRepository
                .findAll(createPageRequest(page, size));

        return DeliveryPageResponse.from(
                deliveries.map(DeliveryResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public DeliveryPageResponse getMyDeliveries(
            @NotNull @Positive Long studentId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyReadRole(studentId, Role.STUDENT);

        Page<Delivery> deliveries = deliveryRepository
                .findByRecipientId(
                        studentId,
                        createPageRequest(page, size)
                );

        return DeliveryPageResponse.from(
                deliveries.map(DeliveryResponse::from)
        );
    }

    private void verifyDeliveryConditions(
            Item item,
            Claim claim
    ) {

        if (claim.getStatus() != ClaimStatus.APPROVED) {

            throw new InvalidClaimStateException(
                    "Yalnızca onaylanmış teslim talepleri "
                            + "için fiziksel teslim yapılabilir."
            );
        }

        if (!claim.getItemId().equals(item.getId())) {

            throw new InvalidClaimStateException(
                    "Teslim talebi ilgili ilana ait değildir."
            );
        }

        if (item.getItemType() != ItemType.FOUND) {

            throw new InvalidItemStateException(
                    "Yalnızca bulunan eşyalar "
                            + "teslim edilebilir."
            );
        }

        if (item.getStatus() != ItemStatus.RESERVED) {

            throw new InvalidItemStateException(
                    "Eşya teslim işlemine uygun durumda değildir."
            );
        }

        if (!receiptRepository.existsByItemId(
                item.getId()
        )) {

            throw new InvalidItemStateException(
                    "Eşyanın teslim alma kaydı bulunmamaktadır."
            );
        }

        if (deliveryRepository.existsByItemId(item.getId())
                || deliveryRepository.existsByClaimId(
                        claim.getId()
                )) {

            throw new InvalidItemStateException(
                    "Bu eşya daha önce teslim edilmiştir."
            );
        }
    }

    private void verifyVersion(
            Claim claim,
            Long expectedVersion
    ) {

        if (claim.getVersion() != expectedVersion) {

            throw new OptimisticLockingFailureException(
                    "Teslim talebi başka bir işlem "
                            + "tarafından güncellendi."
            );
        }
    }

    private void verifyStaffForUpdate(Long staffId) {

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
                    "Fiziksel teslim işlemi için "
                            + "aktif görevli yetkisi gereklidir."
            );
        }
    }

    private void verifyRecipient(Long recipientId) {

        boolean valid = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STUDENT'
                FOR SHARE
                """,
                Long.class,
                recipientId
        ).isEmpty();

        if (!valid) {

            throw new InvalidClaimStateException(
                    "Teslim alan kişi aktif bir öğrenci olmalıdır."
            );
        }
    }

    private void verifyReadRole(
            Long userId,
            Role requiredRole
    ) {

        List<String> roles = jdbcTemplate.queryForList(
                """
                SELECT role
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                """,
                String.class,
                userId
        );

        if (roles.isEmpty()
                || !requiredRole.name().equals(roles.get(0))) {

            throw new AccessDeniedException(
                    "Bu işlem için gerekli yetkiye "
                            + "sahip değilsiniz."
            );
        }
    }

    private PageRequest createPageRequest(
            int page,
            int size
    ) {

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("deliveredAt"),
                        Sort.Order.desc("id")
                )
        );
    }
}