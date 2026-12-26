package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İlan sorgulama servisi entegrasyon testleri")
class ItemQueryServiceIT {

    @Autowired
    private ItemQueryService service;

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

    private Long otherCategoryId;

    private Long locationId;

    private Long otherLocationId;

    private LocalDate today;

    private ItemFilterRequest emptyFilter;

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

        emptyFilter = ItemFilterRequest.empty();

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

    private Item createItem(
            AppUser owner,
            String title,
            String description,
            ItemType type,
            Long category,
            Long location,
            LocalDate eventDate
    ) {

        Item item = new Item(
                title,
                description,
                type,
                category,
                location,
                owner.getId(),
                eventDate
        );

        return itemRepository.saveAndFlush(item);
    }

    private Item createLostItem(String title) {

        return createItem(
                student,
                title,
                "Kütüphane girişinde kaybettim.",
                ItemType.LOST,
                categoryId,
                locationId,
                today
        );
    }

    private Item createFoundItem(String title) {

        return createItem(
                otherStudent,
                title,
                "Yemekhane yakınında bulundu.",
                ItemType.FOUND,
                otherCategoryId,
                otherLocationId,
                today.minusDays(1)
        );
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

    private ItemPageResponse list(ItemFilterRequest filter) {

        return service.listItems(
                student.getId(),
                filter,
                0,
                20
        );
    }

    private ItemPageResponse search(String keyword) {

        return list(
                new ItemFilterRequest(
                        keyword,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                )
        );
    }

    private ItemFilterRequest dateFilter(
            LocalDate start,
            LocalDate end
    ) {

        return new ItemFilterRequest(
                null,
                null,
                null,
                start,
                end,
                null,
                null
        );
    }

    @Test
    @DisplayName("FR-25 Aktif ilanlar listelenmeli")
    void shouldListActiveItems() {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        ItemPageResponse result = list(emptyFilter);

        assertThat(result.totalElements()).isEqualTo(2L);

        assertThat(result.content()).hasSize(2);
    }

    @Test
    @DisplayName("İlan yoksa boş liste dönmeli")
    void shouldReturnEmptyList() {

        ItemPageResponse result = list(emptyFilter);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isTrue();
    }

    @Test
    @DisplayName("FR-26 İlan detayları doğru dönmeli")
    void shouldReturnItemDetails() {

        Item item = createLostItem("Siyah cüzdan");

        entityManager.clear();

        ItemResponse result = service.getItem(
                student.getId(),
                item.getId()
        );

        assertThat(result.id()).isEqualTo(item.getId());
        assertThat(result.title()).isEqualTo("Siyah cüzdan");
        assertThat(result.itemType()).isEqualTo(ItemType.LOST);
        assertThat(result.status()).isEqualTo(ItemStatus.ACTIVE);
        assertThat(result.categoryId()).isEqualTo(categoryId);
        assertThat(result.locationId()).isEqualTo(locationId);
        assertThat(result.eventDate()).isEqualTo(today);
        assertThat(result.version()).isZero();
    }

    @Test
    @DisplayName("Mevcut olmayan ilan reddedilmeli")
    void shouldRejectMissingItem() {

        assertThatThrownBy(
                () -> service.getItem(
                        student.getId(),
                        Long.MAX_VALUE
                )
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    @DisplayName("FR-27 Yalnızca kişisel ilanlar listelenmeli")
    void shouldListOnlyOwnedItems() {

        Item own = createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        ItemPageResponse result = service.listMyItems(
                student.getId(),
                emptyFilter,
                0,
                20
        );

        assertThat(result.content())
                .extracting(ItemResponse::id)
                .containsExactly(own.getId());
    }

    @Test
    @DisplayName("Başkasının ilanı kişisel listede bulunmamalı")
    void shouldExcludeOtherUsersItems() {

        createFoundItem("Mavi kalem");

        ItemPageResponse result = service.listMyItems(
                student.getId(),
                emptyFilter,
                0,
                20
        );

        assertThat(result.content()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "cüzdan",
            "CÜZDAN",
            "Cüzdan",
            "üzda",
            "  cüzdan  "
    })
    @DisplayName("FR-36 Başlıkta harf duyarsız arama yapılmalı")
    void shouldSearchTitleIgnoringCase(String keyword) {

        Item expected = createLostItem("Siyah Cüzdan");

        createFoundItem("Mavi kalem");

        ItemPageResponse result = search(keyword);

        assertThat(result.content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "kütüphane",
            "KÜTÜPHANE",
            "Kütüphane",
            "girişinde",
            "GİRİŞİNDE"
    })
    @DisplayName("FR-36 Açıklama üzerinden arama yapılmalı")
    void shouldSearchDescription(String keyword) {

        Item expected = createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        assertThat(search(keyword).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("Türkçe noktasız I harfi doğru aranmalı")
    void shouldSearchTurkishDotlessI() {

        Item expected = createLostItem("KIRMIZI ÇANTA");

        createFoundItem("Mavi kalem");

        assertThat(search("kırmızı").content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("Türkçe noktalı İ harfi doğru aranmalı")
    void shouldSearchTurkishDottedI() {

        Item expected = createLostItem("İLETİŞİM CİHAZI");

        createFoundItem("Mavi kalem");

        assertThat(search("iletişim").content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "!"})
    @DisplayName("Özel LIKE karakterleri gerçek metin olarak aranmalı")
    void shouldEscapeLikeCharacters(String keyword) {

        Item expected = createLostItem(
                "Kalem " + keyword + " özel"
        );

        createFoundItem("Normal kalem");

        assertThat(search(keyword).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t"})
    @DisplayName("Boş arama bütün erişilebilir ilanları döndürmeli")
    void shouldIgnoreBlankKeyword(String keyword) {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        assertThat(search(keyword).totalElements()).isEqualTo(2L);
    }

    @Test
    @DisplayName("FR-44 Eşleşmeyen arama boş liste döndürmeli")
    void shouldReturnEmptySearchResult() {

        createLostItem("Siyah cüzdan");

        ItemPageResponse result = search("televizyon");

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
    }

    @Test
    @DisplayName("FR-37 Kategoriye göre filtreleme yapılmalı")
    void shouldFilterByCategory() {

        Item expected = createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                categoryId,
                null,
                null,
                null,
                null,
                null
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("FR-38 Konuma göre filtreleme yapılmalı")
    void shouldFilterByLocation() {

        createLostItem("Siyah cüzdan");

        Item expected = createFoundItem("Mavi kalem");

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                otherLocationId,
                null,
                null,
                null,
                null
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("FR-39 Tarih aralığının iki sınırı dahil edilmeli")
    void shouldIncludeDateBoundaries() {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        createItem(
                student,
                "Eski çanta",
                "Eski tarihli kayıp çanta.",
                ItemType.LOST,
                categoryId,
                locationId,
                today.minusDays(2)
        );

        ItemPageResponse result = list(
                dateFilter(today.minusDays(1), today)
        );

        assertThat(result.totalElements()).isEqualTo(2L);

        assertThat(result.content())
                .extracting(ItemResponse::eventDate)
                .containsExactlyInAnyOrder(
                        today,
                        today.minusDays(1)
                );
    }

    @Test
    @DisplayName("Eşit tarih aralığında yalnızca ilgili gün dönmeli")
    void shouldFilterSingleDay() {

        Item expected = createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        assertThat(list(dateFilter(today, today)).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("Yalnızca başlangıç tarihiyle filtreleme yapılmalı")
    void shouldFilterByStartDate() {

        Item expected = createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        assertThat(list(dateFilter(today, null)).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("Yalnızca bitiş tarihiyle filtreleme yapılmalı")
    void shouldFilterByEndDate() {

        createLostItem("Siyah cüzdan");

        Item expected = createFoundItem("Mavi kalem");

        ItemFilterRequest request = dateFilter(
                null,
                today.minusDays(1)
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("BR-43 Ters tarih aralığı reddedilmeli")
    void shouldRejectReversedDateRange() {

        ItemFilterRequest request = dateFilter(
                today,
                today.minusDays(1)
        );

        assertThatThrownBy(
                () -> list(request)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-40 İlan türüne göre filtreleme yapılmalı")
    void shouldFilterByItemType(ItemType type) {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                null,
                null,
                type,
                null
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::itemType)
                .containsExactly(type);
    }

    @Test
    @DisplayName("FR-41 RECEIVED durumuna göre filtreleme yapılmalı")
    void shouldFilterByReceivedStatus() {

        createLostItem("Siyah cüzdan");

        Item found = createFoundItem("Mavi kalem");

        changeStatus(found, ItemStatus.RECEIVED);

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                null,
                null,
                null,
                ItemStatus.RECEIVED
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::id)
                .containsExactly(found.getId());
    }

    @Test
    @DisplayName("FR-42 Tüm filtreler birlikte uygulanmalı")
    void shouldApplyAllFiltersTogether() {

        Item expected = createLostItem("Siyah cüzdan");

        createLostItem("Kırmızı çanta");

        createFoundItem("Siyah cüzdan");

        createItem(
                student,
                "Siyah cüzdan",
                "Farklı kategoride kayıt.",
                ItemType.LOST,
                otherCategoryId,
                locationId,
                today
        );

        createItem(
                student,
                "Siyah cüzdan",
                "Farklı konumda kayıt.",
                ItemType.LOST,
                categoryId,
                otherLocationId,
                today
        );

        ItemFilterRequest request = new ItemFilterRequest(
                "cüzdan",
                categoryId,
                locationId,
                today,
                today,
                ItemType.LOST,
                ItemStatus.ACTIVE
        );

        assertThat(list(request).content())
                .extracting(ItemResponse::id)
                .containsExactly(expected.getId());
    }

    @Test
    @DisplayName("Birbiriyle uyuşmayan filtreler boş sonuç vermeli")
    void shouldReturnEmptyForConflictingFilters() {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                categoryId,
                otherLocationId,
                null,
                null,
                null,
                null
        );

        assertThat(list(request).content()).isEmpty();
    }

    @Test
    @DisplayName("FR-43 Filtreler temizlenince tüm ilanlar dönmeli")
    void shouldClearFilters() {

        createLostItem("Siyah cüzdan");

        createFoundItem("Mavi kalem");

        assertThat(search("cüzdan").totalElements())
                .isEqualTo(1L);

        assertThat(list(emptyFilter).totalElements())
                .isEqualTo(2L);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 20, 99, 100})
    @DisplayName("BR-45 Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptValidPageSizes(int size) {

        ItemPageResponse result = service.listItems(
                student.getId(),
                emptyFilter,
                0,
                size
        );

        assertThat(result.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101, 1000})
    @DisplayName("BR-45 Geçersiz sayfa boyutları reddedilmeli")
    void shouldRejectInvalidPageSizes(int size) {

        assertThatThrownBy(
                () -> service.listItems(
                        student.getId(),
                        emptyFilter,
                        0,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10, -100})
    @DisplayName("Negatif sayfa numarası reddedilmeli")
    void shouldRejectNegativePage(int page) {

        assertThatThrownBy(
                () -> service.listItems(
                        student.getId(),
                        emptyFilter,
                        page,
                        20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Sayfalama kayıt kaybına veya tekrara yol açmamalı")
    void shouldPaginateWithoutDuplicates() {

        for (int i = 0; i < 5; i++) {
            createLostItem("Test ilanı " + i);
        }

        ItemPageResponse first = service.listItems(
                student.getId(), emptyFilter, 0, 2
        );

        ItemPageResponse second = service.listItems(
                student.getId(), emptyFilter, 1, 2
        );

        ItemPageResponse last = service.listItems(
                student.getId(), emptyFilter, 2, 2
        );

        assertThat(first.totalElements()).isEqualTo(5L);
        assertThat(first.totalPages()).isEqualTo(3);
        assertThat(first.first()).isTrue();
        assertThat(first.last()).isFalse();

        assertThat(second.content()).hasSize(2);

        assertThat(last.content()).hasSize(1);
        assertThat(last.last()).isTrue();

        List<Long> ids = List.of(first, second, last)
                .stream()
                .flatMap(page -> page.content().stream())
                .map(ItemResponse::id)
                .toList();

        assertThat(ids).hasSize(5).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Son sayfa aşıldığında boş liste dönmeli")
    void shouldReturnEmptyPageBeyondLimit() {

        createLostItem("Siyah cüzdan");

        ItemPageResponse result = service.listItems(
                student.getId(),
                emptyFilter,
                100,
                20
        );

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-46 Aynı oluşturulma zamanında ID azalan sıralanmalı")
    void shouldOrderByDescendingIdWhenDatesEqual() {

        Item first = createLostItem("Birinci ilan");

        Item second = createLostItem("İkinci ilan");

        Item third = createLostItem("Üçüncü ilan");

        assertThat(first.getCreatedAt())
                .isEqualTo(second.getCreatedAt())
                .isEqualTo(third.getCreatedAt());

        assertThat(list(emptyFilter).content())
                .extracting(ItemResponse::id)
                .containsExactly(
                        third.getId(),
                        second.getId(),
                        first.getId()
                );
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RESERVED",
                    "DELIVERED",
                    "REMOVED"
            }
    )
    @DisplayName("BR-47 Gizli bulunan ilanlar genel listede olmamalı")
    void shouldHidePrivateFoundItems(ItemStatus status) {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, status);

        assertThat(list(emptyFilter).content()).isEmpty();
    }

    @Test
    @DisplayName("Kapatılmış kayıp ilanı genel listede görünmemeli")
    void shouldHideClosedLostItem() {

        Item item = createLostItem("Siyah cüzdan");

        changeStatus(item, ItemStatus.CLOSED);

        assertThat(list(emptyFilter).content()).isEmpty();
    }

    @Test
    @DisplayName("Teslim alınmış ilan genel listede görünmeli")
    void shouldShowReceivedItem() {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, ItemStatus.RECEIVED);

        assertThat(list(emptyFilter).content())
                .extracting(ItemResponse::id)
                .containsExactly(item.getId());
    }

    @Test
    @DisplayName("Durum filtresi görünürlük kuralını aşamamalı")
    void shouldNotBypassVisibilityWithStatusFilter() {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, ItemStatus.RESERVED);

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                null,
                null,
                null,
                ItemStatus.RESERVED
        );

        assertThat(list(request).content()).isEmpty();
    }

    @Test
    @DisplayName("Anahtar kelime gizli ilanları açığa çıkarmamalı")
    void shouldNotExposeHiddenItemsDuringSearch() {

        Item item = createFoundItem("Gizli telefon");

        changeStatus(item, ItemStatus.REMOVED);

        assertThat(search("telefon").content()).isEmpty();
    }

    @Test
    @DisplayName("Öğrenci kendi kapatılmış ilanını görebilmeli")
    void shouldShowClosedItemToOwner() {

        Item item = createLostItem("Siyah cüzdan");

        changeStatus(item, ItemStatus.CLOSED);

        ItemPageResponse result = service.listMyItems(
                student.getId(),
                emptyFilter,
                0,
                20
        );

        assertThat(result.content())
                .extracting(ItemResponse::id)
                .containsExactly(item.getId());
    }

    @Test
    @DisplayName("Kişisel ilanlarda arama kullanıcıya özel olmalı")
    void shouldSearchOnlyPersonalItems() {

        Item own = createLostItem("Siyah cüzdan");

        createFoundItem("Siyah cüzdan");

        ItemFilterRequest request = new ItemFilterRequest(
                "cüzdan",
                null,
                null,
                null,
                null,
                null,
                null
        );

        ItemPageResponse result = service.listMyItems(
                student.getId(),
                request,
                0,
                20
        );

        assertThat(result.content())
                .extracting(ItemResponse::id)
                .containsExactly(own.getId());
    }

    @Test
    @DisplayName("Görevli kaldırılan ilanları inceleyebilmeli")
    void shouldAllowStaffToInspectRemovedItems() {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, ItemStatus.REMOVED);

        ItemPageResponse result = service.listItems(
                staff.getId(),
                emptyFilter,
                0,
                20
        );

        assertThat(result.content())
                .extracting(ItemResponse::id)
                .containsExactly(item.getId());
    }

    @Test
    @DisplayName("Yönetici gizli ilanları genel listede görmemeli")
    void shouldRestrictAdminVisibility() {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, ItemStatus.REMOVED);

        ItemPageResponse result = service.listItems(
                admin.getId(),
                emptyFilter,
                0,
                20
        );

        assertThat(result.content()).isEmpty();
    }

    @Test
    @DisplayName("Başkasının kaldırılan ilan detayına erişilememeli")
    void shouldRejectHiddenItemDetails() {

        Item item = createFoundItem("Mavi kalem");

        changeStatus(item, ItemStatus.REMOVED);

        assertThatThrownBy(
                () -> service.getItem(
                        student.getId(),
                        item.getId()
                )
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    @DisplayName("Pasif hesap ilanları listeleyememeli")
    void shouldRejectInactiveStudent() {

        student.deactivate();

        userRepository.saveAndFlush(student);

        entityManager.clear();

        assertThatThrownBy(
                () -> list(emptyFilter)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz kategori kimliği reddedilmeli")
    void shouldRejectInvalidCategoryId(Long id) {

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                id,
                null,
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(
                () -> list(request)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz konum kimliği reddedilmeli")
    void shouldRejectInvalidLocationId(Long id) {

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                id,
                null,
                null,
                null,
                null
        );

        assertThatThrownBy(
                () -> list(request)
        ).isInstanceOf(ConstraintViolationException.class);
    }
        @Test
    @DisplayName("BR-46 Yeni ilan eski ilandan önce listelenmeli")
    void shouldOrderByCreationTimeDescending() {

        Long newerId = jdbcTemplate.queryForObject(
                """
                INSERT INTO items (
                    title,
                    description,
                    item_type,
                    category_id,
                    location_id,
                    owner_id,
                    event_date,
                    created_at
                )
                VALUES (
                    'Yeni ilan',
                    'Yeni tarihli ilan açıklaması',
                    'LOST',
                    ?, ?, ?, ?,
                    CURRENT_TIMESTAMP
                )
                RETURNING id
                """,
                Long.class,
                categoryId,
                locationId,
                student.getId(),
                today
        );

        Long olderId = jdbcTemplate.queryForObject(
                """
                INSERT INTO items (
                    title,
                    description,
                    item_type,
                    category_id,
                    location_id,
                    owner_id,
                    event_date,
                    created_at
                )
                VALUES (
                    'Eski ilan',
                    'Eski tarihli ilan açıklaması',
                    'LOST',
                    ?, ?, ?, ?,
                    CURRENT_TIMESTAMP - INTERVAL '1 day'
                )
                RETURNING id
                """,
                Long.class,
                categoryId,
                locationId,
                student.getId(),
                today.minusDays(1)
        );

        assertThat(newerId).isLessThan(olderId);

        assertThat(list(emptyFilter).content())
                .extracting(ItemResponse::id)
                .containsExactly(newerId, olderId);
    }
}