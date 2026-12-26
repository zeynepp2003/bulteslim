package com.bulteslim.claim;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.bulteslim.item.Item;
import com.bulteslim.item.ItemService;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.RemoveItemRequest;

@DisplayName("Teslim talebi değerlendirme rollback testleri")
class ClaimReviewRollbackIT extends ClaimTransactionFixture {

    @Autowired
    private ClaimReviewService reviewService;

    @Autowired
    private ItemService itemService;

    private Map<String, Object> readClaim(Long id) {

        return jdbc.queryForMap(
                """
                SELECT id,
                    item_id,
                    claimant_id,
                    ownership_description,
                    status,
                    rejection_reason,
                    reviewed_by,
                    reviewed_at,
                    cancelled_at,
                    created_at,
                    updated_at,
                    version
                FROM claims
                WHERE id = ?
                """,
                id
        );
    }

    private Map<String, Object> readItem() {

        return jdbc.queryForMap(
                """
                SELECT id,
                    status,
                    version,
                    updated_at,
                    removal_reason,
                    removed_by,
                    removed_at
                FROM items
                WHERE id = ?
                """,
                found.getId()
        );
    }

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

    private void removeItem() {

        Item item = itemRepository
                .findById(found.getId())
                .orElseThrow();

        itemService.removeItemByStaff(
                staff.getId(),
                item.getId(),
                item.getVersion(),
                new RemoveItemRequest(REJECTION_REASON)
        );
    }

