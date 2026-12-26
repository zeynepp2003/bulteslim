package com.bulteslim.auth;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.security.RevokedToken;
import com.bulteslim.security.RevokedTokenRepository;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Oturum sonlandırma REST API entegrasyon testleri")
class LogoutControllerIT {

    private static final String LOGOUT_URL = "/api/auth/logout";

    private static final String LOGIN_URL = "/api/auth/login";

    private static final String PROFILE_URL = "/api/users/me";

    private static final String EMAIL = "student@example.com";

    private static final String PASSWORD = "Test1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RevokedTokenRepository revokedTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JsonMapper jsonMapper;

    private AppUser user;

    @BeforeEach
    void setUp() {

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                passwordEncoder.encode(PASSWORD)
        );

        user = userRepository.saveAndFlush(user);
    }

    private String generateToken() {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions logout(String token)
            throws Exception {

        return mockMvc.perform(
                post(LOGOUT_URL)
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        );
    }

    private ResultActions getProfile(String token)
            throws Exception {

        return mockMvc.perform(
                get(PROFILE_URL)
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        );
    }

    private String login() throws Exception {

        String request = """
                {
                    "email": "student@example.com",
                    "password": "Test1234"
                }
                """;

        String response = mockMvc.perform(
                post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return jsonMapper.readTree(response)
                .get("accessToken")
                .asString();
    }

    @Test
    @DisplayName("Geçerli token ile çıkış başarılı olmalı")
    void shouldLogoutSuccessfully() throws Exception {

        logout(generateToken())
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("BR-13 Çıkış yapılan token tekrar kullanılamamalı")
    void shouldRejectRevokedToken() throws Exception {

        String token = generateToken();

        getProfile(token)
                .andExpect(status().isOk());

        logout(token)
                .andExpect(status().isNoContent());

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token iptal kaydı veritabanına yazılmalı")
    void shouldPersistRevokedToken() throws Exception {

        String token = generateToken();

        Jwt jwt = jwtDecoder.decode(token);

        logout(token)
                .andExpect(status().isNoContent());

        assertThat(revokedTokenRepository
                .existsByTokenId(jwt.getId()))
                .isTrue();
    }

    @Test
    @DisplayName("İptal kaydı doğru kullanıcıya ait olmalı")
    void shouldAssociateRevocationWithCorrectUser()
            throws Exception {

        String token = generateToken();

        Jwt jwt = jwtDecoder.decode(token);

        logout(token)
                .andExpect(status().isNoContent());

        RevokedToken revokedToken = revokedTokenRepository
                .findByTokenId(jwt.getId())
                .orElseThrow();

        assertThat(revokedToken.getUserId())
                .isEqualTo(user.getId());

        assertThat(revokedToken.getTokenId())
                .isEqualTo(jwt.getId());

        assertThat(revokedToken.getExpiresAt())
                .isEqualTo(jwt.getExpiresAt());
    }

    @Test
    @DisplayName("JWT tamamı veritabanında saklanmamalı")
    void shouldStoreOnlyTokenIdentifier() throws Exception {

        String token = generateToken();

        Jwt jwt = jwtDecoder.decode(token);

        logout(token)
                .andExpect(status().isNoContent());

        RevokedToken revokedToken = revokedTokenRepository
                .findByTokenId(jwt.getId())
                .orElseThrow();

        assertThat(revokedToken.getTokenId())
                .isNotEqualTo(token)
                .isEqualTo(jwt.getId());
    }

    @Test
    @DisplayName("İptal zaman bilgileri tutarlı olmalı")
    void shouldStoreValidTimestamps() throws Exception {

        String token = generateToken();

        Jwt jwt = jwtDecoder.decode(token);

        Instant before = Instant.now().minusSeconds(1);

        logout(token)
                .andExpect(status().isNoContent());

        RevokedToken revokedToken = revokedTokenRepository
                .findByTokenId(jwt.getId())
                .orElseThrow();

        assertThat(revokedToken.getRevokedAt())
                .isAfter(before)
                .isBefore(revokedToken.getExpiresAt());
    }

    @Test
    @DisplayName("İkinci çıkış isteği reddedilmeli")
    void shouldRejectRepeatedLogout() throws Exception {

        String token = generateToken();

        logout(token)
                .andExpect(status().isNoContent());

        logout(token)
                .andExpect(status().isUnauthorized());

        assertThat(revokedTokenRepository
                .countByUserId(user.getId()))
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("Diğer aktif oturum korunmalı")
    void shouldPreserveOtherSessions() throws Exception {

        String firstToken = generateToken();

        String secondToken = generateToken();

        assertThat(firstToken).isNotEqualTo(secondToken);

        logout(firstToken)
                .andExpect(status().isNoContent());

        getProfile(firstToken)
                .andExpect(status().isUnauthorized());

        getProfile(secondToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    @DisplayName("Farklı oturumlar ayrı ayrı kapatılabilmeli")
    void shouldLogoutMultipleSessions() throws Exception {

        String firstToken = generateToken();

        String secondToken = generateToken();

        logout(firstToken)
                .andExpect(status().isNoContent());

        logout(secondToken)
                .andExpect(status().isNoContent());

        getProfile(firstToken)
                .andExpect(status().isUnauthorized());

        getProfile(secondToken)
                .andExpect(status().isUnauthorized());

        assertThat(revokedTokenRepository
                .countByUserId(user.getId()))
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("Çıkış başka bir kullanıcıyı etkilememeli")
    void shouldPreserveOtherUserSession() throws Exception {

        AppUser secondUser = new AppUser(
                "Mehmet",
                "Kaya",
                "mehmet@example.com",
                passwordEncoder.encode("Example123")
        );

        secondUser = userRepository.saveAndFlush(secondUser);

        String firstToken = generateToken();

        String secondToken = tokenService
                .generateToken(secondUser)
                .accessToken();

        logout(firstToken)
                .andExpect(status().isNoContent());

        getProfile(secondToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("mehmet@example.com"));
    }

    @Test
    @DisplayName("Token olmadan çıkış yapılamamalı")
    void shouldRejectMissingToken() throws Exception {

        mockMvc.perform(post(LOGOUT_URL))
                .andExpect(status().isUnauthorized());

        assertThat(revokedTokenRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid-token",
            "abc",
            "abc.def.ghi",
            "123456"
    })
    @DisplayName("Geçersiz token ile çıkış reddedilmeli")
    void shouldRejectInvalidToken(String token)
            throws Exception {

        logout(token)
                .andExpect(status().isUnauthorized());

        assertThat(revokedTokenRepository.count()).isZero();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Bütün kullanıcı rolleri çıkış yapabilmeli")
    void shouldAllowLogoutForAllRoles(Role role)
            throws Exception {

        user.changeRole(role);
        userRepository.saveAndFlush(user);

        String token = generateToken();

        logout(token)
                .andExpect(status().isNoContent());

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Pasif kullanıcı çıkış endpointine erişememeli")
    void shouldRejectInactiveUser() throws Exception {

        String token = generateToken();

        user.deactivate();
        userRepository.saveAndFlush(user);

        logout(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Çıkış kullanıcı hesabını silmemeli")
    void shouldPreserveUserAccount() throws Exception {

        logout(generateToken())
                .andExpect(status().isNoContent());

        assertThat(userRepository.existsById(user.getId()))
                .isTrue();
    }

    @Test
    @DisplayName("Çıkış kullanıcı hesabını pasifleştirmemeli")
    void shouldKeepUserActive() throws Exception {

        logout(generateToken())
                .andExpect(status().isNoContent());

        AppUser existingUser = userRepository
                .findById(user.getId())
                .orElseThrow();

        assertThat(existingUser.isActive()).isTrue();
    }

    @Test
    @DisplayName("Çıkış sonrasında tekrar giriş yapılabilmeli")
    void shouldAllowLoginAfterLogout() throws Exception {

        String firstToken = login();

        logout(firstToken)
                .andExpect(status().isNoContent());

        String secondToken = login();

        assertThat(secondToken).isNotEqualTo(firstToken);

        getProfile(secondToken)
                .andExpect(status().isOk());

        getProfile(firstToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Giriş profil ve çıkış akışı doğrulanmalı")
    void shouldCompleteAuthenticationLifecycle()
            throws Exception {

        String token = login();

        getProfile(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));

        logout(token)
                .andExpect(status().isNoContent());

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Çıkış sırasında HTTP oturumu oluşmamalı")
    void shouldNotCreateHttpSession() throws Exception {

        var result = logout(generateToken())
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(result.getRequest().getSession(false))
                .isNull();
    }
}