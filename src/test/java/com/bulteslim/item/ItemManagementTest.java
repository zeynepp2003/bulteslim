package com.bulteslim.item;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import com.bulteslim.exception.InvalidItemStateException;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("İlan yönetimi ve doğrulama birim testleri")
class ItemManagementTest {

    private static final Long OWNER_ID = 1L;

    private static final Long STAFF_ID = 2L;

    private static final String TITLE = "Siyah cüzdan";

    private static final String DESCRIPTION =
            "Kütüphane girişinde kaybettim.";

    private static final String REASON =
            "İlan içeriği kullanım kurallarına uygun değildir.";

    private static final LocalDate DATE =
            LocalDate.of(2026, 12, 20);

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    private Item lost;

    private Item found;

    @BeforeAll
    static void initializeValidator() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {

        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {

        lost = createItem(ItemType.LOST);

        found = createItem(ItemType.FOUND);
    }

    private Item createItem(ItemType type) {

        return new Item(
                TITLE,
                DESCRIPTION,
                type,
                1L,
                1L,
                OWNER_ID,
                DATE
        );
    }

    private void setStatus(Item item, ItemStatus status) {

        ReflectionTestUtils.setField(
                item,
                "status",
                status
        );
    }

    private void updateItem(Item item) {

        item.update(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                2L,
                3L,
                DATE.minusDays(1)
        );
    }

    private UpdateItemRequest createRequest(
            String title,
            String description
    ) {

        return new UpdateItemRequest(
                title,
                description,
                1L,
                1L,
                DATE
        );
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-28 Aktif ilan güncellenebilmeli")
    void shouldUpdateActiveItem(ItemType type) {

        Item item = createItem(type);

        updateItem(item);

        assertThat(item.getTitle()).isEqualTo("Kırmızı çanta");

        assertThat(item.getDescription())
                .isEqualTo("Yemekhane girişinde kayboldu.");

        assertThat(item.getCategoryId()).isEqualTo(2L);

        assertThat(item.getLocationId()).isEqualTo(3L);

        assertThat(item.getEventDate())
                .isEqualTo(DATE.minusDays(1));
    }

    @Test
    @DisplayName("Güncellemede başlık boşlukları temizlenmeli")
    void shouldTrimUpdatedTitle() {

        lost.update(
                "   Kırmızı çanta   ",
                DESCRIPTION,
                1L,
                1L,
                DATE
        );

        assertThat(lost.getTitle()).isEqualTo("Kırmızı çanta");
    }

    @Test
    @DisplayName("Güncellemede açıklama boşlukları temizlenmeli")
    void shouldTrimUpdatedDescription() {

        lost.update(
                TITLE,
                "   Yeni açıklama bilgisi   ",
                1L,
                1L,
                DATE
        );

        assertThat(lost.getDescription())
                .isEqualTo("Yeni açıklama bilgisi");
    }

    @Test
    @DisplayName("BR-36 İlan sahibi değişmemeli")
    void shouldPreserveOwnerAfterUpdate() {

        updateItem(lost);

        assertThat(lost.getOwnerId()).isEqualTo(OWNER_ID);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("BR-36 İlan türü değişmemeli")
    void shouldPreserveItemTypeAfterUpdate(ItemType type) {

        Item item = createItem(type);

        updateItem(item);

        assertThat(item.getItemType()).isEqualTo(type);
    }

    @Test
    @DisplayName("BR-36 İlan durumu değişmemeli")
    void shouldPreserveStatusAfterUpdate() {

        updateItem(lost);

        assertThat(lost.getStatus()).isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("BR-36 İlan numarası değişmemeli")
    void shouldPreserveItemNumberAfterUpdate() {

        ReflectionTestUtils.setField(
                lost,
                "itemNumber",
                "BT-2026-000001"
        );

        updateItem(lost);

        assertThat(lost.getItemNumber())
                .isEqualTo("BT-2026-000001");
    }

    @Test
    @DisplayName("BR-36 Oluşturulma zamanı değişmemeli")
    void shouldPreserveCreationTimeAfterUpdate() {

        Instant createdAt = Instant.parse(
                "2026-12-20T10:00:00Z"
        );

        ReflectionTestUtils.setField(
                lost,
                "createdAt",
                createdAt
        );

        updateItem(lost);

        assertThat(lost.getCreatedAt()).isEqualTo(createdAt);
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
    void shouldRejectInvalidUpdateStatus(ItemStatus status) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        setStatus(item, status);

        assertThatThrownBy(() -> updateItem(item))
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getTitle()).isEqualTo(TITLE);

        assertThat(item.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-29 İlan sahibi aktif ilanı kaldırabilmeli")
    void shouldRemoveActiveItemByOwner(ItemType type) {

        Item item = createItem(type);

        item.removeByOwner();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(item.getRemovedBy()).isEqualTo(OWNER_ID);

        assertThat(item.getRemovedAt()).isNotNull();

        assertThat(item.getRemovalReason()).isNull();
    }

    @Test
    @DisplayName("BR-41 Mantıksal silmede ilan bilgileri korunmalı")
    void shouldPreserveItemInformationAfterRemoval() {

        lost.removeByOwner();

        assertThat(lost.getTitle()).isEqualTo(TITLE);

        assertThat(lost.getDescription()).isEqualTo(DESCRIPTION);

        assertThat(lost.getOwnerId()).isEqualTo(OWNER_ID);

        assertThat(lost.getEventDate()).isEqualTo(DATE);

        assertThat(lost.getItemType()).isEqualTo(ItemType.LOST);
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
    @DisplayName("BR-37 Aktif olmayan ilan sahibi tarafından kaldırılamamalı")
    void shouldRejectOwnerRemovalForInvalidStatus(
            ItemStatus status
    ) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        setStatus(item, status);

        assertThatThrownBy(item::removeByOwner)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus()).isEqualTo(status);
    }

    @Test
    @DisplayName("İlan ikinci kez kaldırılamamalı")
    void shouldRejectRepeatedOwnerRemoval() {

        lost.removeByOwner();

        Instant removedAt = lost.getRemovedAt();

        assertThatThrownBy(lost::removeByOwner)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(lost.getRemovedAt()).isEqualTo(removedAt);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-31 Görevli aktif ilanları kaldırabilmeli")
    void shouldAllowStaffToRemoveActiveItems(ItemType type) {

        Item item = createItem(type);

        item.removeByStaff(STAFF_ID, REASON);

        assertThat(item.getStatus()).isEqualTo(ItemStatus.REMOVED);

        assertThat(item.getRemovedBy()).isEqualTo(STAFF_ID);

        assertThat(item.getRemovalReason()).isEqualTo(REASON);

        assertThat(item.getRemovedAt()).isNotNull();
    }

    @Test
    @DisplayName("BR-38 Görevli teslim alınmış ilanı kaldırabilmeli")
    void shouldAllowStaffToRemoveReceivedItem() {

        setStatus(found, ItemStatus.RECEIVED);

        found.removeByStaff(STAFF_ID, REASON);

        assertThat(found.getStatus()).isEqualTo(ItemStatus.REMOVED);

        assertThat(found.getRemovedBy()).isEqualTo(STAFF_ID);

        assertThat(found.getRemovalReason()).isEqualTo(REASON);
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
    void shouldRejectInvalidStaffRemoval(ItemStatus status) {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        setStatus(item, status);

        assertThatThrownBy(
                () -> item.removeByStaff(STAFF_ID, REASON)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz görevli kimliği reddedilmeli")
    void shouldRejectInvalidStaffId(Long staffId) {

        assertThatThrownBy(
                () -> lost.removeByStaff(staffId, REASON)
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(lost.getStatus()).isEqualTo(ItemStatus.ACTIVE);

        assertThat(lost.getRemovedAt()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("BR-39 Boş kaldırma gerekçesi reddedilmeli")
    void shouldRejectBlankRemovalReason(String reason) {

        assertThatThrownBy(
                () -> found.removeByStaff(STAFF_ID, reason)
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(found.getStatus()).isEqualTo(ItemStatus.ACTIVE);

        assertThat(found.getRemovedBy()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 9, 501, 1000})
    @DisplayName("BR-39 Geçersiz gerekçe uzunluğu reddedilmeli")
    void shouldRejectInvalidReasonLength(int length) {

        String reason = "a".repeat(length);

        assertThatThrownBy(
                () -> found.removeByStaff(STAFF_ID, reason)
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(found.getStatus()).isEqualTo(ItemStatus.ACTIVE);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 499, 500})
    @DisplayName("BR-39 Geçerli gerekçe sınırları kabul edilmeli")
    void shouldAcceptValidReasonLength(int length) {

        String reason = "a".repeat(length);

        found.removeByStaff(STAFF_ID, reason);

        assertThat(found.getRemovalReason()).hasSize(length);

        assertThat(found.getStatus()).isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Gerekçe çevresindeki boşluklar temizlenmeli")
    void shouldTrimRemovalReason() {

        found.removeByStaff(
                STAFF_ID,
                "   " + REASON + "   "
        );

        assertThat(found.getRemovalReason()).isEqualTo(REASON);
    }

    @Test
    @DisplayName("Boşluklarla gerekçe sınırı aşılamamalı")
    void shouldRejectPaddedShortReason() {

        assertThatThrownBy(
                () -> found.removeByStaff(
                        STAFF_ID,
                        "       kısa       "
                )
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("FR-35 Aktif kayıp ilan kapatılabilmeli")
    void shouldCloseLostItem() {

        lost.close();

        assertThat(lost.getStatus()).isEqualTo(ItemStatus.CLOSED);

        assertThat(lost.getRemovedBy()).isNull();

        assertThat(lost.getRemovedAt()).isNull();

        assertThat(lost.getRemovalReason()).isNull();
    }

    @Test
    @DisplayName("BR-40 Bulunan ilan kapatılamamalı")
    void shouldRejectClosingFoundItem() {

        assertThatThrownBy(found::close)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(found.getStatus()).isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("Kapatılmış ilan tekrar kapatılamamalı")
    void shouldRejectClosingAlreadyClosedItem() {

        lost.close();

        assertThatThrownBy(lost::close)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(lost.getStatus()).isEqualTo(ItemStatus.CLOSED);
    }

    @Test
    @DisplayName("Kaldırılmış ilan kapatılamamalı")
    void shouldRejectClosingRemovedItem() {

        lost.removeByOwner();

        assertThatThrownBy(lost::close)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(lost.getStatus()).isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Kapatılan ilan güncellenememeli")
    void shouldRejectUpdatingClosedItem() {

        lost.close();

        assertThatThrownBy(() -> updateItem(lost))
                .isInstanceOf(InvalidItemStateException.class);
    }

    @Test
    @DisplayName("Kaldırılan ilan güncellenememeli")
    void shouldRejectUpdatingRemovedItem() {

        lost.removeByOwner();

        assertThatThrownBy(() -> updateItem(lost))
                .isInstanceOf(InvalidItemStateException.class);
    }

    @Test
    @DisplayName("Geçerli güncelleme isteği kabul edilmeli")
    void shouldAcceptValidUpdateRequest() {

        UpdateItemRequest request = createRequest(
                TITLE,
                DESCRIPTION
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("Güncelleme başlığı zorunlu olmalı")
    void shouldRejectBlankUpdateTitle(String title) {

        UpdateItemRequest request = createRequest(
                title,
                DESCRIPTION
        );

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("title")
                );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("Güncelleme açıklaması zorunlu olmalı")
    void shouldRejectBlankUpdateDescription(String description) {

        UpdateItemRequest request = createRequest(
                TITLE,
                description
        );

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("description")
                );
    }

    @ParameterizedTest
    @CsvSource({
            "4, false",
            "5, true",
            "6, true",
            "99, true",
            "100, true",
            "101, false"
    })
    @DisplayName("Başlık sınır değer analizi")
    void shouldValidateTitleBoundaries(
            int length,
            boolean expectedValid
    ) {

        UpdateItemRequest request = createRequest(
                "a".repeat(length),
                DESCRIPTION
        );

        assertThat(validator.validate(request).isEmpty())
                .isEqualTo(expectedValid);
    }

    @ParameterizedTest
    @CsvSource({
            "9, false",
            "10, true",
            "11, true",
            "999, true",
            "1000, true",
            "1001, false"
    })
    @DisplayName("Açıklama sınır değer analizi")
    void shouldValidateDescriptionBoundaries(
            int length,
            boolean expectedValid
    ) {

        UpdateItemRequest request = createRequest(
                TITLE,
                "a".repeat(length)
        );

        assertThat(validator.validate(request).isEmpty())
                .isEqualTo(expectedValid);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz kategori kimliği reddedilmeli")
    void shouldRejectInvalidCategoryId(Long categoryId) {

        UpdateItemRequest request = new UpdateItemRequest(
                TITLE,
                DESCRIPTION,
                categoryId,
                1L,
                DATE
        );

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("categoryId")
                );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz konum kimliği reddedilmeli")
    void shouldRejectInvalidLocationId(Long locationId) {

        UpdateItemRequest request = new UpdateItemRequest(
                TITLE,
                DESCRIPTION,
                1L,
                locationId,
                DATE
        );

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("locationId")
                );
    }

    @Test
    @DisplayName("Olay tarihi zorunlu olmalı")
    void shouldRejectMissingEventDate() {

        UpdateItemRequest request = new UpdateItemRequest(
                TITLE,
                DESCRIPTION,
                1L,
                1L,
                null
        );

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("eventDate")
                );
    }

    @Test
    @DisplayName("DTO başlık ve açıklama boşluklarını temizlemeli")
    void shouldNormalizeUpdateRequest() {

        UpdateItemRequest request = createRequest(
                "   " + TITLE + "   ",
                "   " + DESCRIPTION + "   "
        );

        assertThat(request.title()).isEqualTo(TITLE);

        assertThat(request.description()).isEqualTo(DESCRIPTION);
    }

    @Test
    @DisplayName("Boşluk temizlendikten sonra başlık doğrulanmalı")
    void shouldValidateTrimmedTitle() {

        UpdateItemRequest request = createRequest(
                "    abc    ",
                DESCRIPTION
        );

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("Kaldırma DTO gerekçesi zorunlu olmalı")
    void shouldRejectBlankReasonRequest(String reason) {

        RemoveItemRequest request = new RemoveItemRequest(reason);

        assertThat(validator.validate(request))
                .anyMatch(error ->
                        error.getPropertyPath()
                                .toString()
                                .equals("reason")
                );
    }

    @ParameterizedTest
    @CsvSource({
            "9, false",
            "10, true",
            "11, true",
            "499, true",
            "500, true",
            "501, false"
    })
    @DisplayName("Kaldırma gerekçesi sınır değer analizi")
    void shouldValidateRemovalReasonBoundaries(
            int length,
            boolean expectedValid
    ) {

        RemoveItemRequest request = new RemoveItemRequest(
                "a".repeat(length)
        );

        assertThat(validator.validate(request).isEmpty())
                .isEqualTo(expectedValid);
    }

    @Test
    @DisplayName("Kaldırma DTO boşlukları temizlemeli")
    void shouldNormalizeRemovalRequest() {

        RemoveItemRequest request = new RemoveItemRequest(
                "   " + REASON + "   "
        );

        assertThat(request.reason()).isEqualTo(REASON);

        assertThat(validator.validate(request)).isEmpty();
    }
}