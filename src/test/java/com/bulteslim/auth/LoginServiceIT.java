package com.bulteslim.auth;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.exception.InvalidCredentialsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.validation.ConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class LoginServiceIT {

    private static final String EMAIL = "ayse@example.com";
    private static final String PASSWORD = "Test1234";

    @Autowired
    private LoginService loginService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private AppUser user;
    private LoginRequest request;

    @BeforeEach
    void setUp() {

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                passwordEncoder.encode(PASSWORD)
        );

        user = userRepository.saveAndFlush(user);

        request = new LoginRequest(EMAIL, PASSWORD);
    }

    @Test
    void shouldLoginWithValidCredentials() {

        TokenResponse response = loginService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
    }

    @Test
    void shouldReturnCorrectUserInformation() {

        TokenResponse response = loginService.login(request);

        assertThat(response.user().id()).isEqualTo(user.getId());
        assertThat(response.user().firstName()).isEqualTo("Ayşe");
        assertThat(response.user().lastName()).isEqualTo("Yılmaz");
        assertThat(response.user().email()).isEqualTo(EMAIL);
        assertThat(response.user().role()).isEqualTo(Role.STUDENT);
        assertThat(response.user().active()).isTrue();
    }

    @Test
    void shouldGenerateValidSignedToken() {

        TokenResponse response = loginService.login(request);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(jwt.getSubject())
                .isEqualTo(user.getId().toString());

        assertThat(jwt.getClaimAsString("iss"))
                .isEqualTo("bulteslim");

        assertThat(jwt.getId()).isNotBlank();

        assertThat(jwt.getClaimAsString("role"))
                .isEqualTo("STUDENT");
    }

    @Test
    void shouldGenerateTokenWithCorrectExpiration() {

        TokenResponse response = loginService.login(request);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(jwt.getIssuedAt()).isNotNull();
        assertThat(jwt.getExpiresAt()).isNotNull();

        assertThat(jwt.getExpiresAt())
                .isAfter(Instant.now());

        assertThat(jwt.getExpiresAt())
                .isEqualTo(jwt.getIssuedAt().plusSeconds(3600));
    }

    @Test
    void shouldGenerateDifferentTokensForRepeatedLogins() {

        TokenResponse first = loginService.login(request);
        TokenResponse second = loginService.login(request);

        assertThat(first.accessToken())
                .isNotEqualTo(second.accessToken());

        Jwt firstJwt = jwtDecoder.decode(first.accessToken());
        Jwt secondJwt = jwtDecoder.decode(second.accessToken());

        assertThat(firstJwt.getId())
                .isNotEqualTo(secondJwt.getId());

        assertThat(firstJwt.getSubject())
                .isEqualTo(secondJwt.getSubject());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void shouldLoginWithEverySupportedRole(Role role) {

        user.changeRole(role);
        userRepository.saveAndFlush(user);

        TokenResponse response = loginService.login(request);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(response.user().role()).isEqualTo(role);

        assertThat(jwt.getClaimAsString("role"))
                .isEqualTo(role.name());
    }

    @Test
    void shouldRejectUnknownEmail() {

        LoginRequest unknownRequest = new LoginRequest(
                "unknown@example.com",
                PASSWORD
        );

        assertThatThrownBy(() -> loginService.login(unknownRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Wrong1234",
            "test1234",
            "TEST1234",
            "Test12345",
            " Test1234",
            "Test1234 "
    })
    void shouldRejectIncorrectPasswords(String password) {

        LoginRequest invalidRequest = new LoginRequest(
                EMAIL,
                password
        );

        assertThatThrownBy(() -> loginService.login(invalidRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");
    }

    @Test
    void shouldRejectInactiveUser() {

        user.deactivate();
        userRepository.saveAndFlush(user);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");
    }

    @Test
    void shouldAllowReactivatedUserToLogin() {

        user.deactivate();
        userRepository.saveAndFlush(user);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        user.activate();
        userRepository.saveAndFlush(user);

        TokenResponse response = loginService.login(request);

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().active()).isTrue();
    }

    @Test
    void shouldNormalizeEmailDuringLogin() {

        LoginRequest normalizedRequest = new LoginRequest(
                "  AYSE@EXAMPLE.COM  ",
                PASSWORD
        );

        TokenResponse response =
                loginService.login(normalizedRequest);

        assertThat(response.user().email()).isEqualTo(EMAIL);
    }

    @Test
    void shouldRejectOldPasswordAfterPasswordChange() {

        user.changePassword(
                passwordEncoder.encode("NewPassword123")
        );

        userRepository.saveAndFlush(user);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void shouldAcceptNewPasswordAfterPasswordChange() {

        String newPassword = "NewPassword123";

        user.changePassword(
                passwordEncoder.encode(newPassword)
        );

        userRepository.saveAndFlush(user);

        LoginRequest newRequest = new LoginRequest(
                EMAIL,
                newPassword
        );

        TokenResponse response = loginService.login(newRequest);

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().id()).isEqualTo(user.getId());
    }

    @Test
    void shouldNotExposeSensitiveInformationInToken() {

        TokenResponse response = loginService.login(request);

        Jwt jwt = jwtDecoder.decode(response.accessToken());

        assertThat(jwt.getClaims()).doesNotContainKeys(
                "password",
                "passwordHash",
                "password_hash",
                "email",
                "firstName",
                "lastName"
        );
    }

    @Test
    void shouldNotCreateNewUserDuringLogin() {

        long countBefore = userRepository.count();

        loginService.login(request);

        assertThat(userRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void shouldNotCreateUserAfterFailedLogin() {

        long countBefore = userRepository.count();

        LoginRequest invalidRequest = new LoginRequest(
                "unknown@example.com",
                PASSWORD
        );

        assertThatThrownBy(() -> loginService.login(invalidRequest))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(userRepository.count()).isEqualTo(countBefore);
    }

    @Test
    void shouldRejectNullRequest() {

        assertThatThrownBy(() -> loginService.login(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "invalid-email",
            "ayse@"
    })
    void shouldRejectInvalidEmail(String email) {

        LoginRequest invalidRequest = new LoginRequest(
                email,
                PASSWORD
        );

        assertThatThrownBy(() -> loginService.login(invalidRequest))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   "
    })
    void shouldRejectBlankPassword(String password) {

        LoginRequest invalidRequest = new LoginRequest(
                EMAIL,
                password
        );

        assertThatThrownBy(() -> loginService.login(invalidRequest))
                .isInstanceOf(ConstraintViolationException.class);
    }
}