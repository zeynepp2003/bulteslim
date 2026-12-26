package com.bulteslim.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@Transactional
@DisplayName("FR-65 ve FR-66 Teslim alma servis entegrasyon testleri")
class ItemReceiptServiceIT extends ItemReceiptFixture {

    @Autowired
    private EntityManager manager;

    private Item reloadItem(Long id) {

        manager.clear();

        return itemRepository.findById(id)
                .orElseThrow();
    }

    private void assertNoReceipt(Long itemId) {

        assertThat(
                receiptRepository.countByItemId(itemId)
        ).isZero();

        assertThat(receiptAuditCount(itemId))
                .isZero();
    }

    @Test
    @DisplayName("FR-65 Görevli bulunan eşyayı teslim alabilmeli")
    void shouldReceiveFoundItem() {

        ItemReceiptResponse response = receive();

        assertThat(response.id()).isPositive();

        assertThat(response.itemId())
                .isEqualTo(found.getId());

        assertThat(response.receivedBy())
                .isEqualTo(staff.getId());

        assertThat(response.status())
                .isEqualTo(ItemStatus.RECEIVED);

        assertThat(response.receivedAt()).isNotNull();

        assertThat(response.createdAt()).isNotNull();

        assertThat(response.notes())
                .isEqualTo(request.notes());
    }

    @Test
    @DisplayName("FR-66 Teslim alma kaydı veritabanına yazılmalı")
    void shouldPersistReceipt() {

        ItemReceiptResponse response = receive();

        manager.clear();

        ItemReceipt saved = receiptRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getItemId())
                .isEqualTo(found.getId());

        assertThat(saved.getReceivedBy())
                .isEqualTo(staff.getId());

        assertThat(saved.getNotes())
                .isEqualTo(request.notes());

        assertThat(saved.getReceivedAt())
                .isEqualTo(response.receivedAt());

