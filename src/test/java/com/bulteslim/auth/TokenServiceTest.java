package com.bulteslim.auth;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import com.bulteslim.config.JwtConfig;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

@DisplayName("JWT token servisi birim testleri")
class TokenServiceTest {

    private static final String ISSUER = "bulteslim";
    private static final long EXPIRATION_SECONDS = 3600;

    private TokenService tokenService;
    private JwtDecoder jwtDecoder;
    private JwtEncoder jwtEncoder;
    private AppUser user;

    @BeforeEach
    void setUp() {

        byte[] keyBytes = new byte[32];

        new SecureRandom().nextBytes(keyBytes);

        String secret = Base64.getEncoder()
                .encodeToString(keyBytes);

        JwtConfig config = new JwtConfig();

        SecretKey key = config.jwtSecretKey(secret);

        jwtEncoder = config.jwtEncoder(key);
        jwtDecoder = config.jwtDecoder(key, ISSUER);

        tokenService = new TokenService(
                jwtEncoder,
                ISSUER,
                EXPIRATION_SECONDS
        );

        user = mock(AppUser.class);

        when(user.getId()).thenReturn(1L);
        when(user.getFirstName()).thenReturn("Ayşe");
        when(user.getLastName()).thenReturn("Yılmaz");
        when(user.getEmail()).thenReturn("student@example.com");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.isActive()).thenReturn(true);
    }

    private Jwt generateAndDecodeToken() {

        TokenResponse response = tokenService.generateToken(user);

        return jwtDecoder.decode(response.accessToken());
    }

    @Test
    @DisplayName("FR-06 Geçerli token oluşturulmalı")
    void shouldGenerateToken() {

        TokenResponse response = tokenService.generateToken(user);

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }

    @Test
    @DisplayName("Token üç bölümden oluşmalı")
    void shouldGenerateThreePartToken() {

        TokenResponse response = tokenService.generateToken(user);

        String[] parts = response.accessToken().split("\\.");

        assertThat(parts).hasSize(3);
    }

    @Test
    @DisplayName("Token kullanıcı kimliğini içermeli")
    void shouldContainUserId() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getSubject()).isEqualTo("1");
    }

    @Test
    @DisplayName("Token doğru issuer bilgisini içermeli")
    void shouldContainCorrectIssuer() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getClaimAsString("iss"))
                .isEqualTo(ISSUER);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("BR-14 Kullanıcı rolü doğru kaydedilmeli")
    void shouldContainCorrectRole(Role role) {

        when(user.getRole()).thenReturn(role);

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getClaimAsString("role"))
                .isEqualTo(role.name());
    }

    @Test
    @DisplayName("Token oluşturulma zamanı bulunmalı")
    void shouldContainIssuedAt() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getIssuedAt()).isNotNull();

        assertThat(jwt.getIssuedAt())
                .isBeforeOrEqualTo(Instant.now());
    }

    @Test
    @DisplayName("Token son kullanma zamanı bulunmalı")
    void shouldContainExpirationTime() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getExpiresAt()).isNotNull();

        assertThat(jwt.getExpiresAt())
                .isAfter(Instant.now());
    }

    @Test
    @DisplayName("BR-11 Token geçerlilik süresi 60 dakika olmalı")
    void shouldExpireAfterSixtyMinutes() {

        Jwt jwt = generateAndDecodeToken();

        Duration duration = Duration.between(
                jwt.getIssuedAt(),
                jwt.getExpiresAt()
        );

        assertThat(duration.getSeconds()).isEqualTo(3600);
    }

    @Test
    @DisplayName("Token benzersiz kimlik içermeli")
    void shouldContainTokenId() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getId()).isNotBlank();

        UUID tokenId = UUID.fromString(jwt.getId());

        assertThat(tokenId).isNotNull();
    }

    @Test
    @DisplayName("Her token farklı kimliğe sahip olmalı")
    void shouldGenerateUniqueTokenIds() {

        Jwt firstToken = generateAndDecodeToken();
        Jwt secondToken = generateAndDecodeToken();

        assertThat(firstToken.getId())
                .isNotEqualTo(secondToken.getId());
    }

    @Test
    @DisplayName("Aynı kullanıcı için farklı tokenlar oluşturulmalı")
    void shouldGenerateDifferentTokens() {

        TokenResponse first = tokenService.generateToken(user);
        TokenResponse second = tokenService.generateToken(user);

        assertThat(first.accessToken())
                .isNotEqualTo(second.accessToken());
    }

    @Test
    @DisplayName("JWT imzalama algoritması HS256 olmalı")
    void shouldUseCorrectAlgorithm() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getHeaders().get("alg"))
                .isEqualTo("HS256");
    }

    @Test
    @DisplayName("Token hassas kullanıcı bilgilerini içermemeli")
    void shouldNotContainSensitiveInformation() {

        Jwt jwt = generateAndDecodeToken();

        assertThat(jwt.getClaims())
                .doesNotContainKeys(
                        "password",
                        "passwordHash",
                        "password_hash",
                        "email",
                        "firstName",
                        "lastName"
                );
    }

    @Test
    @DisplayName("Token yanıtında kullanıcı bilgileri bulunmalı")
    void shouldReturnUserInformation() {

        TokenResponse response = tokenService.generateToken(user);

        assertThat(response.user().id()).isEqualTo(1L);
        assertThat(response.user().firstName()).isEqualTo("Ayşe");
        assertThat(response.user().lastName()).isEqualTo("Yılmaz");
        assertThat(response.user().role()).isEqualTo(Role.STUDENT);
        assertThat(response.user().active()).isTrue();
    }

    @Test
    @DisplayName("BR-10 Pasif kullanıcı için token üretilmemeli")
    void shouldRejectInactiveUser() {

        when(user.isActive()).thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> tokenService.generateToken(user)
        );
    }

    @Test
    @DisplayName("Kimliği olmayan kullanıcı için token üretilmemeli")
    void shouldRejectUserWithoutId() {

        when(user.getId()).thenReturn(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> tokenService.generateToken(user)
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, 0, 3601, 7200})
    @DisplayName("NFR-03 Geçersiz token süresi reddedilmeli")
    void shouldRejectInvalidExpirationTime(long duration) {

        assertThrows(
                IllegalArgumentException.class,
                () -> new TokenService(
                        jwtEncoder,
                        ISSUER,
                        duration
                )
        );
    }

    @Test
    @DisplayName("Token bilgisi toString içerisinde görünmemeli")
    void shouldNotExposeTokenInToString() {

        TokenResponse response = tokenService.generateToken(user);

        assertThat(response.toString())
                .doesNotContain(response.accessToken());
    }
}