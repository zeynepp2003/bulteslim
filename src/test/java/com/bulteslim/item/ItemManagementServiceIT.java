package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.exception.InvalidItemException;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.exception.StaleItemVersionException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İlan yönetimi servis entegrasyon testleri")
class ItemManagementServiceIT {

    private static final String REASON =
            "İlan içeriği kullanım kurallarına uygun değildir.";

    @Autowired
    private ItemService service;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private AppUser student;

    private AppUser otherStudent;

    private AppUser staff;

    private AppUser admin;

    private Long categoryId;

    private Long locationId;

    private Long otherCategoryId;

    private Long otherLocationId;

    private LocalDate today;

    private Item lost;

    private Item found;

    private UpdateItemRequest updateRequest;

    private RemoveItemRequest removeRequest;

    @BeforeEach
    void setUp() {

        student = createUser(Role.STUDENT);

        otherStudent = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

        admin = createUser(Role.ADMIN);

        categoryId = createCategory();

        otherCategoryId = createCategory();

        locationId = createLocation();

        otherLocationId = createLocation();

        today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );

        lost = createItem(ItemType.LOST);

        found = createItem(ItemType.FOUND);

        updateRequest = new UpdateItemRequest(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                otherCategoryId,
                otherLocationId,
                today.minusDays(1)
        );

        removeRequest = new RemoveItemRequest(REASON);