        assertThat(saved.getCreatedAt())
                .isEqualTo(response.createdAt());
    }

    @Test
    @DisplayName("BR-51 İlan durumu veritabanında RECEIVED olmalı")
    void shouldPersistReceivedStatus() {

        receive();

        Item saved = reloadItem(found.getId());

        assertThat(saved.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Teslim alma ilan sürümünü artırmalı")
    void shouldIncrementItemVersion() {

        long previousVersion = found.getVersion();

        receive();

        Item saved = reloadItem(found.getId());

        assertThat(saved.getVersion())
                .isEqualTo(previousVersion + 1);
    }

    @Test
    @DisplayName("Teslim alma ilan sahibini değiştirmemeli")
    void shouldPreserveOwner() {

        receive();

        Item saved = reloadItem(found.getId());

        assertThat(saved.getOwnerId())
                .isEqualTo(student.getId());
    }

    @Test
    @DisplayName("BR-90 Teslim alma denetim kaydı oluşturmalı")
    void shouldCreateAuditLog() {

        receive();

        manager.flush();

        assertThat(receiptAuditCount(found.getId()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("BR-91 Denetim kaydında doğru görevli bulunmalı")
    void shouldStoreCorrectAuditActor() {

        receive();

        manager.flush();

        Long actorId = jdbc.queryForObject(
                """
                SELECT actor_id
                FROM audit_logs
                WHERE action = 'ITEM_RECEIVED'
                    AND entity_type = 'ITEM'
                    AND entity_id = ?
                """,
                Long.class,
                found.getId()
        );

        assertThat(actorId).isEqualTo(staff.getId());
    }

    @Test
    @DisplayName("Denetim kaydında eski ve yeni durum bulunmalı")
    void shouldStoreAuditStatusTransition() {

        receive();

        manager.flush();

        var audit = jdbc.queryForMap(
                """
                SELECT
                    old_value ->> 'status' AS old_status,
                    new_value ->> 'status' AS new_status
                FROM audit_logs
                WHERE action = 'ITEM_RECEIVED'
                    AND entity_type = 'ITEM'
                    AND entity_id = ?
                """,
                found.getId()
        );

        assertThat(audit.get("old_status"))
                .isEqualTo("ACTIVE");

        assertThat(audit.get("new_status"))
                .isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("İlan kimliğiyle teslim alma kaydı bulunabilmeli")
    void shouldFindReceiptByItemId() {

        ItemReceiptResponse response = receive();

        manager.clear();

        ItemReceipt saved = receiptRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getId())
                .isEqualTo(response.id());
    }

    @Test
    @DisplayName("Teslim alınmamış eşya için kayıt bulunmamalı")
    void shouldReturnEmptyForUnreceivedItem() {

        assertThat(
                receiptRepository.findByItemId(found.getId())
        ).isEmpty();

        assertThat(
                receiptRepository.existsByItemId(found.getId())
        ).isFalse();
    }

    @Test
    @DisplayName("Teslim alınmış eşya için kayıt varlığı doğrulanmalı")
    void shouldDetectExistingReceipt() {

        receive();

        assertThat(
                receiptRepository.existsByItemId(found.getId())
        ).isTrue();
    }

    @Test
    @DisplayName("BR-49 Kayıp eşya teslim alınamamalı")
    void shouldRejectLostItem() {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        lost.getId(),
                        request
                )
        ).isInstanceOf(InvalidItemStateException.class);

        assertNoReceipt(lost.getId());
    }

    @Test
    @DisplayName("BR-52 Aynı görevli tekrar teslim alamamalı")
    void shouldRejectDuplicateReceipt() {

        receive();

        manager.flush();

        assertThatThrownBy(this::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);

        assertThat(receiptAuditCount(found.getId()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("BR-52 Farklı görevli ikinci teslim kaydı oluşturamamalı")
    void shouldRejectReceiptByAnotherStaff() {

        receive();

        manager.flush();

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        otherStaff.getId(),
                        found.getId(),
                        request
                )
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("BR-48 Öğrenci ve yönetici teslim alamamalı")
    void shouldRejectUnauthorizedRoles(Role role) {

        AppUser actor = role == Role.ADMIN
                ? admin
                : student;

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        actor.getId(),
                        found.getId(),
                        request
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNoReceipt(found.getId());
    }

    @Test
    @DisplayName("Pasif görevli teslim alamamalı")
    void shouldRejectInactiveStaff() {

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        assertThatThrownBy(this::receive)
                .isInstanceOf(AccessDeniedException.class);

        assertNoReceipt(found.getId());
    }

    @Test
    @DisplayName("Olmayan görevli teslim alamamalı")
    void shouldRejectMissingStaff() {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        Long.MAX_VALUE,
                        found.getId(),
                        request
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNoReceipt(found.getId());
    }

    @Test
    @DisplayName("Olmayan ilan teslim alınamamalı")
    void shouldRejectMissingItem() {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        Long.MAX_VALUE,
                        request
                )
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                "RECEIVED",
                "RESERVED",
                "DELIVERED"
            }
    )
    @DisplayName("BR-49 Aktif olmayan bulunan eşya reddedilmeli")
    void shouldRejectInactiveFoundItem(ItemStatus status) {

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                status.name(),
                found.getId()
        );

        manager.clear();

        assertThatThrownBy(this::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertNoReceipt(found.getId());
    }

    @Test
    @DisplayName("Kaldırılmış bulunan eşya teslim alınamamalı")
    void shouldRejectRemovedFoundItem() {

        found.removeByOwner();

        itemRepository.saveAndFlush(found);

        assertThatThrownBy(this::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertNoReceipt(found.getId());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz görevli kimliği reddedilmeli")
    void shouldRejectInvalidStaffId(Long staffId) {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staffId,
                        found.getId(),
                        request
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(Long itemId) {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        itemId,
                        request
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null teslim alma isteği reddedilmeli")
    void shouldRejectNullRequest() {

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        found.getId(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t"})
    @DisplayName("Not olmadan teslim alma gerçekleştirilebilmeli")
    void shouldAllowOptionalNotes(String notes) {

        ItemReceiptResponse response =
                receiptService.receiveItem(
                        staff.getId(),
                        found.getId(),
                        new ItemReceiptRequest(notes)
                );

        assertThat(response.notes()).isNull();

        manager.clear();

        ItemReceipt saved = receiptRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getNotes()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli uzunluktaki notlar kaydedilebilmeli")
    void shouldPersistValidNoteLengths(int length) {

        String notes = "A".repeat(length);

        ItemReceiptResponse response =
                receiptService.receiveItem(
                        staff.getId(),
                        found.getId(),
                        new ItemReceiptRequest(notes)
                );

        manager.clear();

        ItemReceipt saved = receiptRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getNotes()).isEqualTo(notes);
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("Geçersiz uzunluktaki notlar kaydedilmemeli")
    void shouldRejectInvalidNoteLengths(int length) {

        ItemReceiptRequest invalidRequest =
                new ItemReceiptRequest(
                        "A".repeat(length)
                );

        assertThatThrownBy(
                () -> receiptService.receiveItem(
                        staff.getId(),
                        found.getId(),
                        invalidRequest
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNoReceipt(found.getId());
    }

    @Test
    @DisplayName("Teslim alma diğer ilanların durumunu değiştirmemeli")
    void shouldNotModifyOtherItems() {

        receive();

        Item otherItem = reloadItem(lost.getId());

        assertThat(otherItem.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertNoReceipt(lost.getId());
    }
}