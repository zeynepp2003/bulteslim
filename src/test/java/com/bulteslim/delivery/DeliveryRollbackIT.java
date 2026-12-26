package com.bulteslim.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.item.ItemStatus;

@DisplayName("Fiziksel teslim rollback entegrasyon testleri")
class DeliveryRollbackIT extends DeliveryFixture {

    @MockitoBean
    private AuditLogService audit;

    private long itemVersion;

    private long claimVersion;

    private long deliveryTotal;

    @BeforeEach
    void prepareRollback() {

        clearInvocations(audit);

        itemVersion = currentItem().getVersion();

        claimVersion = currentClaim().getVersion();

        deliveryTotal = deliveryRepository.count();
    }

    @AfterEach
    void cleanup() {

        cleanDeliveryData();
    }

    private void assertRolledBack() {

        assertThat(deliveryCount()).isZero();

        assertThat(deliveryRepository.count())
                .isEqualTo(deliveryTotal);

        assertThat(deliveryRepository.existsByItemId(
                found.getId()
        )).isFalse();

        assertThat(deliveryRepository.existsByClaimId(
                approvedClaim.getId()
        )).isFalse();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(currentItem().getVersion())
                .isEqualTo(itemVersion);

        assertThat(currentClaim().getVersion())
                .isEqualTo(claimVersion);

        assertThat(receiptRepository.existsByItemId(
                found.getId()
        )).isTrue();

        assertThat(deliveryRepository.countByRecipientId(
                recipient.getId()
        )).isZero();
    }

    @Test
    @DisplayName("Talep denetim hatası tüm teslimi geri almalı")
    void shouldRollbackOnClaimAuditFailure() {

        doThrow(new IllegalStateException(
                "Talep denetim hatası"
        )).when(audit).logClaimCompletion(
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Talep denetim hatası");

        assertRolledBack();

        verify(audit).logClaimCompletion(
                staff.getId(),
                approvedClaim.getId()
        );

        verify(audit, never()).logItemDelivery(
                anyLong(),
                anyLong()
        );

        verify(audit, never()).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    @DisplayName("İlan denetim hatası tüm teslimi geri almalı")
    void shouldRollbackOnItemAuditFailure() {

        doThrow(new IllegalStateException(
                "İlan denetim hatası"
        )).when(audit).logItemDelivery(
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("İlan denetim hatası");

        assertRolledBack();

        verify(audit).logClaimCompletion(
                staff.getId(),
                approvedClaim.getId()
        );

        verify(audit).logItemDelivery(
                staff.getId(),
                found.getId()
        );

        verify(audit, never()).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    @DisplayName("Teslim denetim hatası tüm değişiklikleri geri almalı")
    void shouldRollbackOnDeliveryAuditFailure() {

        doThrow(new IllegalStateException(
                "Teslim denetim hatası"
        )).when(audit).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Teslim denetim hatası");

        assertRolledBack();

        verify(audit).logClaimCompletion(
                staff.getId(),
                approvedClaim.getId()
        );

        verify(audit).logItemDelivery(
                staff.getId(),
                found.getId()
        );
    }

    @Test
    @DisplayName("Talep denetim veri bütünlüğü hatası geri alınmalı")
    void shouldRollbackOnClaimIntegrityFailure() {

        doThrow(new DataIntegrityViolationException(
                "Claim audit integrity error"
        )).when(audit).logClaimCompletion(
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(
                        DataIntegrityViolationException.class
                )
                .hasMessage("Claim audit integrity error");

        assertRolledBack();
    }

    @Test
    @DisplayName("İlan denetim veri bütünlüğü hatası geri alınmalı")
    void shouldRollbackOnItemIntegrityFailure() {

        doThrow(new DataIntegrityViolationException(
                "Item audit integrity error"
        )).when(audit).logItemDelivery(
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(
                        DataIntegrityViolationException.class
                )
                .hasMessage("Item audit integrity error");

        assertRolledBack();
    }

    @Test
    @DisplayName("Teslim denetim veri bütünlüğü hatası geri alınmalı")
    void shouldRollbackOnDeliveryIntegrityFailure() {

        doThrow(new DataIntegrityViolationException(
                "Delivery audit integrity error"
        )).when(audit).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(
                        DataIntegrityViolationException.class
                )
                .hasMessage("Delivery audit integrity error");

        assertRolledBack();
    }

    @Test
    @DisplayName("Kaydedilen teslim transaction sonunda geri alınmalı")
    void shouldRollbackAlreadyInsertedDelivery() {

        doAnswer(invocation -> {

            Long deliveryId = invocation.getArgument(1);

            assertThat(deliveryId).isPositive();

            assertThat(deliveryRepository.findById(
                    deliveryId
            )).isPresent();

            assertThat(deliveryCount()).isEqualTo(1L);

            assertThat(currentItem().getStatus())
                    .isEqualTo(ItemStatus.DELIVERED);

            assertThat(currentClaim().getStatus())
                    .isEqualTo(ClaimStatus.COMPLETED);

            assertThat(currentItem().getVersion())
                    .isEqualTo(itemVersion + 1);

            assertThat(currentClaim().getVersion())
                    .isEqualTo(claimVersion + 1);

            throw new IllegalStateException(
                    "Son aşamada hata"
            );

        }).when(audit).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Son aşamada hata");

        assertRolledBack();
    }

    @Test
    @DisplayName("Rollback sonrasında teslim tekrar yapılabilmeli")
    void shouldAllowRetryAfterRollback() {

        doThrow(new IllegalStateException(
                "Geçici denetim hatası"
        ))
                .doNothing()
                .when(audit)
                .logDeliveryCompletion(
                        anyLong(),
                        anyLong(),
                        anyLong(),
                        anyLong(),
                        anyLong()
                );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Geçici denetim hatası");

        assertRolledBack();

        DeliveryResponse response = deliver();

        assertThat(response.id()).isPositive();

        assertThat(deliveryCount()).isEqualTo(1L);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);

        assertThat(currentItem().getVersion())
                .isEqualTo(itemVersion + 1);

        assertThat(currentClaim().getVersion())
                .isEqualTo(claimVersion + 1);
    }

    @Test
    @DisplayName("Rollback sonrasında bekleyen teslim korunmalı")
    void shouldPreservePendingDelivery() {

        long before = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        doThrow(new IllegalStateException(
                "Denetim hatası"
        )).when(audit).logItemDelivery(
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class);

        assertRolledBack();

        long after = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertThat(after).isEqualTo(before);
    }

    @Test
    @DisplayName("Rollback öğrenci geçmişine kayıt eklememeli")
    void shouldPreservePersonalHistory() {

        doThrow(new IllegalStateException(
                "Denetim hatası"
        )).when(audit).logDeliveryCompletion(
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong(),
                anyLong()
        );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class);

        assertRolledBack();

        DeliveryPageResponse response =
                deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        20
                );

        assertThat(response.content()).isEmpty();

        assertThat(response.totalElements()).isZero();
    }
}