        entityManager.clear();
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Long createCategory() {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );
    }

    private Long createLocation() {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );
    }

    private Item createItem(ItemType type) {

        return itemRepository.saveAndFlush(
                new Item(
                        "Siyah cüzdan",
                        "Kütüphane girişinde bulunan cüzdan.",
                        type,
                        categoryId,
                        locationId,
                        student.getId(),
                        today
                )
        );
    }

    private Item reload(Item item) {

        entityManager.flush();
        entityManager.clear();

        return itemRepository.findById(item.getId())
                .orElseThrow();
    }

    private ItemResponse update(Item item) {

        return service.updateItem(
                student.getId(),
                item.getId(),
                item.getVersion(),
                updateRequest
        );
    }

    private void removeOwn(Item item) {

        service.removeOwnItem(
                student.getId(),
                item.getId(),
                item.getVersion()
        );
    }

    private ItemResponse close(Item item) {

        return service.closeItem(
                student.getId(),
                item.getId(),
                item.getVersion()
        );
    }

    private ItemResponse removeByStaff(Item item) {

        return service.removeItemByStaff(
                staff.getId(),
                item.getId(),
                item.getVersion(),
                removeRequest
        );
    }

    private long auditCount(Item item) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                """,
                Long.class,
                item.getId()
        );
    }

    private void assertAudit(
            Item item,
            Long actorId,
            String action
    ) {

        entityManager.flush();

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND actor_id = ?
                    AND action = ?
                    AND created_at IS NOT NULL
                """,
                Long.class,
                item.getId(),
                actorId,
                action
        );

        assertThat(count).isEqualTo(1L);
    }

    private void changeStatus(Item item, ItemStatus status) {

        if (status == ItemStatus.REMOVED) {

            jdbcTemplate.update(
                    """
                    UPDATE items
                    SET status = 'REMOVED',
                        removed_by = owner_id,
                        removed_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """,
                    item.getId()
            );

        } else {

            jdbcTemplate.update(
                    "UPDATE items SET status = ? WHERE id = ?",
                    status.name(),
                    item.getId()
            );
        }

        entityManager.clear();
    }

    private void deactivate(AppUser user) {

        user.deactivate();

        userRepository.saveAndFlush(user);

        entityManager.clear();
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-28 İlan güncellemesi veritabanına yansımalı")
    void shouldPersistItemUpdate(ItemType type) {

        Item item = type == ItemType.LOST ? lost : found;

        update(item);

        Item updated = reload(item);

        assertThat(updated.getTitle()).isEqualTo("Kırmızı çanta");

        assertThat(updated.getDescription())
                .isEqualTo("Yemekhane girişinde kayboldu.");

        assertThat(updated.getCategoryId())
                .isEqualTo(otherCategoryId);

        assertThat(updated.getLocationId())
                .isEqualTo(otherLocationId);

        assertThat(updated.getEventDate())
                .isEqualTo(today.minusDays(1));
    }

    @Test
    @DisplayName("Güncelleme yanıtı doğru verileri içermeli")
    void shouldReturnUpdatedResponse() {

        ItemResponse response = update(lost);

        assertThat(response.id()).isEqualTo(lost.getId());

        assertThat(response.title()).isEqualTo("Kırmızı çanta");

        assertThat(response.status()).isEqualTo(ItemStatus.ACTIVE);

        assertThat(response.version()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-36 Değiştirilemeyen alanlar korunmalı")
    void shouldPreserveImmutableFields() {

        update(lost);

        Item updated = reload(lost);

        assertThat(updated.getId()).isEqualTo(lost.getId());

        assertThat(updated.getOwnerId())
                .isEqualTo(lost.getOwnerId());

        assertThat(updated.getItemNumber())
                .isEqualTo(lost.getItemNumber());

        assertThat(updated.getItemType())
                .isEqualTo(lost.getItemType());

        assertThat(updated.getCreatedAt())
                .isEqualTo(lost.getCreatedAt());

        assertThat(updated.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("Güncelleme sürümü bir artırmalı")
    void shouldIncrementVersionAfterUpdate() {

        long initialVersion = lost.getVersion();

        update(lost);

        assertThat(reload(lost).getVersion())
                .isEqualTo(initialVersion + 1);
    }

    @Test
    @DisplayName("Aynı bilgilerle güncelleme sürümü artırmamalı")
    void shouldPreserveVersionWhenNothingChanges() {

        UpdateItemRequest request = new UpdateItemRequest(
                lost.getTitle(),
                lost.getDescription(),
                lost.getCategoryId(),
                lost.getLocationId(),
                lost.getEventDate()
        );

        service.updateItem(
                student.getId(),
                lost.getId(),
                lost.getVersion(),
                request
        );

        assertThat(reload(lost).getVersion())
                .isEqualTo(lost.getVersion());

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("İlan güncellemesi denetim kaydı oluşturmalı")
    void shouldAuditItemUpdate() {

        update(lost);

        assertAudit(
                lost,
                student.getId(),
                "ITEM_UPDATED"
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND old_value ->> 'version' = '0'
                    AND new_value ->> 'version' = '1'
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-30 Başkasının ilanı güncellenememeli")
    void shouldRejectUpdatingAnotherStudentsItem() {

        assertThatThrownBy(
                () -> service.updateItem(
                        otherStudent.getId(),
                        lost.getId(),
                        lost.getVersion(),
                        updateRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci olmayan ilan güncelleyememeli")
    void shouldRejectNonStudentUpdate(Role role) {

        AppUser actor = role == Role.STAFF ? staff : admin;

        assertThatThrownBy(
                () -> service.updateItem(
                        actor.getId(),
                        lost.getId(),
                        lost.getVersion(),
                        updateRequest
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif öğrenci ilan güncelleyememeli")
    void shouldRejectInactiveStudentUpdate() {

        deactivate(student);

        assertThatThrownBy(
                () -> update(lost)
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RECEIVED",
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("BR-35 Aktif olmayan ilan güncellenememeli")
    void shouldRejectUpdatingInactiveItem(ItemStatus status) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        assertThatThrownBy(
                () -> update(item)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(item)).isZero();
    }

    @Test
    @DisplayName("Geçersiz kategoriyle güncelleme reddedilmeli")
    void shouldRejectMissingCategory() {

        UpdateItemRequest request = new UpdateItemRequest(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                Long.MAX_VALUE,
                locationId,
                today
        );

        assertThatThrownBy(
                () -> service.updateItem(
                        student.getId(),
                        lost.getId(),
                        0L,
                        request
                )
        ).isInstanceOf(InvalidItemException.class);
    }

    @Test
    @DisplayName("Geçersiz konumla güncelleme reddedilmeli")
    void shouldRejectMissingLocation() {

        UpdateItemRequest request = new UpdateItemRequest(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                categoryId,
                Long.MAX_VALUE,
                today
        );

        assertThatThrownBy(
                () -> service.updateItem(
                        student.getId(),
                        lost.getId(),
                        0L,
                        request
                )
        ).isInstanceOf(InvalidItemException.class);
    }

    @Test
    @DisplayName("Pasif kategoriyle güncelleme reddedilmeli")
    void shouldRejectInactiveCategory() {

        jdbcTemplate.update(
                "UPDATE categories SET is_active = FALSE WHERE id = ?",
                otherCategoryId
        );

        assertThatThrownBy(
                () -> update(lost)
        ).isInstanceOf(InvalidItemException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("Pasif konumla güncelleme reddedilmeli")
    void shouldRejectInactiveLocation() {

        jdbcTemplate.update(
                "UPDATE locations SET is_active = FALSE WHERE id = ?",
                otherLocationId
        );

        assertThatThrownBy(
                () -> update(lost)
        ).isInstanceOf(InvalidItemException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("FR-34 Gelecek tarihli güncelleme reddedilmeli")
    void shouldRejectFutureEventDate() {

        UpdateItemRequest request = new UpdateItemRequest(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                categoryId,
                locationId,
                today.plusDays(1)
        );

        assertThatThrownBy(
                () -> service.updateItem(
                        student.getId(),
                        lost.getId(),
                        0L,
                        request
                )
        ).isInstanceOf(InvalidItemException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("Bugünün tarihiyle güncelleme kabul edilmeli")
    void shouldAcceptTodayForUpdate() {

        UpdateItemRequest request = new UpdateItemRequest(
                "Yeni ilan başlığı",
                "Güncellenmiş ilan açıklaması.",
                categoryId,
                locationId,
                today
        );

        ItemResponse response = service.updateItem(
                student.getId(),
                lost.getId(),
                0L,
                request
        );

        assertThat(response.eventDate()).isEqualTo(today);
    }

    @Test
    @DisplayName("Olmayan ilan güncellenememeli")
    void shouldRejectUpdatingMissingItem() {

        assertThatThrownBy(
                () -> service.updateItem(
                        student.getId(),
                        Long.MAX_VALUE,
                        0L,
                        updateRequest
                )
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-29 İlan sahibi ilanını kaldırabilmeli")
    void shouldRemoveOwnedItem(ItemType type) {

        Item item = type == ItemType.LOST ? lost : found;

        removeOwn(item);

        Item removed = reload(item);

        assertThat(removed.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(removed.getRemovedBy())
                .isEqualTo(student.getId());

        assertThat(removed.getRemovedAt()).isNotNull();

        assertThat(removed.getRemovalReason()).isNull();

        assertThat(removed.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-41 Kaldırılan ilan fiziksel silinmemeli")
    void shouldPreserveRemovedItemInDatabase() {

        removeOwn(lost);

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM items
                WHERE id = ?
                    AND status = 'REMOVED'
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("İlan sahibi kaldırma işlemi kaydedilmeli")
    void shouldAuditOwnerRemoval() {

        removeOwn(lost);

        assertAudit(
                lost,
                student.getId(),
                "ITEM_REMOVED"
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND old_value ->> 'status' = 'ACTIVE'
                    AND new_value ->> 'status' = 'REMOVED'
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-30 Başkasının ilanı kaldırılamamalı")
    void shouldRejectRemovingAnotherStudentsItem() {

        assertThatThrownBy(
                () -> service.removeOwnItem(
                        otherStudent.getId(),
                        lost.getId(),
                        0L
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RECEIVED",
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("BR-37 Aktif olmayan ilan kaldırılamamalı")
    void shouldRejectInvalidOwnerRemoval(ItemStatus status) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        assertThatThrownBy(
                () -> removeOwn(item)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(item)).isZero();
    }

    @Test
    @DisplayName("Pasif öğrenci ilan kaldıramamalı")
    void shouldRejectInactiveOwnerRemoval() {

        deactivate(student);

        assertThatThrownBy(
                () -> removeOwn(lost)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("FR-35 Kayıp eşya ilanı kapatılabilmeli")
    void shouldCloseLostItem() {

        ItemResponse response = close(lost);

        Item closed = reload(lost);

        assertThat(response.status())
                .isEqualTo(ItemStatus.CLOSED);

        assertThat(closed.getStatus())
                .isEqualTo(ItemStatus.CLOSED);

        assertThat(closed.getVersion()).isEqualTo(1L);

        assertThat(closed.getRemovedBy()).isNull();

        assertThat(closed.getRemovedAt()).isNull();
    }

    @Test
    @DisplayName("İlan kapatma denetim kaydı oluşturmalı")
    void shouldAuditItemClosure() {

        close(lost);

        assertAudit(
                lost,
                student.getId(),
                "ITEM_CLOSED"
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND old_value ->> 'status' = 'ACTIVE'
                    AND new_value ->> 'status' = 'CLOSED'
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("Bulunan eşya ilanı kapatılamamalı")
    void shouldRejectClosingFoundItem() {

        assertThatThrownBy(
                () -> close(found)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(found)).isZero();
    }

    @Test
    @DisplayName("Başkasının kayıp ilanı kapatılamamalı")
    void shouldRejectClosingAnotherStudentsItem() {

        assertThatThrownBy(
                () -> service.closeItem(
                        otherStudent.getId(),
                        lost.getId(),
                        0L
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("Kapatılmış ilan tekrar kapatılamamalı")
    void shouldRejectRepeatedClosure() {

        close(lost);

        Item current = reload(lost);

        assertThatThrownBy(
                () -> close(current)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(lost)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Kaldırılmış ilan kapatılamamalı")
    void shouldRejectClosingRemovedItem() {

        removeOwn(lost);

        Item current = reload(lost);

        assertThatThrownBy(
                () -> close(current)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(lost)).isEqualTo(1L);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-31 Görevli aktif ilanı kaldırabilmeli")
    void shouldAllowStaffRemoval(ItemType type) {

        Item item = type == ItemType.LOST ? lost : found;

        removeByStaff(item);

        Item removed = reload(item);

        assertThat(removed.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(removed.getRemovedBy())
                .isEqualTo(staff.getId());

        assertThat(removed.getRemovalReason())
                .isEqualTo(REASON);

        assertThat(removed.getRemovedAt()).isNotNull();

        assertThat(removed.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Görevli teslim alınmış ilanı kaldırabilmeli")
    void shouldAllowStaffToRemoveReceivedItem() {

        changeStatus(found, ItemStatus.RECEIVED);

        removeByStaff(found);

        Item removed = reload(found);

        assertThat(removed.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(removed.getRemovedBy())
                .isEqualTo(staff.getId());
    }

    @Test
    @DisplayName("FR-80 Görevli kaldırma gerekçesi kaydedilmeli")
    void shouldAuditStaffRemovalReason() {

        changeStatus(found, ItemStatus.RECEIVED);

        removeByStaff(found);

        assertAudit(
                found,
                staff.getId(),
                "ITEM_REMOVED"
        );

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                    AND old_value ->> 'status' = 'RECEIVED'
                    AND new_value ->> 'status' = 'REMOVED'
                    AND new_value ->> 'reason' = ?
                """,
                Long.class,
                found.getId(),
                REASON
        );

        assertThat(count).isEqualTo(1L);
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("Görevli geçersiz durumdaki ilanı kaldıramamalı")
    void shouldRejectInvalidStaffRemovalStatus(
            ItemStatus status
    ) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        assertThatThrownBy(
                () -> removeByStaff(item)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(auditCount(item)).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Görevli olmayan gerekçeli kaldırma yapamamalı")
    void shouldRejectUnauthorizedStaffRemoval(Role role) {

        AppUser actor = role == Role.ADMIN ? admin : student;

        assertThatThrownBy(
                () -> service.removeItemByStaff(
                        actor.getId(),
                        lost.getId(),
                        0L,
                        removeRequest
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("Pasif görevli ilan kaldıramamalı")
    void shouldRejectInactiveStaff() {

        deactivate(staff);

        assertThatThrownBy(
                () -> removeByStaff(found)
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(found)).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {9, 501})
    @DisplayName("Geçersiz gerekçe servis seviyesinde reddedilmeli")
    void shouldRejectInvalidRemovalReason(int length) {

        RemoveItemRequest request = new RemoveItemRequest(
                "a".repeat(length)
        );

        assertThatThrownBy(
                () -> service.removeItemByStaff(
                        staff.getId(),
                        lost.getId(),
                        0L,
                        request
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertThat(auditCount(lost)).isZero();
    }

    @Test
    @DisplayName("BR-88 Eski sürümle ilan güncellenememeli")
    void shouldRejectStaleUpdate() {

        update(lost);

        entityManager.clear();

        assertThatThrownBy(
                () -> update(lost)
        ).isInstanceOf(StaleItemVersionException.class);

        assertThat(auditCount(lost)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Eski sürümle ilan kaldırılamamalı")
    void shouldRejectStaleOwnerRemoval() {

        update(lost);

        entityManager.clear();

        assertThatThrownBy(
                () -> removeOwn(lost)
        ).isInstanceOf(StaleItemVersionException.class);

        assertThat(auditCount(lost)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Eski sürümle ilan kapatılamamalı")
    void shouldRejectStaleClosure() {

        update(lost);

        entityManager.clear();

        assertThatThrownBy(
                () -> close(lost)
        ).isInstanceOf(StaleItemVersionException.class);

        assertThat(auditCount(lost)).isEqualTo(1L);
    }

    @Test
    @DisplayName("Görevli eski sürümle ilan kaldıramamalı")
    void shouldRejectStaleStaffRemoval() {

        update(found);

        entityManager.clear();

        assertThatThrownBy(
                () -> removeByStaff(found)
        ).isInstanceOf(StaleItemVersionException.class);

        assertThat(auditCount(found)).isEqualTo(1L);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1, -100})
    @DisplayName("Geçersiz sürüm numarası reddedilmeli")
    void shouldRejectInvalidVersion(Long version) {

        assertThatThrownBy(
                () -> service.updateItem(
                        student.getId(),
                        lost.getId(),
                        version,
                        updateRequest
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(Long id) {

        assertThatThrownBy(
                () -> service.closeItem(
                        student.getId(),
                        id,
                        0L
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidUserId(Long id) {

        assertThatThrownBy(
                () -> service.removeOwnItem(
                        id,
                        lost.getId(),
                        0L
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Ardışık güncelleme ve kapatma geçmişi korunmalı")
    void shouldPreserveSequentialOperationHistory() {

        update(lost);

        Item updated = reload(lost);

        close(updated);

        Item closed = reload(lost);

        assertThat(closed.getVersion()).isEqualTo(2L);

        assertThat(closed.getStatus())
                .isEqualTo(ItemStatus.CLOSED);

        assertThat(closed.getTitle())
                .isEqualTo("Kırmızı çanta");

        assertThat(auditCount(lost)).isEqualTo(2L);

        assertAudit(
                lost,
                student.getId(),
                "ITEM_UPDATED"
        );

        assertAudit(
                lost,
                student.getId(),
                "ITEM_CLOSED"
        );
    }
}