package com.bulteslim.delivery;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("FR-65 ve FR-66 Teslim alma birim testleri")
class ItemReceiptTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    @BeforeAll
    static void initializeValidator() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {

        factory.close();
    }

    private Item createItem(ItemType type) {

        return new Item(
                "Siyah cüzdan",
                "Kütüphane girişinde siyah cüzdan.",
                type,
                1L,
                2L,
                3L,
                LocalDate.of(2026, 1, 1)
        );
    }

    @Test
    @DisplayName("BR-51 Bulunan eşya RECEIVED durumuna geçmeli")
    void shouldReceiveFoundItem() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("BR-49 Kayıp eşya teslim alınamamalı")
    void shouldRejectLostItem() {

        Item item = createItem(ItemType.LOST);

        assertThatThrownBy(item::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("BR-52 Aynı eşya ikinci kez teslim alınamamalı")
    void shouldRejectRepeatedReceipt() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        assertThatThrownBy(item::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Kaldırılmış eşya teslim alınamamalı")
    void shouldRejectRemovedItem() {

        Item item = createItem(ItemType.FOUND);

        item.removeByOwner();

        assertThatThrownBy(item::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Kapatılmış ilan teslim alınamamalı")
    void shouldRejectClosedItem() {

        Item item = createItem(ItemType.LOST);

        item.close();

        assertThatThrownBy(item::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.CLOSED);
    }

    @Test
    @DisplayName("Teslim alma ilan bilgilerini korumalı")
    void shouldPreserveItemInformation() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        assertThat(item.getTitle())
                .isEqualTo("Siyah cüzdan");

        assertThat(item.getDescription())
                .isEqualTo("Kütüphane girişinde siyah cüzdan.");

        assertThat(item.getItemType())
                .isEqualTo(ItemType.FOUND);

        assertThat(item.getOwnerId()).isEqualTo(3L);

        assertThat(item.getCategoryId()).isEqualTo(1L);

        assertThat(item.getLocationId()).isEqualTo(2L);

        assertThat(item.getEventDate())
                .isEqualTo(LocalDate.of(2026, 1, 1));
    }

    @Test
    @DisplayName("Teslim alma kaldırma bilgisi oluşturmamalı")
    void shouldNotSetRemovalFields() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        assertThat(item.getRemovedAt()).isNull();

        assertThat(item.getRemovedBy()).isNull();

        assertThat(item.getRemovalReason()).isNull();
    }

    @Test
    @DisplayName("Teslim alınan ilan öğrenci tarafından kaldırılamamalı")
    void shouldPreventOwnerRemovalAfterReceipt() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        assertThatThrownBy(item::removeByOwner)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Görevli teslim alınmış ilanı gerekçeyle kaldırabilmeli")
    void shouldAllowStaffRemovalAfterReceipt() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.removeByStaff(
                10L,
                "İlan içeriği kurallara uygun değildir."
        );

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(item.getRemovedBy()).isEqualTo(10L);
    }

    @Test
    @DisplayName("FR-66 Teslim alma nesnesi doğru oluşturulmalı")
    void shouldCreateReceipt() {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                "Eşya dolaba yerleştirildi."
        );

        assertThat(receipt.getItemId()).isEqualTo(1L);

        assertThat(receipt.getReceivedBy()).isEqualTo(2L);

        assertThat(receipt.getNotes())
                .isEqualTo("Eşya dolaba yerleştirildi.");
    }

    @Test
    @DisplayName("Otomatik alanlar kayıt öncesinde boş olmalı")
    void shouldLeaveGeneratedFieldsEmpty() {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                null
        );

        assertThat(receipt.getId()).isNull();

        assertThat(receipt.getCreatedAt()).isNull();

        assertThat(receipt.getReceivedAt()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "\t",
        "\n",
        "\r\n"
    })
    @DisplayName("Boş teslim alma notu null olarak saklanmalı")
    void shouldNormalizeEmptyReceiptNotes(String notes) {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                notes
        );

        assertThat(receipt.getNotes()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "\t",
        "\n",
        "\r\n"
    })
    @DisplayName("İsteğe bağlı not alanı boş bırakılabilmeli")
    void shouldAllowEmptyRequestNotes(String notes) {

        ItemReceiptRequest request =
                new ItemReceiptRequest(notes);

        assertThat(request.notes()).isNull();

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("Entity not alanındaki kenar boşlukları temizlenmeli")
    void shouldTrimReceiptNotes() {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                "  Eşya teslim alındı.  "
        );

        assertThat(receipt.getNotes())
                .isEqualTo("Eşya teslim alındı.");
    }

    @Test
    @DisplayName("DTO not alanındaki kenar boşlukları temizlenmeli")
    void shouldTrimRequestNotes() {

        ItemReceiptRequest request =
                new ItemReceiptRequest(
                        "  Eşya teslim alındı.  "
                );

        assertThat(request.notes())
                .isEqualTo("Eşya teslim alındı.");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 250, 499, 500})
    @DisplayName("Geçerli not uzunlukları kabul edilmeli")
    void shouldAcceptValidNoteLengths(int length) {

        ItemReceiptRequest request =
                new ItemReceiptRequest(
                        "A".repeat(length)
                );

        assertThat(validator.validate(request))
                .isEmpty();

        assertThat(request.notes()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("500 karakteri aşan notlar reddedilmeli")
    void shouldRejectOversizedNotes(int length) {

        ItemReceiptRequest request =
                new ItemReceiptRequest(
                        "A".repeat(length)
                );

        assertThat(validator.validate(request))
                .hasSize(1);
    }

    @Test
    @DisplayName("Not uzunluğu boşluk temizliğinden sonra kontrol edilmeli")
    void shouldValidateAfterTrimming() {

        ItemReceiptRequest request =
                new ItemReceiptRequest(
                        "  " + "A".repeat(500) + "  "
                );

        assertThat(request.notes()).hasSize(500);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() {

        String notes = "Çanta üçüncü dolaba yerleştirildi.";

        ItemReceiptRequest request =
                new ItemReceiptRequest(notes);

        assertThat(request.notes()).isEqualTo(notes);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("Teslim alma yanıtı doğru dönüştürülmeli")
    void shouldCreateResponse() {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                "Eşya teslim alındı."
        );

        ItemReceiptResponse response =
                ItemReceiptResponse.from(
                        receipt,
                        ItemStatus.RECEIVED
                );

        assertThat(response.itemId()).isEqualTo(1L);

        assertThat(response.receivedBy()).isEqualTo(2L);

        assertThat(response.notes())
                .isEqualTo("Eşya teslim alındı.");

        assertThat(response.status())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Yanıt isteğe bağlı not alanını desteklemeli")
    void shouldSupportNullResponseNotes() {

        ItemReceipt receipt = new ItemReceipt(
                1L,
                2L,
                null
        );

        ItemReceiptResponse response =
                ItemReceiptResponse.from(
                        receipt,
                        ItemStatus.RECEIVED
                );

        assertThat(response.notes()).isNull();
    }
}