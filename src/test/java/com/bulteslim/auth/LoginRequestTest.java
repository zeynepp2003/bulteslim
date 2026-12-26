package com.bulteslim.auth;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("Kullanıcı giriş bilgileri doğrulama testleri")
class LoginRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {

        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("FR-04 Geçerli giriş bilgileri kabul edilmeli")
    void shouldAcceptValidLoginRequest() {

        LoginRequest request = new LoginRequest(
                "student@example.com",
                "Test1234"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "invalid-email",
        "student@",
        "@example.com",
        "student@@example.com",
        "student name@example.com"
    })
    @DisplayName("Geçersiz e-posta adresleri reddedilmeli")
    void shouldRejectInvalidEmail(String email) {

        LoginRequest request = new LoginRequest(
                email,
                "Test1234"
        );

        assertInvalidField(request, "email");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "    ",
        "\t",
        "\n"
    })
    @DisplayName("Boş parola reddedilmeli")
    void shouldRejectBlankPassword(String password) {

        LoginRequest request = new LoginRequest(
                "student@example.com",
                password
        );

        assertInvalidField(request, "password");
    }

    @Test
    @DisplayName("E-posta küçük harfe dönüştürülmeli")
    void shouldConvertEmailToLowerCase() {

        LoginRequest request = new LoginRequest(
                "STUDENT@EXAMPLE.COM",
                "Test1234"
        );

        assertThat(request.email())
                .isEqualTo("student@example.com");
    }

    @Test
    @DisplayName("E-posta çevresindeki boşluklar temizlenmeli")
    void shouldTrimEmail() {

        LoginRequest request = new LoginRequest(
                "  student@example.com  ",
                "Test1234"
        );

        assertThat(request.email())
                .isEqualTo("student@example.com");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Parola içeriği değiştirilmemeli")
    void shouldPreservePassword() {

        LoginRequest request = new LoginRequest(
                "student@example.com",
                "  Test1234  "
        );

        assertThat(request.password())
                .isEqualTo("  Test1234  ");
    }

    @Test
    @DisplayName("Parolanın büyük küçük harf yapısı korunmalı")
    void shouldPreservePasswordCase() {

        LoginRequest request = new LoginRequest(
                "student@example.com",
                "TeStPaRoLa123"
        );

        assertThat(request.password())
                .isEqualTo("TeStPaRoLa123");
    }

    @ParameterizedTest
    @ValueSource(ints = {149, 150})
    @DisplayName("Geçerli e-posta uzunlukları kabul edilmeli")
    void shouldAcceptValidEmailLength(int length) {

        String email = "a".repeat(60)
                + "@"
                + "b".repeat(50)
                + "."
                + "c".repeat(length - 116)
                + ".com";

        LoginRequest request = new LoginRequest(
                email,
                "Test1234"
        );

        assertThat(request.email()).hasSize(length);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("150 karakterden uzun e-posta reddedilmeli")
    void shouldRejectEmailLongerThan150Characters() {

        String email = "a".repeat(60)
                + "@"
                + "b".repeat(50)
                + "."
                + "c".repeat(35)
                + ".com";

        LoginRequest request = new LoginRequest(
                email,
                "Test1234"
        );

        assertThat(email).hasSize(151);

        assertInvalidField(request, "email");
    }

    @Test
    @DisplayName("NFR-75 Parola toString içerisinde görünmemeli")
    void shouldNotExposePasswordInToString() {

        LoginRequest request = new LoginRequest(
                "student@example.com",
                "Test1234"
        );

        assertThat(request.toString())
                .doesNotContain("Test1234");
    }

    @Test
    @DisplayName("İki alan da boş olduğunda doğrulama başarısız olmalı")
    void shouldRejectEmptyLoginRequest() {

        LoginRequest request = new LoginRequest(null, null);

        assertInvalidField(request, "email");
        assertInvalidField(request, "password");
    }

    private void assertInvalidField(
            LoginRequest request,
            String fieldName
    ) {

        assertThat(validator.validate(request))
                .extracting(
                        violation -> violation.getPropertyPath().toString()
                )
                .contains(fieldName);
    }
}