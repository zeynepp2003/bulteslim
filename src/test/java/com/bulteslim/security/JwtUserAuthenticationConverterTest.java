package com.bulteslim.security;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("JWT kullanıcı kimlik doğrulama birim testleri")
class JwtUserAuthenticationConverterTest {

    private static final Long USER_ID = 1L;

    private static final String TOKEN_ID = "test-token-id";

    @Mock
    private UserRepository userRepository;
        @Mock
    private RevokedTokenRepository revokedTokenRepository;

    private JwtUserAuthenticationConverter converter;

    private AppUser user;

    @BeforeEach
    void setUp() {

                converter = new JwtUserAuthenticationConverter(
                userRepository,
                revokedTokenRepository
        );

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "encoded-password"
        );
    }

    private Jwt validJwt() {

        return Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(USER_ID.toString())
                .claim("jti", TOKEN_ID)
                .claim("role", "STUDENT")
                .issuedAt(Instant.now().minusSeconds(10))
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }

    @Test
    @DisplayName("Geçerli JWT ile kimlik doğrulanmalı")
    void shouldAuthenticateValidUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(validJwt());

        assertThat(result).isNotNull();
        assertThat(result.isAuthenticated()).isTrue();

        verify(userRepository).findById(USER_ID);
    }

    @Test
    @DisplayName("Kimlik bilgileri UserResponse tipinde olmalı")
    void shouldReturnUserResponseAsPrincipal() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(validJwt());

        assertThat(result.getPrincipal())
                .isInstanceOf(UserResponse.class);

        UserResponse principal =
                (UserResponse) result.getPrincipal();

        assertThat(principal.firstName()).isEqualTo("Ayşe");
        assertThat(principal.lastName()).isEqualTo("Yılmaz");

        assertThat(principal.email())
                .isEqualTo("student@example.com");

        assertThat(principal.active()).isTrue();
    }

    @Test
    @DisplayName("Kimlik doğrulama sonucunda parola tutulmamalı")
    void shouldNotExposeCredentials() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(validJwt());

        assertThat(result.getCredentials()).isNull();

        assertThat(result.getPrincipal().toString())
                .doesNotContain("encoded-password");
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Her rol doğru yetkiye dönüştürülmeli")
    void shouldMapUserRoleToAuthority(Role role) {

        user.changeRole(role);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(validJwt());

        assertThat(result.getAuthorities())
                .hasSize(1)
                .extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_" + role.name());
    }

    @Test
    @DisplayName("Veritabanında bulunmayan kullanıcı reddedilmeli")
    void shouldRejectUnknownUser() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> converter.convert(validJwt()))
                .isInstanceOf(InvalidBearerTokenException.class);

        verify(userRepository).findById(USER_ID);
    }

    @Test
    @DisplayName("Pasif kullanıcı reddedilmeli")
    void shouldRejectInactiveUser() {

        user.deactivate();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> converter.convert(validJwt()))
                .isInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    @DisplayName("Süresi dolmuş JWT reddedilmeli")
    void shouldRejectExpiredToken() {

        Jwt jwt = mock(Jwt.class);

        when(jwt.getExpiresAt())
                .thenReturn(Instant.now().minusSeconds(60));

        assertThatThrownBy(() -> converter.convert(jwt))
                .isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Son kullanma tarihi olmayan JWT reddedilmeli")
    void shouldRejectMissingExpiration() {

        Jwt jwt = mock(Jwt.class);

        when(jwt.getExpiresAt()).thenReturn(null);

        assertThatThrownBy(() -> converter.convert(jwt))
                .isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Eksik veya boş token kimliği reddedilmeli")
    void shouldRejectInvalidTokenId(String tokenId) {

        Jwt jwt = mock(Jwt.class);

        when(jwt.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(jwt.getId()).thenReturn(tokenId);

        assertThatThrownBy(() -> converter.convert(jwt))
                .isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "abc",
            "1.5",
            "0",
            "-1",
            "-100",
            "9223372036854775808"
    })
    @DisplayName("Geçersiz kullanıcı kimlikleri reddedilmeli")
    void shouldRejectInvalidSubject(String subject) {

        Jwt jwt = mock(Jwt.class);

        when(jwt.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(jwt.getId()).thenReturn(TOKEN_ID);

        when(jwt.getSubject()).thenReturn(subject);

        assertThatThrownBy(() -> converter.convert(jwt))
                .isInstanceOf(InvalidBearerTokenException.class);

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Güncel veritabanı rolü kullanılmalı")
    void shouldUseCurrentDatabaseRole() {

        user.changeRole(Role.STAFF);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(validJwt());

        assertThat(result.getAuthorities())
                .extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_STAFF");
    }

    @Test
    @DisplayName("Yönetici yetkisi kaldırılan kullanıcı korunmalı")
    void shouldUseReducedDatabasePrivileges() {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(USER_ID.toString())
                .claim("jti", TOKEN_ID)
                .claim("role", "ADMIN")
                .issuedAt(Instant.now().minusSeconds(10))
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        user.changeRole(Role.STUDENT);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(jwt);

        assertThat(result.getAuthorities())
                .extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_STUDENT")
                .doesNotContain("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Veritabanı hatası gizlenmemeli")
    void shouldPropagateDatabaseFailure() {

        when(userRepository.findById(USER_ID))
                .thenThrow(new IllegalStateException(
                        "Database unavailable"
                ));

        assertThatThrownBy(() -> converter.convert(validJwt()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
        @Test
    @DisplayName("İptal edilmiş JWT reddedilmeli")
    void shouldRejectRevokedToken() {

        when(revokedTokenRepository.existsByTokenId(TOKEN_ID))
                .thenReturn(true);

        assertThatThrownBy(() -> converter.convert(validJwt()))
                .isInstanceOf(InvalidBearerTokenException.class);

        verify(revokedTokenRepository).existsByTokenId(TOKEN_ID);

        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Doğrulanmış token bilgileri korunmalı")
    void shouldPreserveTokenDetails() {

        Jwt jwt = validJwt();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        AbstractAuthenticationToken result =
                converter.convert(jwt);

        assertThat(result.getDetails())
                .isInstanceOf(TokenDetails.class);

        TokenDetails details =
                (TokenDetails) result.getDetails();

        assertThat(details.tokenId()).isEqualTo(TOKEN_ID);

        assertThat(details.expiresAt())
                .isEqualTo(jwt.getExpiresAt());
    }
}