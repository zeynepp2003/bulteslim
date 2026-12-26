package com.bulteslim.user;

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

@DisplayName("Kullanıcı istek doğrulama birim testleri")
class UserRequestValidationTest {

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
    @DisplayName("Geçerli profil bilgileri kabul edilmeli")
    void shouldAcceptValidProfile() {

        UpdateProfileRequest request =
                new UpdateProfileRequest("Ayşe", "Yılmaz");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Ad ve soyad dış boşlukları temizlenmeli")
    void shouldTrimProfileFields() {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "  Zeynep  ",
                        "  Kaya  "
                );

        assertThat(request.firstName()).isEqualTo("Zeynep");
        assertThat(request.lastName()).isEqualTo("Kaya");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "A", " A ", "\t"})
    @DisplayName("Geçersiz ad değerleri reddedilmeli")
    void shouldRejectInvalidFirstName(String firstName) {

        UpdateProfileRequest request =
                new UpdateProfileRequest(firstName, "Yılmaz");

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("firstName");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "A", " A ", "\t"})
    @DisplayName("Geçersiz soyad değerleri reddedilmeli")
    void shouldRejectInvalidLastName(String lastName) {

        UpdateProfileRequest request =
                new UpdateProfileRequest("Ayşe", lastName);

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("lastName");
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 49, 50})
    @DisplayName("Geçerli ad ve soyad uzunlukları kabul edilmeli")
    void shouldAcceptValidNameLengths(int length) {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "A".repeat(length),
                        "B".repeat(length)
                );

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {51, 100, 255})
    @DisplayName("Uzun ad ve soyad değerleri reddedilmeli")
    void shouldRejectOversizedNames(int length) {

        UpdateProfileRequest request =
                new UpdateProfileRequest(
                        "A".repeat(length),
                        "B".repeat(length)
                );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("firstName", "lastName");
    }

    @Test
    @DisplayName("Türkçe karakterler kabul edilmeli")
    void shouldAcceptTurkishCharacters() {

        UpdateProfileRequest request =
                new UpdateProfileRequest("Çağrı", "Öztürk");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Geçerli parola değiştirme isteği kabul edilmeli")
    void shouldAcceptValidPasswordChange() {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        "NewPassword123"
                );

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("Boş mevcut parola reddedilmeli")
    void shouldRejectBlankCurrentPassword(String password) {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        password,
                        "NewPassword123"
                );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("currentPassword");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    @DisplayName("Boş yeni parola reddedilmeli")
    void shouldRejectBlankNewPassword(String password) {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("newPassword");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Ab12345",
            "abcdefgh",
            "ABCDEFGH",
            "12345678",
            "abcdef12",
            "ABCDEF12",
            "Abcdefgh"
    })
    @DisplayName("Zayıf yeni parolalar reddedilmeli")
    void shouldRejectWeakPasswords(String password) {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("newPasswordValid");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Abcdef12",
            "NewPassword123",
            "SecurePass2026",
            "Şifre1234"
    })
    @DisplayName("Güçlü yeni parolalar kabul edilmeli")
    void shouldAcceptStrongPasswords(String password) {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("Eski ve yeni parola aynı olmamalı")
    void shouldRejectSamePassword() {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        "Test1234"
                );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains("passwordDifferent");
    }

    @Test
    @DisplayName("72 bayt uzunluğundaki parola kabul edilmeli")
    void shouldAccept72BytePassword() {

        String password = "Aa1" + "b".repeat(69);

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("73 bayt uzunluğundaki parola reddedilmeli")
    void shouldReject73BytePassword() {

        String password = "Aa1" + "b".repeat(70);

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    @DisplayName("UTF-8 bayt sınırını aşan parola reddedilmeli")
    void shouldRejectOversizedUnicodePassword() {

        String password = "Aa1" + "ş".repeat(35);

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        password
                );

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    @DisplayName("Parolalar metin çıktısında görünmemeli")
    void shouldHidePasswordsInToString() {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "Test1234",
                        "NewPassword123"
                );

        assertThat(request.toString())
                .doesNotContain("Test1234")
                .doesNotContain("NewPassword123");
    }
}