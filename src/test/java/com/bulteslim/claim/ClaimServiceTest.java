package com.bulteslim.claim;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("Teslim talebi doğrulama ve iş kuralı birim testleri")
class ClaimServiceTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final String DESCRIPTION =
            "Cüzdan içerisinde öğrenci kimliğim bulunmaktadır.";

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

    private Claim createClaim() {

        return new Claim(
                1L,
                2L,
                DESCRIPTION
        );
    }

    private Claim createWithStatus(ClaimStatus status) {

        Claim claim = createClaim();

        switch (status) {

            case PENDING -> {
                return claim;
            }

            case APPROVED -> claim.approve(3L);

            case REJECTED -> claim.reject(3L, REASON);

            case CANCELLED -> claim.cancel();

            case COMPLETED -> {

                claim.approve(3L);

                claim.complete();
            }
        }

        return claim;
    }

    @Test
    @DisplayName("FR-46 Geçerli sahiplik açıklaması kabul edilmeli")
    void shouldAcceptValidDescription() {

        ClaimRequest request = new ClaimRequest(DESCRIPTION);

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "    ",
            "\t",
            "\n",
            "\r\n",
            "                    ",
            "\t \n \r"
    })
    @DisplayName("BR-57 Boş sahiplik açıklaması reddedilmeli")
    void shouldRejectBlankDescription(String description) {

        ClaimRequest request = new ClaimRequest(description);

        assertThat(validator.validate(request))
                .isNotEmpty();

        assertThat(validator.validate(request))
                .allMatch(
                        violation -> violation
                                .getPropertyPath()
                                .toString()
                                .equals("ownershipDescription")
                );
    }

    @ParameterizedTest
    @ValueSource(ints = {
            1, 2, 10, 18, 19, 1001, 1002, 2000
    })
    @DisplayName("BR-57 Geçersiz açıklama uzunluğu reddedilmeli")
    void shouldRejectInvalidLength(int length) {

        ClaimRequest request = new ClaimRequest(
                "a".repeat(length)
        );

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {
            20, 21, 50, 100, 250, 500, 998, 999, 1000
    })
    @DisplayName("BR-57 Geçerli açıklama uzunluğu kabul edilmeli")
    void shouldAcceptValidLength(int length) {

        ClaimRequest request = new ClaimRequest(
                "a".repeat(length)
        );

        assertThat(validator.validate(request)).isEmpty();

        assertThat(request.ownershipDescription())
                .hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            " ",
            "  ",
            "\t",
            "\n",
            "\r\n"
    })
    @DisplayName("Açıklamanın dış boşlukları temizlenmeli")
    void shouldTrimDescription(String whitespace) {

        ClaimRequest request = new ClaimRequest(
                whitespace + DESCRIPTION + whitespace
        );

        assertThat(request.ownershipDescription())
                .isEqualTo(DESCRIPTION);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Boşluklarla minimum karakter sınırı aşılamamalı")
    void shouldValidateAfterTrimming() {

        ClaimRequest request = new ClaimRequest(
                "  " + "a".repeat(19) + "  "
        );

        assertThat(request.ownershipDescription())
                .hasSize(19);

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @Test
    @DisplayName("Dış boşluklar temizlenince 1000 karakter kabul edilmeli")
    void shouldAcceptMaximumAfterTrimming() {

        ClaimRequest request = new ClaimRequest(
                "  " + "a".repeat(1000) + "  "
        );

        assertThat(validator.validate(request)).isEmpty();

        assertThat(request.ownershipDescription())
                .hasSize(1000);
    }

    @Test
    @DisplayName("NULL açıklama oluşturulurken hata oluşmamalı")
    void shouldHandleNullDescriptionSafely() {

        ClaimRequest request = new ClaimRequest(null);

        assertThat(request.ownershipDescription()).isNull();

        assertThat(validator.validate(request))
                .isNotEmpty();
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() {

        String description =
                "Öğrenci kimliğim çantanın iç gözündedir. ŞĞÜİÖÇ";

        ClaimRequest request = new ClaimRequest(description);

        assertThat(request.ownershipDescription())
                .isEqualTo(description);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Çok satırlı açıklama kabul edilmeli")
    void shouldAcceptMultilineDescription() {

        String description =
                "Cüzdanımın rengi siyahtır.\n"
                        + "İçerisinde öğrenci kartım vardır.";

        ClaimRequest request = new ClaimRequest(description);

        assertThat(validator.validate(request)).isEmpty();

        assertThat(request.ownershipDescription())
                .isEqualTo(description);
    }

    @Test
    @DisplayName("Açıklamanın iç boşlukları korunmalı")
    void shouldPreserveInternalSpaces() {

        String description =
                "Siyah   cüzdanımın içinde   kartım vardır.";

        ClaimRequest request = new ClaimRequest(description);

        assertThat(request.ownershipDescription())
                .isEqualTo(description);
    }

    @Test
    @DisplayName("Yeni talep yanıtı doğru oluşturulmalı")
    void shouldMapPendingResponse() {

        Claim claim = createClaim();

        ClaimResponse response = ClaimResponse.from(claim);

        assertThat(response.itemId()).isEqualTo(1L);
        assertThat(response.claimantId()).isEqualTo(2L);

        assertThat(response.ownershipDescription())
                .isEqualTo(DESCRIPTION);

        assertThat(response.status())
                .isEqualTo(ClaimStatus.PENDING);

        assertThat(response.reviewedBy()).isNull();
        assertThat(response.reviewedAt()).isNull();
        assertThat(response.cancelledAt()).isNull();
        assertThat(response.rejectionReason()).isNull();
        assertThat(response.version()).isZero();
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("Tüm talep durumları yanıta aktarılmalı")
    void shouldMapEveryStatus(ClaimStatus status) {

        Claim claim = createWithStatus(status);

        ClaimResponse response = ClaimResponse.from(claim);

        assertThat(response.status()).isEqualTo(status);

        assertThat(response.itemId())
                .isEqualTo(claim.getItemId());

        assertThat(response.claimantId())
                .isEqualTo(claim.getClaimantId());

        assertThat(response.reviewedAt())
                .isEqualTo(claim.getReviewedAt());

        assertThat(response.reviewedBy())
                .isEqualTo(claim.getReviewedBy());

        assertThat(response.cancelledAt())
                .isEqualTo(claim.getCancelledAt());

        assertThat(response.rejectionReason())
                .isEqualTo(claim.getRejectionReason());
    }

    @Test
    @DisplayName("FR-58 Ret gerekçesi yanıta aktarılmalı")
    void shouldMapRejectionReason() {

        Claim claim = createWithStatus(
                ClaimStatus.REJECTED
        );

        ClaimResponse response = ClaimResponse.from(claim);

        assertThat(response.rejectionReason())
                .isEqualTo(REASON);

        assertThat(response.reviewedBy()).isEqualTo(3L);

        assertThat(response.reviewedAt()).isNotNull();
    }

    @Test
    @DisplayName("İptal zamanı yanıta aktarılmalı")
    void shouldMapCancellationTime() {

        Claim claim = createWithStatus(
                ClaimStatus.CANCELLED
        );

        ClaimResponse response = ClaimResponse.from(claim);

        assertThat(response.cancelledAt()).isNotNull();

        assertThat(response.reviewedBy()).isNull();

        assertThat(response.rejectionReason()).isNull();
    }

    @Test
    @DisplayName("Sayfalama bilgileri doğru oluşturulmalı")
    void shouldMapPageResponse() {

        ClaimResponse response = ClaimResponse.from(
                createClaim()
        );

        PageImpl<ClaimResponse> page = new PageImpl<>(
                List.of(response),
                PageRequest.of(0, 20),
                45
        );

        ClaimPageResponse result =
                ClaimPageResponse.from(page);

        assertThat(result.content())
                .containsExactly(response);

        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(45L);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isFalse();
    }

    @Test
    @DisplayName("Boş sayfa doğru oluşturulmalı")
    void shouldMapEmptyPage() {

        PageImpl<ClaimResponse> page = new PageImpl<>(
                List.of(),
                PageRequest.of(0, 20),
                0
        );

        ClaimPageResponse response =
                ClaimPageResponse.from(page);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalElements()).isZero();
        assertThat(response.totalPages()).isZero();
        assertThat(response.first()).isTrue();
        assertThat(response.last()).isTrue();
    }

    @Test
    @DisplayName("Son sayfa bilgileri doğru oluşturulmalı")
    void shouldMapLastPage() {

        ClaimResponse claim = ClaimResponse.from(
                createClaim()
        );

        PageImpl<ClaimResponse> page = new PageImpl<>(
                List.of(claim),
                PageRequest.of(2, 20),
                41
        );

        ClaimPageResponse response =
                ClaimPageResponse.from(page);

        assertThat(response.page()).isEqualTo(2);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isFalse();
        assertThat(response.last()).isTrue();
    }

    @Test
    @DisplayName("Sayfa içeriği sonradan değiştirilememeli")
    void shouldProtectPageContent() {

        ClaimResponse claim = ClaimResponse.from(
                createClaim()
        );

        ClaimPageResponse response = new ClaimPageResponse(
                List.of(claim),
                0,
                20,
                1,
                1,
                true,
                true
        );

        assertThatThrownBy(
                () -> response.content().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Kaynak liste değişikliği yanıtı etkilememeli")
    void shouldDefensivelyCopyPageContent() {

        List<ClaimResponse> source = new ArrayList<>();

        source.add(ClaimResponse.from(createClaim()));

        ClaimPageResponse response = new ClaimPageResponse(
                source,
                0,
                20,
                1,
                1,
                true,
                true
        );

        source.clear();

        assertThat(response.content()).hasSize(1);
    }

    @Test
    @DisplayName("Varsayılan sayfa boyutu 20 olmalı")
    void shouldUseDefaultPageSize() {

        assertThat(ClaimService.DEFAULT_PAGE_SIZE)
                .isEqualTo(20);
    }

    @Test
    @DisplayName("Maksimum sayfa boyutu 100 olmalı")
    void shouldUseMaximumPageSize() {

        assertThat(ClaimService.MAX_PAGE_SIZE)
                .isEqualTo(100);
    }
}