package com.bulteslim.item;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("İlan sorgulama servisi birim testleri")
class ItemQueryServiceTest {

    private static final Long USER_ID = 1L;

    private static final Long ITEM_ID = 10L;

    private static final Long OTHER_USER_ID = 2L;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserRepository userRepository;

    private ItemQueryService service;

    private AppUser user;

    private ItemFilterRequest filter;

    @BeforeEach
    void setUp() {

        service = new ItemQueryService(
                itemRepository,
                userRepository
        );

        user = new AppUser(
                "Zeynep",
                "Demir",
                "student@example.com",
                "test-password-hash"
        );

        ReflectionTestUtils.setField(user, "id", USER_ID);

        filter = ItemFilterRequest.empty();
    }

    private void prepareUser(Role role) {

        user.changeRole(role);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private Item createItem(
            Long ownerId,
            ItemStatus status
    ) {

        ItemType type = status == ItemStatus.CLOSED
                ? ItemType.LOST : ItemType.FOUND;

        Item item = new Item(
                "Siyah cüzdan",
                "Kütüphanede bulunan siyah cüzdan",
                type,
                1L,
                1L,
                ownerId,
                LocalDate.of(2026, 12, 20)
        );

        ReflectionTestUtils.setField(item, "id", ITEM_ID);

        ReflectionTestUtils.setField(
                item,
                "itemNumber",
                "BT-2026-000001"
        );

        ReflectionTestUtils.setField(item, "status", status);

        return item;
    }

    private void prepareItem(
            Long ownerId,
            ItemStatus status
    ) {

        Item item = createItem(ownerId, status);

        when(itemRepository.findById(ITEM_ID))
                .thenReturn(Optional.of(item));
    }

    @SuppressWarnings("unchecked")
    private void prepareEmptyPage() {

        when(itemRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenAnswer(invocation -> {

            Pageable pageable = invocation.getArgument(1);

            return Page.empty(pageable);
        });
    }

    @Test
    @DisplayName("FR-25 Öğrenci ilanları listeleyebilmeli")
    void shouldListItemsForStudent() {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        ItemPageResponse result = service.listItems(
                USER_ID, filter, 0, 20
        );

        assertThat(result).isNotNull();
        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Aktif roller genel listeye erişebilmeli")
    void shouldAllowActiveRolesToListItems(Role role) {

        prepareUser(role);

        prepareEmptyPage();

        ItemPageResponse result = service.listItems(
                USER_ID, filter, 0, 20
        );

        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("Pasif kullanıcı ilan listeleyememeli")
    void shouldRejectInactiveUser() {

        user.deactivate();

        prepareUser(Role.STUDENT);

        assertThatThrownBy(
                () -> service.listItems(USER_ID, filter, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Olmayan kullanıcı ilan listeleyememeli")
    void shouldRejectMissingUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> service.listItems(USER_ID, filter, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("FR-27 Öğrenci kişisel ilanlarını listeleyebilmeli")
    void shouldListPersonalItems() {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        ItemPageResponse result = service.listMyItems(
                USER_ID, filter, 0, 20
        );

        assertThat(result.content()).isEmpty();
        assertThat(result.page()).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"ADMIN", "STAFF"}
    )
    @DisplayName("Öğrenci olmayan kişisel ilanlara erişememeli")
    void shouldRejectPersonalListForNonStudents(Role role) {

        prepareUser(role);

        assertThatThrownBy(
                () -> service.listMyItems(USER_ID, filter, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("Pasif kullanıcı kişisel ilanları görememeli")
    void shouldRejectInactivePersonalList() {

        user.deactivate();

        prepareUser(Role.STUDENT);

        assertThatThrownBy(
                () -> service.listMyItems(USER_ID, filter, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemRepository);
    }

    @Test
    @DisplayName("FR-26 Aktif ilan detayları görüntülenebilmeli")
    void shouldReturnActiveItemDetails() {

        prepareUser(Role.STUDENT);

        prepareItem(OTHER_USER_ID, ItemStatus.ACTIVE);

        ItemResponse result = service.getItem(USER_ID, ITEM_ID);

        assertThat(result.id()).isEqualTo(ITEM_ID);

        assertThat(result.itemNumber())
                .isEqualTo("BT-2026-000001");

        assertThat(result.title()).isEqualTo("Siyah cüzdan");

        assertThat(result.status()).isEqualTo(ItemStatus.ACTIVE);

        verify(itemRepository).findById(ITEM_ID);
    }

    @Test
    @DisplayName("Teslim alınmış ilan görüntülenebilmeli")
    void shouldReturnReceivedItem() {

        prepareUser(Role.STUDENT);

        prepareItem(OTHER_USER_ID, ItemStatus.RECEIVED);

        ItemResponse result = service.getItem(USER_ID, ITEM_ID);

        assertThat(result.status()).isEqualTo(ItemStatus.RECEIVED);
    }

    @ParameterizedTest
    @EnumSource(ItemStatus.class)
    @DisplayName("Öğrenci kendi ilanının tüm durumlarını görebilmeli")
    void shouldAllowOwnerToViewAllStatuses(ItemStatus status) {

        prepareUser(Role.STUDENT);

        prepareItem(USER_ID, status);

        ItemResponse result = service.getItem(USER_ID, ITEM_ID);

        assertThat(result.status()).isEqualTo(status);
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
    @DisplayName("Başkasının gizli ilanı görüntülenememeli")
    void shouldHideOtherUsersPrivateItems(ItemStatus status) {

        prepareUser(Role.STUDENT);

        prepareItem(OTHER_USER_ID, status);

        assertThatThrownBy(
                () -> service.getItem(USER_ID, ITEM_ID)
        )
                .isInstanceOf(ItemNotFoundException.class)
                .hasMessage("İlan bulunamadı.");
    }

    @ParameterizedTest
    @EnumSource(ItemStatus.class)
    @DisplayName("Görevli ilan durumlarını inceleyebilmeli")
    void shouldAllowStaffToViewStatuses(ItemStatus status) {

        prepareUser(Role.STAFF);

        prepareItem(OTHER_USER_ID, status);

        ItemResponse result = service.getItem(USER_ID, ITEM_ID);

        assertThat(result.status()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {"ACTIVE", "RECEIVED"}
    )
    @DisplayName("Yönetici genel ilanları görüntüleyebilmeli")
    void shouldAllowAdminToViewPublicItems(ItemStatus status) {

        prepareUser(Role.ADMIN);

        prepareItem(OTHER_USER_ID, status);

        ItemResponse result = service.getItem(USER_ID, ITEM_ID);

        assertThat(result.status()).isEqualTo(status);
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
    @DisplayName("Yöneticiye ek ilan görüntüleme yetkisi verilmemeli")
    void shouldRestrictAdminPrivateItemAccess(ItemStatus status) {

        prepareUser(Role.ADMIN);

        prepareItem(OTHER_USER_ID, status);

        assertThatThrownBy(
                () -> service.getItem(USER_ID, ITEM_ID)
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    @DisplayName("Olmayan ilan için hata dönmeli")
    void shouldRejectMissingItem() {

        prepareUser(Role.STUDENT);

        when(itemRepository.findById(ITEM_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> service.getItem(USER_ID, ITEM_ID)
        ).isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    @DisplayName("Pasif kullanıcı ilan detayı görememeli")
    void shouldRejectInactiveItemDetailAccess() {

        user.deactivate();

        prepareUser(Role.STUDENT);

        assertThatThrownBy(
                () -> service.getItem(USER_ID, ITEM_ID)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(itemRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("BR-46 İlanlar tarih ve ID azalan sıralanmalı")
    void shouldSortByCreatedAtAndIdDescending() {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        service.listItems(USER_ID, filter, 0, 20);

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(itemRepository).findAll(
                any(Specification.class),
                captor.capture()
        );

        Sort actual = captor.getValue().getSort();

        Sort expected = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        );

        assertThat(actual).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 20, 99, 100})
    @DisplayName("BR-45 Geçerli sayfa boyutları korunmalı")
    void shouldPreservePageSize(int size) {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        ItemPageResponse result = service.listItems(
                USER_ID, filter, 0, size
        );

        assertThat(result.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5, 50})
    @DisplayName("Sayfa numarası korunmalı")
    void shouldPreservePageNumber(int page) {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        ItemPageResponse result = service.listItems(
                USER_ID, filter, page, 20
        );

        assertThat(result.page()).isEqualTo(page);
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("Sayfalama bilgileri doğru aktarılmalı")
    void shouldReturnCorrectPaginationMetadata() {

        prepareUser(Role.STUDENT);

        Item item = createItem(USER_ID, ItemStatus.ACTIVE);

        when(itemRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenAnswer(invocation -> {

            Pageable pageable = invocation.getArgument(1);

            return new PageImpl<>(
                    List.of(item),
                    pageable,
                    45
            );
        });

        ItemPageResponse result = service.listItems(
                USER_ID, filter, 0, 20
        );

        assertThat(result.totalElements()).isEqualTo(45L);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isFalse();
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).id()).isEqualTo(ITEM_ID);
    }

    @Test
    @DisplayName("Yanıtın içerik listesi değiştirilememeli")
    void shouldReturnImmutableContent() {

        prepareUser(Role.STUDENT);

        prepareEmptyPage();

        ItemPageResponse result = service.listItems(
                USER_ID, filter, 0, 20
        );

        assertThatThrownBy(
                () -> result.content().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Anahtar kelime boşlukları temizlenmeli")
    void shouldTrimKeyword() {

        ItemFilterRequest request = new ItemFilterRequest(
                "   cüzdan   ",
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThat(request.keyword()).isEqualTo("cüzdan");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "\t", "\n"})
    @DisplayName("Boş anahtar kelime filtre olarak kullanılmamalı")
    void shouldNormalizeBlankKeyword(String keyword) {

        ItemFilterRequest request = new ItemFilterRequest(
                keyword,
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThat(request.keyword()).isNull();
    }

    @Test
    @DisplayName("BR-43 Eşit tarihler kabul edilmeli")
    void shouldAcceptEqualDates() {

        LocalDate date = LocalDate.of(2026, 12, 20);

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                date,
                date,
                null,
                null
        );

        assertThat(request.isDateRangeValid()).isTrue();
    }

    @Test
    @DisplayName("BR-43 Ters tarih aralığı reddedilmeli")
    void shouldRejectReversedDates() {

        LocalDate date = LocalDate.of(2026, 12, 20);

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                date,
                date.minusDays(1),
                null,
                null
        );

        assertThat(request.isDateRangeValid()).isFalse();
    }

    @Test
    @DisplayName("Normal tarih aralığı kabul edilmeli")
    void shouldAcceptValidDateRange() {

        LocalDate date = LocalDate.of(2026, 12, 20);

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                date.minusDays(10),
                date,
                null,
                null
        );

        assertThat(request.isDateRangeValid()).isTrue();
    }

    @Test
    @DisplayName("Yalnızca başlangıç tarihi kabul edilmeli")
    void shouldAcceptOnlyStartDate() {

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                LocalDate.of(2026, 12, 20),
                null,
                null,
                null
        );

        assertThat(request.isDateRangeValid()).isTrue();
    }

    @Test
    @DisplayName("Yalnızca bitiş tarihi kabul edilmeli")
    void shouldAcceptOnlyEndDate() {

        ItemFilterRequest request = new ItemFilterRequest(
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 20),
                null,
                null
        );

        assertThat(request.isDateRangeValid()).isTrue();
    }

    @Test
    @DisplayName("Boş filtre bütün alanları null döndürmeli")
    void shouldCreateEmptyFilter() {

        ItemFilterRequest request = ItemFilterRequest.empty();

        assertThat(request.keyword()).isNull();
        assertThat(request.categoryId()).isNull();
        assertThat(request.locationId()).isNull();
        assertThat(request.startDate()).isNull();
        assertThat(request.endDate()).isNull();
        assertThat(request.itemType()).isNull();
        assertThat(request.status()).isNull();
        assertThat(request.isDateRangeValid()).isTrue();
    }
}