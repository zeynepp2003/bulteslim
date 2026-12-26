package com.bulteslim.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemService;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;
import com.bulteslim.item.RemoveItemRequest;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.validation.ConstraintViolationException;

@Transactional
@DisplayName("Teslim talebi değerlendirme servis entegrasyon testleri")
class ClaimReviewServiceIT extends ClaimFixture {

    @Autowired
    private ClaimReviewService reviewService;

    @Autowired
    private ItemService itemService;

    private ClaimResponse approve(Claim claim) {

        return reviewService.approveClaim(
                staff.getId(),
                claim.getId(),
                claim.getVersion()
        );
    }

    private ClaimResponse reject(Claim claim) {

        return reviewService.rejectClaim(
                staff.getId(),
                claim.getId(),
                claim.getVersion(),
                new RejectClaimRequest(REJECTION_REASON)
        );
    }

    private Claim reload(Long id) {

        manager.clear();

        return claimRepository.findById(id)
                .orElseThrow();
    }

    private Item reloadItem() {

        manager.clear();

        return itemRepository.findById(found.getId())
                .orElseThrow();
    }

    private long auditCount(
            String entityType,
            Long id,
            String action
    ) {

        Long count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = ?
                    AND entity_id = ?
                    AND action = ?
                """,
                Long.class,
                entityType,
                id,
                action
        );

        return count == null ? 0L : count;
    }

    private void removeItem() {

        Item current = reloadItem();

        itemService.removeItemByStaff(
                staff.getId(),
                current.getId(),
                current.getVersion(),
                new RemoveItemRequest(
                        "İlan bilgilerinin uygunsuz olması nedeniyle."
                )
        );
    }

    @Test
    @DisplayName("FR-55 Görevli bekleyen talebi onaylayabilmeli")
    void shouldApprovePendingClaim() {

        Claim claim = saveClaim();

        ClaimResponse response = approve(claim);

        assertThat(response.id()).isEqualTo(claim.getId());

        assertThat(response.status())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(response.reviewedBy())
                .isEqualTo(staff.getId());

        assertThat(response.reviewedAt()).isNotNull();

        assertThat(response.rejectionReason()).isNull();

        assertThat(response.cancelledAt()).isNull();

        assertThat(response.version()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Onay veritabanına kaydedilmeli")
    void shouldPersistApproval() {

        Claim claim = saveClaim();

        approve(claim);

        Claim saved = reload(claim.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(saved.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(saved.getReviewedAt()).isNotNull();

        assertThat(saved.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-68 Onaylanan ilan RESERVED olmalı")
    void shouldReserveItemAfterApproval() {

        long previousVersion = found.getVersion();

        Claim claim = saveClaim();

        approve(claim);

        Item item = reloadItem();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertThat(item.getVersion())
                .isEqualTo(previousVersion + 1);
    }

    @Test
    @DisplayName("Onay fiziksel teslim anlamına gelmemeli")
    void shouldNotCompletePhysicalDelivery() {

        Claim claim = saveClaim();

        approve(claim);

        assertThat(reloadItem().getStatus())
                .isNotEqualTo(ItemStatus.DELIVERED);

        assertThat(reload(claim.getId()).getStatus())
                .isNotEqualTo(ClaimStatus.COMPLETED);
    }

    @Test
    @DisplayName("FR-60 Diğer bekleyen talep otomatik reddedilmeli")
    void shouldRejectOtherPendingClaims() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        approve(first);

        Claim approved = reload(first.getId());

        Claim rejected = reload(second.getId());

        assertThat(approved.getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(rejected.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(rejected.getRejectionReason())
                .isEqualTo(
                        ClaimReviewService.OTHER_CLAIM_APPROVED_REASON
                );

        assertThat(rejected.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(rejected.getReviewedAt()).isNotNull();

        assertThat(rejected.getVersion()).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 10})
    @DisplayName("Tüm diğer bekleyen talepler otomatik reddedilmeli")
    void shouldRejectAllOtherPendingClaims(int count) {

        Claim selected = saveClaim();

        for (int i = 0; i < count; i++) {

            AppUser user = createUser(Role.STUDENT);

            saveClaim(user.getId());
        }

        approve(selected);

        manager.clear();

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isEqualTo(1L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.REJECTED
                )
        ).isEqualTo((long) count);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isZero();
    }

    @Test
    @DisplayName("Önceden reddedilmiş talebin gerekçesi korunmalı")
    void shouldPreservePreviousRejection() {

        Claim previous = saveClaim();

        previous.reject(
                otherStaff.getId(),
                REJECTION_REASON
        );

        claimRepository.saveAndFlush(previous);

        Claim selected = saveClaim();

        approve(selected);

        Claim saved = reload(previous.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(saved.getRejectionReason())
                .isEqualTo(REJECTION_REASON);

        assertThat(saved.getReviewedBy())
                .isEqualTo(otherStaff.getId());

        assertThat(saved.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("İptal edilmiş talepler korunmalı")
    void shouldPreserveCancelledClaims() {

        Claim previous = saveClaim();

        previous.cancel();

        claimRepository.saveAndFlush(previous);

        Claim selected = saveClaim();

        approve(selected);

        Claim saved = reload(previous.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(saved.getCancelledAt()).isNotNull();

        assertThat(saved.getReviewedBy()).isNull();

        assertThat(saved.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-56 Görevli talebi reddedebilmeli")
    void shouldRejectPendingClaim() {

        Claim claim = saveClaim();

        ClaimResponse response = reject(claim);

        assertThat(response.status())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(response.rejectionReason())
                .isEqualTo(REJECTION_REASON);

        assertThat(response.reviewedBy())
                .isEqualTo(staff.getId());

        assertThat(response.reviewedAt()).isNotNull();

        assertThat(response.cancelledAt()).isNull();

        assertThat(response.version()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-71 Manuel ret ilan durumunu değiştirmemeli")
    void shouldPreserveItemAfterRejection() {

        long version = found.getVersion();

        reject(saveClaim());

        Item saved = reloadItem();

        assertThat(saved.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(saved.getVersion()).isEqualTo(version);
    }

    @Test
    @DisplayName("Manuel ret diğer bekleyen talepleri etkilememeli")
    void shouldPreserveOtherPendingClaims() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        reject(first);

        Claim pending = reload(second.getId());

        assertThat(pending.getStatus())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(pending.getReviewedAt()).isNull();

        assertThat(pending.getRejectionReason()).isNull();

        assertThat(pending.getVersion()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 100, 499, 500})
    @DisplayName("Geçerli ret gerekçesi sınırları kabul edilmeli")
    void shouldAcceptValidReasonLength(int length) {

        Claim claim = saveClaim();

        String reason = "a".repeat(length);

        ClaimResponse response = reviewService.rejectClaim(
                staff.getId(),
                claim.getId(),
                claim.getVersion(),
                new RejectClaimRequest(reason)
        );

        assertThat(response.rejectionReason())
                .isEqualTo(reason);

        assertThat(reload(claim.getId()).getRejectionReason())
                .isEqualTo(reason);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 8, 9, 501, 502})
    @DisplayName("Geçersiz ret gerekçesi sınırları reddedilmeli")
    void shouldRejectInvalidReasonLength(int length) {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        claim.getId(),
                        claim.getVersion(),
                        new RejectClaimRequest(
                                "a".repeat(length)
                        )
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("NULL ret isteği reddedilmeli")
    void shouldRejectNullRequest() {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        claim.getId(),
                        0L,
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL ret gerekçesi reddedilmeli")
    void shouldRejectNullReason() {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        claim.getId(),
                        0L,
                        new RejectClaimRequest(null)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("BR-63 Yetkisiz roller talep onaylayamamalı")
    void shouldRejectUnauthorizedApproval(Role role) {

        AppUser user = createUser(role);

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        user.getId(),
                        claim.getId(),
                        0L
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Yetkisiz roller talep reddedememeli")
    void shouldRejectUnauthorizedRejection(Role role) {

        AppUser user = createUser(role);

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        user.getId(),
                        claim.getId(),
                        0L,
                        new RejectClaimRequest(REJECTION_REASON)
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Pasif görevli onay yapamamalı")
    void shouldRejectInactiveStaffApproval() {

        Claim claim = saveClaim();

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif görevli ret yapamamalı")
    void shouldRejectInactiveStaffRejection() {

        Claim claim = saveClaim();

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertThatThrownBy(() -> reject(claim))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan görevli onay yapamamalı")
    void shouldRejectMissingStaff() {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        Long.MAX_VALUE,
                        claim.getId(),
                        0L
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("BR-65 Pasif öğrencinin talebi onaylanamamalı")
    void shouldRejectInactiveClaimant() {

        Claim claim = saveClaim();

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(InvalidClaimStateException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci rolünü kaybeden talep sahibi onaylanamamalı")
    void shouldRejectChangedClaimantRole(Role role) {

        Claim claim = saveClaim();

        claimant.changeRole(role);

        userRepository.saveAndFlush(claimant);

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("FR-67 Teslim alma kaydı olmadan onay yapılamamalı")
    void shouldRequireReceiptBeforeApproval() {

        Claim claim = saveClaim();

        jdbc.update(
                "DELETE FROM item_receipts WHERE item_id = ?",
                found.getId()
        );

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(InvalidClaimStateException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Olmayan talep onaylanamamalı")
    void shouldRejectMissingClaimApproval() {

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        Long.MAX_VALUE,
                        0L
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @Test
    @DisplayName("Olmayan talep reddedilememeli")
    void shouldRejectMissingClaimRejection() {

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        Long.MAX_VALUE,
                        0L,
                        new RejectClaimRequest(REJECTION_REASON)
                )
        ).isInstanceOf(ClaimNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz talep kimliği reddedilmeli")
    void shouldRejectInvalidClaimId(Long id) {

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        id,
                        0L
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz görevli kimliği reddedilmeli")
    void shouldRejectInvalidStaffId(Long id) {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        id,
                        claim.getId(),
                        0L
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL sürümle onay yapılamamalı")
    void shouldRejectNullApprovalVersion() {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        claim.getId(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, -10L})
    @DisplayName("Negatif sürümle onay yapılamamalı")
    void shouldRejectNegativeVersion(Long version) {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        claim.getId(),
                        version
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Eski sürümle onay engellenmeli")
    void shouldRejectStaleApproval() {

        Claim claim = saveClaim();

        long version = claim.getVersion();

        reject(claim);

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        claim.getId(),
                        version
                )
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );
    }

    @Test
    @DisplayName("Eski sürümle ret engellenmeli")
    void shouldRejectStaleRejection() {

        Claim claim = saveClaim();

        long version = claim.getVersion();

        approve(claim);

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        claim.getId(),
                        version,
                        new RejectClaimRequest(REJECTION_REASON)
                )
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );
    }

    @Test
    @DisplayName("BR-74 Onaylanmış talep yeniden onaylanamamalı")
    void shouldRejectRepeatedApproval() {

        Claim claim = saveClaim();

        ClaimResponse approved = approve(claim);

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        approved.id(),
                        approved.version()
                )
        ).isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("BR-74 Reddedilmiş talep onaylanamamalı")
    void shouldRejectApprovalAfterRejection() {

        Claim claim = saveClaim();

        ClaimResponse rejected = reject(claim);

        assertThatThrownBy(
                () -> reviewService.approveClaim(
                        staff.getId(),
                        rejected.id(),
                        rejected.version()
                )
        ).isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("BR-74 İptal edilmiş talep değerlendirilememeli")
    void shouldRejectCancelledClaim() {

        Claim claim = saveClaim();

        claim.cancel();

        claimRepository.saveAndFlush(claim);

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("Tamamlanan talep yeniden değerlendirilememeli")
    void shouldRejectCompletedClaim() {

        Claim claim = saveClaim();

        claim.approve(staff.getId());

        claimRepository.saveAndFlush(claim);

        claim.complete();

        claimRepository.saveAndFlush(claim);

        assertThatThrownBy(() -> reject(claim))
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("FR-59 Başka onaylı talep varken onay engellenmeli")
    void shouldPreventSecondApprovedClaim() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        first.approve(staff.getId());

        claimRepository.saveAndFlush(first);

        assertThatThrownBy(() -> approve(second))
                .isInstanceOf(InvalidClaimStateException.class);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ACTIVE", "RESERVED", "DELIVERED"
    })
    @DisplayName("Uygun olmayan ilan durumunda onay engellenmeli")
    void shouldRejectInvalidItemStatus(String status) {

        Claim claim = saveClaim();

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                status,
                found.getId()
        );

        manager.clear();

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(InvalidClaimStateException.class);
    }

    @Test
    @DisplayName("BR-38 İlan kaldırılınca bekleyen talep reddedilmeli")
    void shouldRejectClaimsWhenItemRemoved() {

        Claim claim = saveClaim();

        removeItem();

        Claim rejected = reload(claim.getId());

        assertThat(rejected.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(rejected.getRejectionReason())
                .isEqualTo(
                        ClaimReviewService.ITEM_REMOVED_REASON
                );

        assertThat(rejected.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(rejected.getReviewedAt()).isNotNull();

        assertThat(reloadItem().getStatus())
                .isEqualTo(ItemStatus.REMOVED);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 10})
    @DisplayName("BR-38 İlan kaldırılınca tüm bekleyen talepler reddedilmeli")
    void shouldRejectAllClaimsWhenItemRemoved(int count) {

        for (int i = 0; i < count; i++) {

            AppUser user = createUser(Role.STUDENT);

            saveClaim(user.getId());
        }

        removeItem();

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.REJECTED
                )
        ).isEqualTo((long) count);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isZero();
    }

    @Test
    @DisplayName("BR-38 İlan kaldırılınca teslim alma geçmişi korunmalı")
    void shouldPreserveReceiptAfterRemoval() {

        saveClaim();

        removeItem();

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("Talebi olmayan ilan kaldırılabilmeli")
    void shouldRemoveItemWithoutClaims() {

        removeItem();

        assertThat(reloadItem().getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isZero();
    }

    @Test
    @DisplayName("Aktif ilan kaldırılabilmeli")
    void shouldRemoveActiveItemWithoutClaims() {

        Item active = createItem(ItemType.FOUND);

        itemService.removeItemByStaff(
                staff.getId(),
                active.getId(),
                active.getVersion(),
                new RemoveItemRequest(REJECTION_REASON)
        );

        manager.clear();

        Item removed = itemRepository
                .findById(active.getId())
                .orElseThrow();

        assertThat(removed.getStatus())
                .isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Kaldırılmamış ilan için otomatik ret engellenmeli")
    void shouldPreventPrematureAutomaticRejection() {

        Claim claim = saveClaim();

        assertThatThrownBy(
                () -> reviewService.rejectClaimsForRemovedItem(
                        staff.getId(),
                        found.getId()
                )
        ).isInstanceOf(InvalidClaimStateException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Kaldırma önceden iptal edilmiş talepleri değiştirmemeli")
    void shouldPreserveCancelledClaimAfterRemoval() {

        Claim claim = saveClaim();

        claim.cancel();

        claimRepository.saveAndFlush(claim);

        removeItem();

        Claim saved = reload(claim.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ClaimStatus.CANCELLED);

        assertThat(saved.getCancelledAt()).isNotNull();

        assertThat(saved.getReviewedBy()).isNull();
    }

    @Test
    @DisplayName("Onay denetim kaydı oluşturmalı")
    void shouldAuditApproval() {

        Claim claim = saveClaim();

        approve(claim);

        assertThat(
                auditCount(
                        "CLAIM",
                        claim.getId(),
                        "CLAIM_APPROVED"
                )
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("Rezervasyon denetim kaydı oluşturmalı")
    void shouldAuditReservation() {

        approve(saveClaim());

        assertThat(
                auditCount(
                        "ITEM",
                        found.getId(),
                        "ITEM_STATUS_CHANGED"
                )
        ).isEqualTo(1L);

        Boolean valid = jdbc.queryForObject(
                """
                SELECT old_value ->> 'status' = 'RECEIVED'
                    AND new_value ->> 'status' = 'RESERVED'
                    AND actor_id = ?
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND action = 'ITEM_STATUS_CHANGED'
                """,
                Boolean.class,
                staff.getId(),
                found.getId()
        );

        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Manuel ret denetim kaydında ayırt edilmeli")
    void shouldAuditManualRejection() {

        Claim claim = saveClaim();

        reject(claim);

        Boolean valid = jdbc.queryForObject(
                """
                SELECT new_value ->> 'automatic' = 'false'
                    AND new_value ->> 'status' = 'REJECTED'
                    AND old_value ->> 'status' = 'PENDING'
                    AND actor_id = ?
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = 'CLAIM_REJECTED'
                """,
                Boolean.class,
                staff.getId(),
                claim.getId()
        );

        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Otomatik ret denetim kaydında ayırt edilmeli")
    void shouldAuditAutomaticRejection() {

        Claim selected = saveClaim();

        Claim other = saveClaim(secondClaimant.getId());

        approve(selected);

        Boolean valid = jdbc.queryForObject(
                """
                SELECT new_value ->> 'automatic' = 'true'
                    AND new_value ->> 'status' = 'REJECTED'
                    AND actor_id = ?
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = 'CLAIM_REJECTED'
                """,
                Boolean.class,
                staff.getId(),
                other.getId()
        );

        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("Sahiplik açıklaması denetim kayıtlarına sızmamalı")
    void shouldProtectOwnershipDescription() {

        Claim approved = saveClaim();

        Claim rejected = saveClaim(secondClaimant.getId());

        approve(approved);

        java.util.List<String> logs = jdbc.queryForList(
                """
                SELECT CONCAT(
                    old_value::text,
                    new_value::text,
                    description
                )
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id IN (?, ?)
                """,
                String.class,
                approved.getId(),
                rejected.getId()
        );

        assertThat(logs).hasSize(2);

        assertThat(logs).allSatisfy(
                log -> assertThat(log)
                        .doesNotContain(DESCRIPTION)
                        .doesNotContain("ownershipDescription")
                        .doesNotContain("ownership_description")
        );
    }
}