    private void assertReceiptPreserved() {

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    private void assertApprovalRollback(
            RuntimeException failure
    ) {

        Claim selected = saveClaim();

        Claim other = saveClaim(secondClaimant.getId());

        Map<String, Object> selectedBefore =
                readClaim(selected.getId());

        Map<String, Object> otherBefore =
                readClaim(other.getId());

        Map<String, Object> itemBefore = readItem();

        doAnswer(invocation -> {

            assertThat(databaseStatus(selected.getId()))
                    .isEqualTo("APPROVED");

            throw failure;

        }).when(auditLogService)
                .logClaimApproval(
                        staff.getId(),
                        selected.getId()
                );

        assertThatThrownBy(
                () -> approve(selected)
        )
                .isInstanceOf(failure.getClass())
                .hasMessage(failure.getMessage());

        assertThat(readClaim(selected.getId()))
                .isEqualTo(selectedBefore);

        assertThat(readClaim(other.getId()))
                .isEqualTo(otherBefore);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertThat(claimCount()).isEqualTo(2L);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimApproval(
                        staff.getId(),
                        selected.getId()
                );
    }

    @Test
    @DisplayName("Onay denetim hatasında işlem geri alınmalı")
    void shouldRollbackApprovalOnAuditFailure() {

        assertApprovalRollback(
                new IllegalStateException(
                        "Onay denetim kaydı oluşturulamadı."
                )
        );
    }

    @Test
    @DisplayName("Onay veri bütünlüğü hatasında geri alınmalı")
    void shouldRollbackApprovalOnIntegrityFailure() {

        assertApprovalRollback(
                new DataIntegrityViolationException(
                        "Onay veri bütünlüğü hatası"
                )
        );
    }

    @Test
    @DisplayName("Otomatik ret hatasında bütün talepler geri alınmalı")
    void shouldRollbackOnAutomaticRejectionFailure() {

        Claim selected = saveClaim();

        Claim other = saveClaim(secondClaimant.getId());

        Map<String, Object> selectedBefore =
                readClaim(selected.getId());

        Map<String, Object> otherBefore =
                readClaim(other.getId());

        Map<String, Object> itemBefore = readItem();

        doThrow(
                new IllegalStateException(
                        "Otomatik ret denetim hatası"
                )
        ).when(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        other.getId(),
                        true
                );

        assertThatThrownBy(
                () -> approve(selected)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Otomatik ret denetim hatası");

        assertThat(readClaim(selected.getId()))
                .isEqualTo(selectedBefore);

        assertThat(readClaim(other.getId()))
                .isEqualTo(otherBefore);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimApproval(
                        staff.getId(),
                        selected.getId()
                );

        verify(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        other.getId(),
                        true
                );
    }

    private void assertReservationRollback(
            RuntimeException failure
    ) {

        Claim selected = saveClaim();

        Claim other = saveClaim(secondClaimant.getId());

        Map<String, Object> selectedBefore =
                readClaim(selected.getId());

        Map<String, Object> otherBefore =
                readClaim(other.getId());

        Map<String, Object> itemBefore = readItem();

        doAnswer(invocation -> {

            assertThat(databaseStatus(selected.getId()))
                    .isEqualTo("APPROVED");

            assertThat(databaseStatus(other.getId()))
                    .isEqualTo("REJECTED");

            assertThat(readItem().get("status"))
                    .isEqualTo("RESERVED");

            throw failure;

        }).when(auditLogService)
                .logItemReservation(
                        staff.getId(),
                        found.getId()
                );

        assertThatThrownBy(
                () -> approve(selected)
        )
                .isInstanceOf(failure.getClass())
                .hasMessage(failure.getMessage());

        assertThat(readClaim(selected.getId()))
                .isEqualTo(selectedBefore);

        assertThat(readClaim(other.getId()))
                .isEqualTo(otherBefore);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.PENDING
                )
        ).isEqualTo(2L);

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isZero();

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.REJECTED
                )
        ).isZero();

        assertReceiptPreserved();

        verify(auditLogService)
                .logItemReservation(
                        staff.getId(),
                        found.getId()
                );
    }

    @Test
    @DisplayName("Rezervasyon hatasında tüm değişiklikler geri alınmalı")
    void shouldRollbackReservationFailure() {

        assertReservationRollback(
                new IllegalStateException(
                        "Rezervasyon denetim hatası"
                )
        );
    }

    @Test
    @DisplayName("Rezervasyon veri bütünlüğü hatasında geri alınmalı")
    void shouldRollbackReservationIntegrityFailure() {

        assertReservationRollback(
                new DataIntegrityViolationException(
                        "Rezervasyon veri bütünlüğü hatası"
                )
        );
    }

    private void assertManualRejectionRollback(
            String reason,
            RuntimeException failure
    ) {

        Claim claim = saveClaim();

        Map<String, Object> before =
                readClaim(claim.getId());

        Map<String, Object> itemBefore = readItem();

        doAnswer(invocation -> {

            Map<String, Object> changed =
                    readClaim(claim.getId());

            assertThat(changed.get("status"))
                    .isEqualTo("REJECTED");

            assertThat(changed.get("rejection_reason"))
                    .isEqualTo(reason);

            assertThat(changed.get("reviewed_by"))
                    .isEqualTo(staff.getId());

            assertThat(changed.get("reviewed_at"))
                    .isNotNull();

            assertThat(changed.get("version"))
                    .isEqualTo(1L);

            throw failure;

        }).when(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        claim.getId(),
                        false
                );

        assertThatThrownBy(
                () -> reviewService.rejectClaim(
                        staff.getId(),
                        claim.getId(),
                        claim.getVersion(),
                        new RejectClaimRequest(reason)
                )
        )
                .isInstanceOf(failure.getClass())
                .hasMessage(failure.getMessage());

        assertThat(readClaim(claim.getId()))
                .isEqualTo(before);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertThat(claimCount()).isEqualTo(1L);

        assertReceiptPreserved();

        verify(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        claim.getId(),
                        false
                );
    }

    @Test
    @DisplayName("Manuel ret denetim hatasında geri alınmalı")
    void shouldRollbackManualRejection() {

        assertManualRejectionRollback(
                REJECTION_REASON,
                new IllegalStateException(
                        "Ret denetim hatası"
                )
        );
    }

    @Test
    @DisplayName("Manuel ret veri bütünlüğü hatasında geri alınmalı")
    void shouldRollbackManualRejectionIntegrityFailure() {

        assertManualRejectionRollback(
                REJECTION_REASON,
                new DataIntegrityViolationException(
                        "Ret veri bütünlüğü hatası"
                )
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 499, 500})
    @DisplayName("Ret gerekçesi sınırlarında rollback çalışmalı")
    void shouldRollbackRejectionAtBoundaries(int length) {

        assertManualRejectionRollback(
                "a".repeat(length),
                new IllegalStateException(
                        "Denetim hatası"
                )
        );
    }

    @Test
    @DisplayName("BR-38 Otomatik ret hatasında ilan kaldırma geri alınmalı")
    void shouldRollbackItemRemovalOnRejectionFailure() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        Map<String, Object> firstBefore =
                readClaim(first.getId());

        Map<String, Object> secondBefore =
                readClaim(second.getId());

        Map<String, Object> itemBefore = readItem();

        doThrow(
                new IllegalStateException(
                        "Kaldırma sırasında otomatik ret hatası"
                )
        ).when(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        second.getId(),
                        true
                );

        assertThatThrownBy(this::removeItem)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(
                        "Kaldırma sırasında otomatik ret hatası"
                );

        assertThat(readClaim(first.getId()))
                .isEqualTo(firstBefore);

        assertThat(readClaim(second.getId()))
                .isEqualTo(secondBefore);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("İlan kaldırma denetim hatasında talepler geri alınmalı")
    void shouldRollbackClaimsOnItemRemovalAuditFailure() {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        Map<String, Object> firstBefore =
                readClaim(first.getId());

        Map<String, Object> secondBefore =
                readClaim(second.getId());

        Map<String, Object> itemBefore = readItem();

        doAnswer(invocation -> {

            assertThat(readItem().get("status"))
                    .isEqualTo("REMOVED");

            assertThat(databaseStatus(first.getId()))
                    .isEqualTo("REJECTED");

            assertThat(databaseStatus(second.getId()))
                    .isEqualTo("REJECTED");

            throw new IllegalStateException(
                    "İlan kaldırma denetim hatası"
            );

        }).when(auditLogService)
                .logItemRemoval(
                        staff.getId(),
                        found.getId(),
                        ItemStatus.RECEIVED,
                        REJECTION_REASON
                );

        assertThatThrownBy(this::removeItem)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("İlan kaldırma denetim hatası");

        assertThat(readClaim(first.getId()))
                .isEqualTo(firstBefore);

        assertThat(readClaim(second.getId()))
                .isEqualTo(secondBefore);

        assertThat(readItem()).isEqualTo(itemBefore);

        assertReceiptPreserved();
    }

    @Test
    @DisplayName("Başarısız onay sonrasında tekrar denenebilmeli")
    void shouldAllowRetryAfterApprovalRollback() {

        Claim claim = saveClaim();

        doThrow(
                new IllegalStateException(
                        "Geçici onay hatası"
                )
        ).doNothing()
                .when(auditLogService)
                .logClaimApproval(
                        staff.getId(),
                        claim.getId()
                );

        assertThatThrownBy(() -> approve(claim))
                .isInstanceOf(IllegalStateException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");

        ClaimResponse retry = approve(claim);

        assertThat(retry.status())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(retry.version()).isEqualTo(1L);

        assertThat(readItem().get("status"))
                .isEqualTo("RESERVED");
    }

    @Test
    @DisplayName("Başarısız ret sonrasında tekrar denenebilmeli")
    void shouldAllowRetryAfterRejectionRollback() {

        Claim claim = saveClaim();

        doThrow(
                new IllegalStateException(
                        "Geçici ret hatası"
                )
        ).doNothing()
                .when(auditLogService)
                .logClaimRejection(
                        staff.getId(),
                        claim.getId(),
                        false
                );

        assertThatThrownBy(() -> reject(claim))
                .isInstanceOf(IllegalStateException.class);

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");

        ClaimResponse retry = reject(claim);

        assertThat(retry.status())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(retry.version()).isEqualTo(1L);

        assertThat(readItem().get("status"))
                .isEqualTo("RECEIVED");
    }
}