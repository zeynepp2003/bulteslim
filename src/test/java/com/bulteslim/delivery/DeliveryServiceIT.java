package com.bulteslim.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.item.ItemStatus;

import jakarta.validation.ConstraintViolationException;

@Transactional
@DisplayName("Fiziksel teslim servis entegrasyon testleri")
class DeliveryServiceIT extends DeliveryFixture {

    private DeliveryResponse deliverWith(
            Long staffId,
            DeliveryRequest request
    ) {

        return deliveryService.deliver(
                staffId,
                approvedClaim.getId(),
                approvedClaim.getVersion(),
                request
        );
    }

    private void deactivate(Long userId) {

        jdbc.update(
                """
                UPDATE users
                SET is_active = FALSE
                WHERE id = ?
                """,
                userId
        );

        manager.clear();
    }

    private void assertNotDelivered() {

        manager.clear();

        assertThat(deliveryCount()).isZero();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    @DisplayName("Fiziksel teslim başarıyla tamamlanmalı")
    void shouldCompleteDelivery() {

        DeliveryResponse response = deliver();

        assertThat(response.id()).isPositive();

        assertThat(response.itemId())
                .isEqualTo(found.getId());

        assertThat(response.claimId())
                .isEqualTo(approvedClaim.getId());

        assertThat(response.recipientId())
                .isEqualTo(recipient.getId());

        assertThat(response.deliveredBy())
                .isEqualTo(staff.getId());

        assertThat(response.notes()).isEqualTo(NOTES);

        assertThat(response.deliveredAt()).isNotNull();

        assertThat(response.createdAt()).isNotNull();

        manager.clear();

        assertThat(deliveryCount()).isEqualTo(1L);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);
    }

    @Test
    @DisplayName("Teslim kaydı veritabanına doğru kaydedilmeli")
    void shouldPersistDelivery() {

        DeliveryResponse response = deliver();

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(actual.getItemId())
                .isEqualTo(response.itemId());

        assertThat(actual.getClaimId())
                .isEqualTo(response.claimId());

        assertThat(actual.getRecipientId())
                .isEqualTo(response.recipientId());

        assertThat(actual.getDeliveredBy())
                .isEqualTo(response.deliveredBy());

        assertThat(actual.getNotes())
                .isEqualTo(response.notes());

        assertThat(actual.getDeliveredAt())
                .isEqualTo(response.deliveredAt());

        assertThat(actual.getCreatedAt())
                .isEqualTo(response.createdAt());
    }

