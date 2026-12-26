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

@DisplayName("Kullanıcı kayıt bilgileri doğrulama testleri")
class RegisterRequestTest {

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
    void shouldAcceptValidRequest() {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "A", " A "})
    void shouldRejectInvalidFirstName(String firstName) {

        RegisterRequest request = new RegisterRequest(
                firstName,
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );

        assertInvalidField(request, "firstName");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "A", " A "})
    void shouldRejectInvalidLastName(String lastName) {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                lastName,
                "student@example.com",
                "Test1234"
        );

        assertInvalidField(request, "lastName");
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 49, 50})
    void shouldAcceptValidNameLengths(int length) {

        RegisterRequest request = new RegisterRequest(
                "A".repeat(length),
                "B".repeat(length),
                "student@example.com",
                "Test1234"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectFirstNameLongerThanFiftyCharacters() {

        RegisterRequest request = new RegisterRequest(
                "A".repeat(51),
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );

        assertInvalidField(request, "firstName");
    }

    @Test
    void shouldRejectLastNameLongerThanFiftyCharacters() {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "B".repeat(51),
                "student@example.com",
                "Test1234"
        );

        assertInvalidField(request, "lastName");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "gecersiz",
        "@example.com",
        "student@",
        "student@@example.com",
        "student name@example.com"
    })
    void shouldRejectInvalidEmail(String email) {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                email,
                "Test1234"
        );

        assertInvalidField(request, "email");
    }

    @Test
    void shouldNormalizeEmail() {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "  STUDENT@EXAMPLE.COM  ",
                "Test1234"
        );

        assertThat(request.email())
                .isEqualTo("student@example.com");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldTrimNames() {

        RegisterRequest request = new RegisterRequest(
                "  Ayşe  ",
                "  Yılmaz  ",
                "student@example.com",
                "Test1234"
        );

        assertThat(request.firstName()).isEqualTo("Ayşe");
        assertThat(request.lastName()).isEqualTo("Yılmaz");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "    "})
    void shouldRejectBlankPassword(String password) {

        RegisterRequest request = createRequest(password);

        assertInvalidField(request, "password");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Test123",
        "test1234",
        "TEST1234",
        "TestTest",
        "12345678",
        "abcdefgh",
        "ABCDEFGH"
    })
    void shouldRejectWeakPassword(String password) {

        RegisterRequest request = createRequest(password);

        assertInvalidField(request, "passwordValid");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Test1234",
        "Güvenli123",
        "BulTeslim2026",
        "Password1!"
    })
    void shouldAcceptStrongPassword(String password) {

        RegisterRequest request = createRequest(password);

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {71, 72})
    void shouldAcceptPasswordWithinByteLimit(int length) {

        String password = "Aa1" + "x".repeat(length - 3);

        RegisterRequest request = createRequest(password);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectPasswordExceedingByteLimit() {

        String password = "Aa1" + "x".repeat(70);

        RegisterRequest request = createRequest(password);

        assertInvalidField(request, "passwordValid");
    }

    @Test
    void shouldRejectMultibytePasswordExceedingByteLimit() {

        String password = "Aa1" + "ş".repeat(35);

        RegisterRequest request = createRequest(password);

        assertInvalidField(request, "passwordValid");
    }

    @Test
    void shouldNotExposePasswordInToString() {

        RegisterRequest request = createRequest("Test1234");

        assertThat(request.toString())
                .doesNotContain("Test1234");
    }
        @ParameterizedTest
    @ValueSource(ints = {149, 150})
    void shouldAcceptEmailWithinLengthLimit(int length) {

        String email = "a".repeat(60)
                + "@"
                + "b".repeat(50)
                + "."
                + "c".repeat(length - 116)
                + ".com";

        assertThat(email).hasSize(length);

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                email,
                "Test1234"
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectEmailLongerThan150Characters() {

        String email = "a".repeat(60)
                + "@"
                + "b".repeat(50)
                + "."
                + "c".repeat(35)
                + ".com";

        assertThat(email).hasSize(151);

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                email,
                "Test1234"
        );

        assertInvalidField(request, "email");
    }
    private RegisterRequest createRequest(String password) {

        return new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                password
        );
    }

    private void assertInvalidField(
            RegisterRequest request,
            String fieldName
    ) {

        assertThat(validator.validate(request))
                .extracting(
                        violation -> violation.getPropertyPath().toString()
                )
                .contains(fieldName);
    }
}