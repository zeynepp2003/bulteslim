package com.bulteslim.admin;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.bulteslim.user.Role;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

@DisplayName("Yönetici istek doğrulama birim testleri")
class AdminRequestValidationTest {

    private static ValidatorFactory validatorFactory;

    private static Validator validator;

    @BeforeAll
    static void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {

        validatorFactory.close();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("FR-15 Geçerli roller kabul edilmeli")
    void shouldAcceptAllowedRoles(Role role) {

        ChangeRoleRequest request =
                new ChangeRoleRequest(role);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("BR-16 ADMIN rolü atanamamalı")
    void shouldRejectAdminRole() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(Role.ADMIN);

        assertThat(validator.validate(request))
                .hasSize(1);
    }

    @Test
    @DisplayName("Eksik rol reddedilmeli")
    void shouldRejectNullRole() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(null);

        assertThat(validator.validate(request))
                .hasSize(1);
    }

    @Test
    @DisplayName("Eksik rol doğru alan hatasını üretmeli")
    void shouldReturnCorrectNullRoleField() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(null);

        Set<ConstraintViolation<ChangeRoleRequest>> errors =
                validator.validate(request);

        assertThat(errors)
                .extracting(error ->
                        error.getPropertyPath().toString()
                )
                .containsExactly("role");
    }

    @Test
    @DisplayName("Eksik rol doğru hata mesajını üretmeli")
    void shouldReturnCorrectNullRoleMessage() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(null);

        assertThat(validator.validate(request))
                .extracting(ConstraintViolation::getMessage)
                .containsExactly(
                        "Kullanıcı rolü zorunludur."
                );
    }

    @Test
    @DisplayName("ADMIN rolü doğru hata mesajını üretmeli")
    void shouldReturnAdminRoleErrorMessage() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(Role.ADMIN);

        assertThat(validator.validate(request))
                .extracting(ConstraintViolation::getMessage)
                .containsExactly(
                        "Yalnızca STUDENT veya STAFF rolü atanabilir."
                );
    }

    @Test
    @DisplayName("ADMIN rolü özel doğrulama hatası üretmeli")
    void shouldReturnRoleAllowedViolation() {

        ChangeRoleRequest request =
                new ChangeRoleRequest(Role.ADMIN);

        assertThat(validator.validate(request))
                .extracting(error ->
                        error.getPropertyPath().toString()
                )
                .containsExactly("roleAllowed");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("FR-16 Geçerli hesap durumları kabul edilmeli")
    void shouldAcceptValidAccountStatuses(boolean active) {

        ChangeStatusRequest request =
                new ChangeStatusRequest(active);

        assertThat(validator.validate(request))
                .isEmpty();
    }

    @Test
    @DisplayName("Eksik hesap durumu reddedilmeli")
    void shouldRejectNullAccountStatus() {

        ChangeStatusRequest request =
                new ChangeStatusRequest(null);

        assertThat(validator.validate(request))
                .hasSize(1);
    }

    @Test
    @DisplayName("Eksik hesap durumu doğru alan hatasını üretmeli")
    void shouldReturnCorrectStatusField() {

        ChangeStatusRequest request =
                new ChangeStatusRequest(null);

        assertThat(validator.validate(request))
                .extracting(error ->
                        error.getPropertyPath().toString()
                )
                .containsExactly("active");
    }

    @Test
    @DisplayName("Eksik hesap durumu doğru mesajı üretmeli")
    void shouldReturnCorrectStatusMessage() {

        ChangeStatusRequest request =
                new ChangeStatusRequest(null);

        assertThat(validator.validate(request))
                .extracting(ConstraintViolation::getMessage)
                .containsExactly(
                        "Hesap durumu zorunludur."
                );
    }
}