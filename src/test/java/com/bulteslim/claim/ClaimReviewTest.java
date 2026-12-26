package com.bulteslim.claim;

import java.time.LocalDate;
import java.time.ZoneId;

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

@DisplayName("Teslim talebi değerlendirme birim testleri")
class ClaimReviewTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final String REASON =
            "Sahiplik bilgileri yeterli bulunmamıştır.";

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
                "Kütüphanede bulunan siyah cüzdan.",
                type,
                1L,
                2L,
                3L,
                LocalDate.now(
                        ZoneId.of("Europe/Istanbul")
                )
        );
    }

    @Test
    @DisplayName("FR-57 Geçerli ret gerekçesi kabul edilmeli")
    void shouldAcceptValidReason() {

        RejectClaimRequest request =
                new RejectClaimRequest(REASON);

        assertThat(validator.validate(request))
                .isEmpty();

        assertThat(request.reason())
                .isEqualTo(REASON);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "    ",
            "\t",
            "\n",
            "\r\n",
            "          ",
            "                    ",
            "\t \n \r"
    })
    @DisplayName("BR-70 Boş ret gerekçesi reddedilmeli")
    void shouldRejectBlankReason(String reason) {

        RejectClaimRequest request =
                new RejectClaimRequest(reason);

        assertThat(validator.validate(request))
                .isNotEmpty();

        assertThat(validator.validate(request))
                .allMatch(
                        violation -> violation
                                .getPropertyPath()
                                .toString()
                                .equals("reason")
                );
    }

    @ParameterizedTest
    @ValueSource(ints = {
            1, 2, 5, 8, 9, 501, 502, 1000
    })
    @DisplayName("Geçersiz ret gerekçesi uzunlukları reddedilmeli")
    void shouldRejectInvalidReasonLength(int length) {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        "a".repeat(length)
                );

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {
            10, 11, 20, 50, 100, 250, 498, 499, 500
    })
    @DisplayName("Geçerli ret gerekçesi uzunlukları kabul edilmeli")
    void shouldAcceptValidReasonLength(int length) {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        "a".repeat(length)
                );

        assertThat(validator.validate(request))
                .isEmpty();

        assertThat(request.reason()).hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            " ",
            "  ",
            "\t",
            "\n",
            "\r\n"
    })
    @DisplayName("Ret gerekçesinin dış boşlukları temizlenmeli")
    void shouldTrimReason(String whitespace) {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        whitespace + REASON + whitespace
                );

        assertThat(request.reason())
                .isEqualTo(REASON);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("Boşluklarla minimum sınır aşılamamalı")
    void shouldValidateAfterTrimming() {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        "  " + "a".repeat(9) + "  "
                );

        assertThat(request.reason()).hasSize(9);

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @Test
    @DisplayName("Temizlenmiş 500 karakter kabul edilmeli")
    void shouldAcceptMaximumAfterTrimming() {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        "  " + "a".repeat(500) + "  "
                );

        assertThat(request.reason()).hasSize(500);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("NULL ret gerekçesi güvenli işlenmeli")
    void shouldHandleNullReason() {

        RejectClaimRequest request =
                new RejectClaimRequest(null);

        assertThat(request.reason()).isNull();

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() {

        String reason =
                "Öğrencinin açıklaması eksik görülmüştür. ŞĞÜİÖÇ";

        RejectClaimRequest request =
                new RejectClaimRequest(reason);

        assertThat(request.reason()).isEqualTo(reason);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Çok satırlı ret gerekçesi desteklenmeli")
    void shouldAcceptMultilineReason() {

        String reason =
                "Sahiplik bilgileri eksiktir.\n"
                        + "Ek açıklama gerekmektedir.";

        RejectClaimRequest request =
                new RejectClaimRequest(reason);

        assertThat(request.reason()).isEqualTo(reason);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("İç boşluklar korunmalı")
    void shouldPreserveInternalSpaces() {

        String reason =
                "Sahiplik   açıklaması   yetersizdir.";

        RejectClaimRequest request =
                new RejectClaimRequest(reason);

        assertThat(request.reason()).isEqualTo(reason);
    }

    @Test
    @DisplayName("BR-68 Teslim alınmış eşya rezerve edilebilmeli")
    void shouldReserveReceivedItem() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.reserve();

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("Aktif bulunan eşya rezerve edilememeli")
    void shouldRejectActiveFoundItem() {

        Item item = createItem(ItemType.FOUND);

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("Kayıp eşya rezerve edilememeli")
    void shouldRejectLostItem() {

        Item item = createItem(ItemType.LOST);

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);
    }

    @Test
    @DisplayName("Kapalı kayıp eşya rezerve edilememeli")
    void shouldRejectClosedLostItem() {

        Item item = createItem(ItemType.LOST);

        item.close();

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.CLOSED);
    }

    @Test
    @DisplayName("Kaldırılmış eşya rezerve edilememeli")
    void shouldRejectRemovedItem() {

        Item item = createItem(ItemType.FOUND);

        item.removeByOwner();

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Görevlinin kaldırdığı eşya rezerve edilememeli")
    void shouldRejectStaffRemovedItem() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.removeByStaff(5L, REASON);

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.REMOVED);
    }

    @Test
    @DisplayName("Tekrar rezervasyon engellenmeli")
    void shouldPreventRepeatedReservation() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.reserve();

        assertThatThrownBy(item::reserve)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("Rezervasyon ilan bilgilerini değiştirmemeli")
    void shouldPreserveItemInformation() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.reserve();

        assertThat(item.getTitle())
                .isEqualTo("Siyah cüzdan");

        assertThat(item.getOwnerId()).isEqualTo(3L);

        assertThat(item.getCategoryId()).isEqualTo(1L);

        assertThat(item.getLocationId()).isEqualTo(2L);

        assertThat(item.getItemType())
                .isEqualTo(ItemType.FOUND);
    }

    @Test
    @DisplayName("Rezerve edilmiş eşya yeniden teslim alınamamalı")
    void shouldRejectReceiptAfterReservation() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.reserve();

        assertThatThrownBy(item::receive)
                .isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("Rezerve edilmiş eşya görevli tarafından kaldırılamamalı")
    void shouldRejectRemovalAfterReservation() {

        Item item = createItem(ItemType.FOUND);

        item.receive();

        item.reserve();

        assertThatThrownBy(
                () -> item.removeByStaff(5L, REASON)
        ).isInstanceOf(InvalidItemStateException.class);

        assertThat(item.getStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("BR-67 Otomatik ret gerekçesi dokümana uygun olmalı")
    void shouldUseCorrectAutomaticReason() {

        assertThat(
                ClaimReviewService.OTHER_CLAIM_APPROVED_REASON
        ).isEqualTo(
                "İlgili eşya için başka bir teslim talebi onaylanmıştır."
        );
    }

    @Test
    @DisplayName("İlan kaldırma ret gerekçesi geçerli olmalı")
    void shouldUseValidRemovalReason() {

        RejectClaimRequest request =
                new RejectClaimRequest(
                        ClaimReviewService.ITEM_REMOVED_REASON
                );

        assertThat(validator.validate(request)).isEmpty();
    }
}