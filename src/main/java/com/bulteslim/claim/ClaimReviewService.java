package com.bulteslim.claim;

import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.delivery.ItemReceiptRepository;
import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Service
@Validated
public class ClaimReviewService {

    public static final String OTHER_CLAIM_APPROVED_REASON =
            "İlgili eşya için başka bir teslim talebi onaylanmıştır.";

    public static final String ITEM_REMOVED_REASON =
            "İlgili ilan görevli tarafından yayından kaldırılmıştır.";

    private final ClaimRepository claimRepository;

    private final ItemRepository itemRepository;

    private final ItemReceiptRepository receiptRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    private final EntityManager entityManager;

    public ClaimReviewService(
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            ItemReceiptRepository receiptRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager
    ) {

        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.receiptRepository = receiptRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
    }

    @Transactional
    public ClaimResponse approveClaim(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long claimId,
            @NotNull @PositiveOrZero Long expectedVersion
    ) {

        verifyStaff(staffId);

        Item item = lockItemForClaim(claimId);

        Claim claim = lockClaim(claimId);

        verifyVersion(claim, expectedVersion);

        verifyPending(claim);

        verifyApprovalConditions(item, claim);

        claim.approve(staffId);

        Claim approved =
                claimRepository.saveAndFlush(claim);

        entityManager.refresh(approved);

        auditLogService.logClaimApproval(
                staffId,
                approved.getId()
        );

        rejectPendingClaims(
                staffId,
                item.getId(),
                OTHER_CLAIM_APPROVED_REASON
        );

        item.reserve();

        itemRepository.saveAndFlush(item);

        auditLogService.logItemReservation(
                staffId,
                item.getId()
        );

        return ClaimResponse.from(approved);
    }

    @Transactional
    public ClaimResponse rejectClaim(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long claimId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid RejectClaimRequest request
    ) {

        verifyStaff(staffId);

        Item item = lockItemForClaim(claimId);

        Claim claim = lockClaim(claimId);

        verifyVersion(claim, expectedVersion);

        verifyPending(claim);

        verifyReviewableItem(item);

        claim.reject(
                staffId,
                request.reason()
        );

        Claim rejected =
                claimRepository.saveAndFlush(claim);

        entityManager.refresh(rejected);

        auditLogService.logClaimRejection(
                staffId,
                rejected.getId(),
                false
        );

        return ClaimResponse.from(rejected);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void rejectClaimsForRemovedItem(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long itemId
    ) {

        verifyStaff(staffId);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        if (item.getStatus() != ItemStatus.REMOVED) {

            throw new InvalidClaimStateException(
                    "İlan kaldırılmadan teslim talepleri "
                            + "otomatik reddedilemez."
            );
        }

        rejectPendingClaims(
                staffId,
                itemId,
                ITEM_REMOVED_REASON
        );
    }

    private void rejectPendingClaims(
            Long staffId,
            Long itemId,
            String reason
    ) {

        List<Claim> pendingClaims = claimRepository
                .findByItemIdAndStatusOrderByIdAsc(
                        itemId,
                        ClaimStatus.PENDING
                );

        for (Claim pending : pendingClaims) {

            pending.reject(
                    staffId,
                    reason
            );

            auditLogService.logClaimRejection(
                    staffId,
                    pending.getId(),
                    true
            );
        }

        if (!pendingClaims.isEmpty()) {

            entityManager.flush();
        }
    }

    private Item lockItemForClaim(Long claimId) {

        Long itemId = claimRepository
                .findItemIdById(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        return itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);
    }

    private Claim lockClaim(Long claimId) {

        return claimRepository
                .findByIdForUpdate(claimId)
                .orElseThrow(ClaimNotFoundException::new);
    }

    private void verifyApprovalConditions(
            Item item,
            Claim claim
    ) {

        verifyReviewableItem(item);

        if (!receiptRepository.existsByItemId(
                item.getId()
        )) {

            throw new InvalidClaimStateException(
                    "Eşyanın teslim alma kaydı bulunmamaktadır."
            );
        }

        verifyActiveClaimant(
                claim.getClaimantId()
        );

        boolean approvedExists = claimRepository
                .existsByItemIdAndStatus(
                        item.getId(),
                        ClaimStatus.APPROVED
                );

        if (approvedExists) {

            throw new InvalidClaimStateException(
                    "Bu eşya için daha önce bir teslim "
                            + "talebi onaylanmıştır."
            );
        }
    }

    private void verifyReviewableItem(Item item) {

        if (item.getItemType() != ItemType.FOUND) {

            throw new InvalidClaimStateException(
                    "Yalnızca bulunan eşya talepleri "
                            + "değerlendirilebilir."
            );
        }

        if (item.getStatus() != ItemStatus.RECEIVED) {

            throw new InvalidClaimStateException(
                    "İlan teslim talebi değerlendirmesine "
                            + "uygun durumda değildir."
            );
        }
    }

    private void verifyPending(Claim claim) {

        if (claim.getStatus() != ClaimStatus.PENDING) {

            throw new InvalidClaimStateException(
                    "Yalnızca bekleyen teslim talepleri "
                            + "değerlendirilebilir."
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
                    "Bu işlem için aktif görevli "
                            + "yetkisi gereklidir."
            );
        }
    }

    private void verifyActiveClaimant(Long claimantId) {

        boolean activeStudent = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STUDENT'
                FOR SHARE
                """,
                Long.class,
                claimantId
        ).isEmpty();

        if (!activeStudent) {

            throw new InvalidClaimStateException(
                    "Talep sahibi aktif bir öğrenci olmalıdır."
            );
        }
    }
}