    @Test
    @DisplayName("Teslim işleminde ilan sürümü artmalı")
    void shouldIncreaseItemVersion() {

        long before = currentItem().getVersion();

        deliver();

        manager.clear();

        assertThat(currentItem().getVersion())
                .isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Teslim işleminde talep sürümü artmalı")
    void shouldIncreaseClaimVersion() {

        long before = currentClaim().getVersion();

        deliver();

        manager.clear();

        assertThat(currentClaim().getVersion())
                .isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Başka aktif görevli teslimi tamamlayabilmeli")
    void shouldAllowAnotherActiveStaff() {

        DeliveryResponse response = deliverWith(
                otherStaff.getId(),
                deliveryRequest
        );

        assertThat(response.deliveredBy())
                .isEqualTo(otherStaff.getId());

        manager.clear();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);
    }

    @Test
    @DisplayName("Teslim alma kaydı korunmalı")
    void shouldPreserveReceipt() {

        deliver();

        manager.clear();

        assertThat(receiptRepository.existsByItemId(
                found.getId()
        )).isTrue();
    }

    @Test
    @DisplayName("Teslim işlemi diğer ilanı etkilememeli")
    void shouldNotChangeOtherItem() {

        long version = itemRepository
                .findById(lost.getId())
                .orElseThrow()
                .getVersion();

        deliver();

        manager.clear();

        assertThat(itemRepository
                .findById(lost.getId())
                .orElseThrow()
                .getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertThat(itemRepository
                .findById(lost.getId())
                .orElseThrow()
                .getVersion())
                .isEqualTo(version);

        assertThat(deliveryRepository.existsByItemId(
                lost.getId()
        )).isFalse();
    }

    @Test
    @DisplayName("Talep tamamlama denetim kaydı oluşmalı")
    void shouldLogClaimCompletion() {

        long before = auditCount(
                "CLAIM",
                approvedClaim.getId(),
                "CLAIM_COMPLETED"
        );

        deliver();

        manager.flush();

        assertThat(auditCount(
                "CLAIM",
                approvedClaim.getId(),
                "CLAIM_COMPLETED"
        )).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("İlan durum değişikliği denetim kaydı oluşmalı")
    void shouldLogItemStatusChange() {

        long before = auditCount(
                "ITEM",
                found.getId(),
                "ITEM_STATUS_CHANGED"
        );

        deliver();

        manager.flush();

        assertThat(auditCount(
                "ITEM",
                found.getId(),
                "ITEM_STATUS_CHANGED"
        )).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Teslim tamamlama denetim kaydı oluşmalı")
    void shouldLogDeliveryCompletion() {

        DeliveryResponse response = deliver();

        manager.flush();

        assertThat(auditCount(
                "DELIVERY",
                response.id(),
                "DELIVERY_COMPLETED"
        )).isEqualTo(1L);
    }

    @Test
    @DisplayName("Denetim kaydında doğru görevli bulunmalı")
    void shouldLogCorrectActor() {

        DeliveryResponse response = deliverWith(
                otherStaff.getId(),
                deliveryRequest
        );

        manager.flush();

        Long actor = jdbc.queryForObject(
                """
                SELECT actor_id
                FROM audit_logs
                WHERE entity_type = 'DELIVERY'
                    AND entity_id = ?
                    AND action = 'DELIVERY_COMPLETED'
                """,
                Long.class,
                response.id()
        );

        assertThat(actor).isEqualTo(otherStaff.getId());
    }

    @Test
    @DisplayName("Özel teslim notları denetim kaydına yazılmamalı")
    void shouldNotExposePrivateNotesInAudit() {

        String privateNotes =
                "GIZLI-TESLIM-NOTU-847291";

        DeliveryResponse response = deliverWith(
                staff.getId(),
                new DeliveryRequest(true, privateNotes)
        );

        manager.flush();

        Long count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE (
                    (entity_type = 'DELIVERY' AND entity_id = ?)
                    OR (entity_type = 'CLAIM' AND entity_id = ?)
                    OR (entity_type = 'ITEM' AND entity_id = ?)
                )
                AND (
                    COALESCE(old_value::text, '') LIKE ?
                    OR COALESCE(new_value::text, '') LIKE ?
                    OR COALESCE(description, '') LIKE ?
                )
                """,
                Long.class,
                response.id(),
                approvedClaim.getId(),
                found.getId(),
                "%" + privateNotes + "%",
                "%" + privateNotes + "%",
                "%" + privateNotes + "%"
        );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("Öğrenci teslim gerçekleştirememeli")
    void shouldRejectStudent() {

        assertThatThrownBy(
                () -> deliverWith(
                        student.getId(),
                        deliveryRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Alıcı kendi teslimini gerçekleştirememeli")
    void shouldRejectRecipientAsStaff() {

        assertThatThrownBy(
                () -> deliverWith(
                        recipient.getId(),
                        deliveryRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Yönetici fiziksel teslim gerçekleştirememeli")
    void shouldRejectAdmin() {

        assertThatThrownBy(
                () -> deliverWith(
                        admin.getId(),
                        deliveryRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Pasif görevli teslim gerçekleştirememeli")
    void shouldRejectInactiveStaff() {

        deactivate(staff.getId());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(AccessDeniedException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Pasif öğrenciye teslim yapılamamalı")
    void shouldRejectInactiveRecipient() {

        deactivate(recipient.getId());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidClaimStateException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STAFF"})
    @DisplayName("Öğrenci rolünü kaybeden alıcı reddedilmeli")
    void shouldRejectChangedRecipientRole(String role) {

        jdbc.update(
                """
                UPDATE users
                SET role = ?
                WHERE id = ?
                """,
                role,
                recipient.getId()
        );

        manager.clear();

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidClaimStateException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Olmayan görevli reddedilmeli")
    void shouldRejectMissingStaff() {

        assertThatThrownBy(
                () -> deliverWith(
                        Long.MAX_VALUE,
                        deliveryRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Olmayan talep reddedilmeli")
    void shouldRejectMissingClaim() {

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        Long.MAX_VALUE,
                        0L,
                        deliveryRequest
                )
        ).isInstanceOf(ClaimNotFoundException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Eski talep sürümü reddedilmeli")
    void shouldRejectStaleVersion() {

        long version = approvedClaim.getVersion();

        assertThat(version).isPositive();

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        approvedClaim.getId(),
                        version - 1,
                        deliveryRequest
                )
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );

        assertNotDelivered();
    }

    @Test
    @DisplayName("Gelecekteki talep sürümü reddedilmeli")
    void shouldRejectFutureVersion() {

        long version = approvedClaim.getVersion();

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        approvedClaim.getId(),
                        version + 1,
                        deliveryRequest
                )
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );

        assertNotDelivered();
    }

    @Test
    @DisplayName("Tamamlanan talep tekrar teslim edilememeli")
    void shouldRejectSecondDelivery() {

        DeliveryResponse first = deliver();

        manager.clear();

        long version = currentClaim().getVersion();

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        approvedClaim.getId(),
                        version,
                        deliveryRequest
                )
        ).isInstanceOf(InvalidClaimStateException.class);

        manager.clear();

        assertThat(deliveryCount()).isEqualTo(1L);

        assertThat(deliveryRepository.findByItemId(
                found.getId()
        ).orElseThrow().getId()).isEqualTo(first.id());

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);
    }

    @Test
    @DisplayName("Mevcut teslim kaydı tekrar oluşturulamamalı")
    void shouldRejectExistingDeliveryRecord() {

        saveDelivery();

        manager.clear();

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class)
                .hasMessageContaining("daha önce");

        assertThat(deliveryCount()).isEqualTo(1L);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(booleans = {false})
    @DisplayName("Kimliği doğrulanmayan kişiye teslim yapılmamalı")
    void shouldRejectUnverifiedIdentity(Boolean verified) {

        DeliveryRequest invalid =
                new DeliveryRequest(verified, NOTES);

        assertThatThrownBy(
                () -> deliverWith(
                        staff.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @Test
    @DisplayName("Boş teslim isteği reddedilmeli")
    void shouldRejectNullRequest() {

        assertThatThrownBy(
                () -> deliverWith(staff.getId(), null)
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, -100L, Long.MIN_VALUE})
    @DisplayName("Geçersiz görevli kimliği reddedilmeli")
    void shouldRejectInvalidStaffId(Long id) {

        assertThatThrownBy(
                () -> deliverWith(id, deliveryRequest)
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, -100L, Long.MIN_VALUE})
    @DisplayName("Geçersiz talep kimliği reddedilmeli")
    void shouldRejectInvalidClaimId(Long id) {

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        id,
                        approvedClaim.getVersion(),
                        deliveryRequest
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, -2L, Long.MIN_VALUE})
    @DisplayName("Geçersiz talep sürümü reddedilmeli")
    void shouldRejectInvalidVersion(Long version) {

        assertThatThrownBy(
                () -> deliveryService.deliver(
                        staff.getId(),
                        approvedClaim.getId(),
                        version,
                        deliveryRequest
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli teslim notu uzunlukları kabul edilmeli")
    void shouldAcceptValidNotesLength(int length) {

        String notes = "A".repeat(length);

        DeliveryResponse response = deliverWith(
                staff.getId(),
                new DeliveryRequest(true, notes)
        );

        assertThat(response.notes()).isEqualTo(notes);

        manager.clear();

        assertThat(deliveryRepository.findById(
                response.id()
        ).orElseThrow().getNotes()).isEqualTo(notes);
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("500 karakter üzerindeki teslim notları reddedilmeli")
    void shouldRejectLongNotes(int length) {

        DeliveryRequest invalid =
                new DeliveryRequest(
                        true,
                        "A".repeat(length)
                );

        assertThatThrownBy(
                () -> deliverWith(
                        staff.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNotDelivered();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        " ",
        "    ",
        "\t",
        "\n",
        "\r\n"
    })
    @DisplayName("İsteğe bağlı teslim notu boş bırakılabilmeli")
    void shouldAllowOptionalNotes(String notes) {

        DeliveryResponse response = deliverWith(
                staff.getId(),
                new DeliveryRequest(true, notes)
        );

        assertThat(response.notes()).isNull();

        manager.clear();

        assertThat(deliveryRepository.findById(
                response.id()
        ).orElseThrow().getNotes()).isNull();
    }

    @Test
    @DisplayName("Not uzunluğu boşluklar temizlendikten sonra ölçülmeli")
    void shouldValidateAfterTrimming() {

        String notes = "  " + "A".repeat(500) + "  ";

        DeliveryResponse response = deliverWith(
                staff.getId(),
                new DeliveryRequest(true, notes)
        );

        assertThat(response.notes()).hasSize(500);
    }

    @Test
    @DisplayName("Öğrenci kendi teslim geçmişini görebilmeli")
    void shouldListPersonalHistory() {

        DeliveryResponse saved = deliver();

        manager.clear();

        DeliveryPageResponse result =
                deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        20
                );

        assertThat(result.content()).hasSize(1);

        assertThat(result.content().get(0).id())
                .isEqualTo(saved.id());

        assertThat(result.content().get(0).recipientId())
                .isEqualTo(recipient.getId());

        assertThat(result.totalElements()).isEqualTo(1L);

        assertThat(result.totalPages()).isEqualTo(1);

        assertThat(result.page()).isZero();

        assertThat(result.size()).isEqualTo(20);

        assertThat(result.first()).isTrue();

        assertThat(result.last()).isTrue();
    }

    @Test
    @DisplayName("Başka öğrenci teslim geçmişini görememeli")
    void shouldProtectPersonalHistory() {

        deliver();

        manager.clear();

        DeliveryPageResponse result =
                deliveryService.getMyDeliveries(
                        student.getId(),
                        0,
                        20
                );

        assertThat(result.content()).isEmpty();

        assertThat(result.totalElements()).isZero();
    }

    @Test
    @DisplayName("Teslim öncesinde öğrencinin geçmişi boş olmalı")
    void shouldReturnEmptyPersonalHistory() {

        DeliveryPageResponse result =
                deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        20
                );

        assertThat(result.content()).isEmpty();

        assertThat(result.totalElements()).isZero();

        assertThat(result.totalPages()).isZero();
    }

    @Test
    @DisplayName("Görevli teslim geçmişini görüntüleyebilmeli")
    void shouldListDeliveryHistory() {

        long before = deliveryRepository.count();

        deliver();

        manager.clear();

        DeliveryPageResponse result =
                deliveryService.listDeliveries(
                        staff.getId(),
                        0,
                        20
                );

        assertThat(result.totalElements())
                .isEqualTo(before + 1);

        assertThat(result.content()).isNotEmpty();

        assertThat(result.page()).isZero();

        assertThat(result.size()).isEqualTo(20);
    }

    @Test
    @DisplayName("Teslim tamamlandığında bekleyen talep sayısı azalmalı")
    void shouldRemoveCompletedClaimFromPending() {

        long before = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertThat(before).isPositive();

        deliver();

        manager.clear();

        long after = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertThat(after).isEqualTo(before - 1);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptPageSizes(int size) {

        deliver();

        DeliveryPageResponse personal =
                deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        size
                );

        DeliveryPageResponse history =
                deliveryService.listDeliveries(
                        staff.getId(),
                        0,
                        size
                );

        assertThat(personal.size()).isEqualTo(size);

        assertThat(history.size()).isEqualTo(size);

        assertThat(personal.content()).hasSize(1);

        assertThat(history.content().size())
                .isLessThanOrEqualTo(size);

        assertThat(deliveryService.listPendingDeliveries(
                staff.getId(),
                0,
                size
        ).size()).isEqualTo(size);
    }

    @ParameterizedTest
    @CsvSource({
        "-1,20",
        "-2,20",
        "0,0",
        "0,-1",
        "0,101",
        "0,102",
        "0,1000"
    })
    @DisplayName("Geçersiz teslim geçmişi sayfalaması reddedilmeli")
    void shouldRejectInvalidHistoryPage(
            int page,
            int size
    ) {

        assertThatThrownBy(
                () -> deliveryService.listDeliveries(
                        staff.getId(),
                        page,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "-1,20",
        "-2,20",
        "0,0",
        "0,-1",
        "0,101",
        "0,102",
        "0,1000"
    })
    @DisplayName("Geçersiz kişisel sayfalama reddedilmeli")
    void shouldRejectInvalidPersonalPage(
            int page,
            int size
    ) {

        assertThatThrownBy(
                () -> deliveryService.getMyDeliveries(
                        recipient.getId(),
                        page,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @CsvSource({
        "-1,20",
        "-2,20",
        "0,0",
        "0,-1",
        "0,101",
        "0,102",
        "0,1000"
    })
    @DisplayName("Geçersiz bekleyen teslim sayfalaması reddedilmeli")
    void shouldRejectInvalidPendingPage(
            int page,
            int size
    ) {

        assertThatThrownBy(
                () -> deliveryService.listPendingDeliveries(
                        staff.getId(),
                        page,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Öğrenci genel teslim geçmişine erişememeli")
    void shouldRejectStudentHistoryAccess() {

        assertThatThrownBy(
                () -> deliveryService.listDeliveries(
                        student.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Öğrenci bekleyen teslimleri görememeli")
    void shouldRejectStudentPendingAccess() {

        assertThatThrownBy(
                () -> deliveryService.listPendingDeliveries(
                        student.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Yönetici genel teslim geçmişine erişememeli")
    void shouldRejectAdminHistoryAccess() {

        assertThatThrownBy(
                () -> deliveryService.listDeliveries(
                        admin.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Görevli öğrenci geçmişi endpointini kullanamamalı")
    void shouldRejectStaffPersonalHistory() {

        assertThatThrownBy(
                () -> deliveryService.getMyDeliveries(
                        staff.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif öğrenci geçmişine erişememeli")
    void shouldRejectInactiveStudentHistory() {

        deliver();

        deactivate(recipient.getId());

        assertThatThrownBy(
                () -> deliveryService.getMyDeliveries(
                        recipient.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif görevli teslim geçmişine erişememeli")
    void shouldRejectInactiveStaffHistory() {

        deactivate(staff.getId());

        assertThatThrownBy(
                () -> deliveryService.listDeliveries(
                        staff.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif görevli bekleyen teslimleri görememeli")
    void shouldRejectInactiveStaffPending() {

        deactivate(staff.getId());

        assertThatThrownBy(
                () -> deliveryService.listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }
}