package com.bulteslim.auth;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bulteslim.exception.InvalidCredentialsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    private static final String EMAIL = "ayse@example.com";
    private static final String PASSWORD = "Test1234";
    private static final String HASH = "encoded-password";
    private static final String DUMMY_HASH = "dummy-hash";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    private LoginService loginService;
    private AppUser user;
    private LoginRequest request;

    @BeforeEach
    void setUp() {

        when(passwordEncoder.encode(anyString()))
                .thenReturn(DUMMY_HASH);

        loginService = new LoginService(
                userRepository,
                passwordEncoder,
                tokenService
        );

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                HASH
        );

        request = new LoginRequest(EMAIL, PASSWORD);
    }

    @Test
    void shouldLoginWithValidCredentials() {

        TokenResponse expected = createTokenResponse();

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        when(tokenService.generateToken(user))
                .thenReturn(expected);

        TokenResponse result = loginService.login(request);

        assertThat(result).isSameAs(expected);
        assertThat(result.accessToken()).isEqualTo("test-token");
        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.expiresIn()).isEqualTo(3600L);

        verify(userRepository).findByEmail(EMAIL);
        verify(passwordEncoder).matches(PASSWORD, HASH);
        verify(tokenService).generateToken(user);
    }

    @Test
    void shouldRejectUnknownEmail() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");

        verify(passwordEncoder).matches(PASSWORD, DUMMY_HASH);
        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectIncorrectPassword() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(false);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectInactiveUser() {

        user.deactivate();

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-posta adresi veya parola hatalı.");

        verify(passwordEncoder).matches(PASSWORD, HASH);
        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectInactiveUserWithIncorrectPassword() {

        user.deactivate();

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(false);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldNormalizeEmailBeforeLogin() {

        LoginRequest upperCaseRequest = new LoginRequest(
                "  AYSE@EXAMPLE.COM  ",
                PASSWORD
        );

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        when(tokenService.generateToken(user))
                .thenReturn(createTokenResponse());

        TokenResponse result =
                loginService.login(upperCaseRequest);

        assertThat(result).isNotNull();

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void shouldPreservePasswordWhitespace() {

        String password = " Test1234 ";

        LoginRequest spacedRequest =
                new LoginRequest(EMAIL, password);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(password, HASH))
                .thenReturn(false);

        assertThatThrownBy(() -> loginService.login(spacedRequest))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(password, HASH);
        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldRejectUnknownUserEvenWhenDummyHashMatches() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        when(passwordEncoder.matches(PASSWORD, DUMMY_HASH))
                .thenReturn(true);

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldPropagateRepositoryFailure() {

        when(userRepository.findByEmail(EMAIL))
                .thenThrow(new IllegalStateException(
                        "Database unavailable"
                ));

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");

        verifyNoInteractions(tokenService);
    }

    @Test
    void shouldPropagateTokenGenerationFailure() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        when(tokenService.generateToken(user))
                .thenThrow(new IllegalStateException(
                        "Token generation failed"
                ));

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Token generation failed");

        verify(tokenService).generateToken(user);
    }

    @Test
    void shouldPropagatePasswordEncoderFailure() {

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenThrow(new IllegalStateException(
                        "Password verification failed"
                ));

        assertThatThrownBy(() -> loginService.login(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Password verification failed");

        verifyNoInteractions(tokenService);
    }

    private TokenResponse createTokenResponse() {

        UserResponse response = new UserResponse(
                1L,
                "Ayşe",
                "Yılmaz",
                EMAIL,
                Role.STUDENT,
                true
        );

        return new TokenResponse(
                "test-token",
                "Bearer",
                3600L,
                response
        );
    }
}