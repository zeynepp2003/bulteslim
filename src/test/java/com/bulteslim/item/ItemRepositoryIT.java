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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İlan veritabanı entegrasyon testleri")
class ItemRepositoryIT {

    @Autowired
    private ItemRepository items;

    @Autowired
    private UserRepository users;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager manager;

    private Long owner;

    private Long category;

    private Long location;

    private LocalDate today;

    @BeforeEach
    void setUp() {

        String key = UUID.randomUUID().toString();

        owner = users.saveAndFlush(
                new AppUser(
                        "Ayşe",
                        "Kaya",
                        key + "@example.com",
                        "test-password-hash"
                )
        ).getId();

        category = jdbc.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        location = jdbc.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );
    }

    private Item save(ItemType type) {

        return items.saveAndFlush(
                new Item(
                        "  Mavi kalem  ",
                        "Kütüphanede mavi kalem",
                        type,
                        category,
                        location,
                        owner,
                        today
                )
        );
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-19 ve FR-20 İlan kaydedilebilmeli")
    void shouldCreateAndReloadItem(ItemType type) {

        Item saved = save(type);

        assertThat(saved.getItemNumber())
                .matches("BT-[0-9]{4}-[0-9]{6,}");

        assertThat(saved.getCreatedAt()).isNotNull();

        assertThat(saved.getUpdatedAt()).isNotNull();

        manager.clear();

        Item item = items.findByItemNumber(
                saved.getItemNumber()
        ).orElseThrow();

        assertThat(item.getTitle()).isEqualTo("Mavi kalem");

        assertThat(item.getStatus()).isEqualTo(ItemStatus.ACTIVE);

        assertThat(item.getItemType()).isEqualTo(type);

        assertThat(item.getVersion()).isZero();

        assertThat(item.getOwnerId()).isEqualTo(owner);

        assertThat(item.getEventDate()).isEqualTo(today);

        assertThat(item.getCategoryId()).isEqualTo(category);

        assertThat(item.getLocationId()).isEqualTo(location);
    }

    @Test
    @DisplayName("FR-23 İlan numaraları benzersiz olmalı")
    void shouldGenerateDistinctNumbers() {

        Item first = save(ItemType.LOST);

        Item second = save(ItemType.FOUND);

        assertThat(first.getItemNumber())
                .isNotEqualTo(second.getItemNumber());
    }

    @Test
    @DisplayName("FR-27 Kullanıcının ilanları listelenebilmeli")
    void shouldListItemsByOwner() {

        save(ItemType.LOST);

        save(ItemType.FOUND);

        assertThat(
                items.findByOwnerId(
                        owner,
                        PageRequest.of(0, 10)
                ).getTotalElements()
        ).isEqualTo(2L);
    }

    @Test
    @DisplayName("FR-34 Gelecek tarih reddedilmeli")
    void shouldRejectTomorrow() {

        assertThatThrownBy(() -> items.saveAndFlush(
                new Item(
                        "Kalem",
                        "Kütüphanede mavi kalem",
                        ItemType.LOST,
                        category,
                        location,
                        owner,
                        today.plusDays(1)
                )
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 101})
    @DisplayName("Geçersiz başlık uzunluğu reddedilmeli")
    void shouldRejectInvalidTitleLength(int length) {

        assertThatThrownBy(() -> items.saveAndFlush(
                new Item(
                        "a".repeat(length),
                        "Kütüphanede mavi kalem",
                        ItemType.LOST,
                        category,
                        location,
                        owner,
                        today
                )
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 100})
    @DisplayName("Geçerli başlık sınırları kabul edilmeli")
    void shouldAcceptValidTitleLength(int length) {

        Item item = items.saveAndFlush(
                new Item(
                        "a".repeat(length),
                        "Kütüphanede mavi kalem",
                        ItemType.LOST,
                        category,
                        location,
                        owner,
                        today
                )
        );

        assertThat(item.getTitle()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {9, 1001})
    @DisplayName("Geçersiz açıklama uzunluğu reddedilmeli")
    void shouldRejectInvalidDescriptionLength(int length) {

        assertThatThrownBy(() -> items.saveAndFlush(
                new Item(
                        "Kalem",
                        "a".repeat(length),
                        ItemType.FOUND,
                        category,
                        location,
                        owner,
                        today
                )
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 1000})
    @DisplayName("Geçerli açıklama sınırları kabul edilmeli")
    void shouldAcceptValidDescriptionLength(int length) {

        Item item = items.saveAndFlush(
                new Item(
                        "Kalem",
                        "a".repeat(length),
                        ItemType.FOUND,
                        category,
                        location,
                        owner,
                        today
                )
        );

        assertThat(item.getDescription()).hasSize(length);
    }

    @Test
    @DisplayName("BR-24 Pasif kategori reddedilmeli")
    void shouldRejectInactiveCategory() {

        jdbc.update(
                "UPDATE categories SET is_active = false WHERE id = ?",
                category
        );

        assertThatThrownBy(() -> save(ItemType.LOST))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("BR-25 Pasif konum reddedilmeli")
    void shouldRejectInactiveLocation() {

        jdbc.update(
                "UPDATE locations SET is_active = false WHERE id = ?",
                location
        );

        assertThatThrownBy(() -> save(ItemType.FOUND))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "ADMIN"})
    @DisplayName("BR-18 Öğrenci olmayan ilan oluşturamamalı")
    void shouldRejectNonStudentOwner(String role) {

        jdbc.update(
                "UPDATE users SET role = ? WHERE id = ?",
                role,
                owner
        );

        assertThatThrownBy(() -> save(ItemType.LOST))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Pasif öğrenci ilan oluşturamamalı")
    void shouldRejectInactiveStudent() {

        jdbc.update(
                "UPDATE users SET is_active = false WHERE id = ?",
                owner
        );

        assertThatThrownBy(() -> save(ItemType.LOST))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("BR-26 İlan numarası değiştirilememeli")
    void shouldProtectItemNumber() {

        Long id = save(ItemType.LOST).getId();

        assertThatThrownBy(() -> jdbc.update(
                """
                UPDATE items
                SET item_number = 'BT-2000-999999'
                WHERE id = ?
                """,
                id
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Kayıp ilanı teslim edildi durumuna geçememeli")
    void shouldRejectDeliveryOfLostItem() {

        Long id = save(ItemType.LOST).getId();

        assertThatThrownBy(() -> jdbc.update(
                """
                UPDATE items
                SET status = 'DELIVERED'
                WHERE id = ?
                """,
                id
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Bulunan ilanı CLOSED durumuna geçememeli")
    void shouldRejectClosedFoundItem() {

        Long id = save(ItemType.FOUND).getId();

        assertThatThrownBy(() -> jdbc.update(
                """
                UPDATE items
                SET status = 'CLOSED'
                WHERE id = ?
                """,
                id
        )).isInstanceOf(DataIntegrityViolationException.class);
    }
}