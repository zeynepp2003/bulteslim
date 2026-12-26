package com.bulteslim.user;

import java.time.Instant;
import java.util.UUID;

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
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.auth.TokenService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kullanıcı profili ve JWT entegrasyon testleri")
class UserControllerIT {

    private static final String PROFILE_URL = "/api/users/me";

    private static final String EMAIL = "student@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtEncoder jwtEncoder;

    private AppUser user;

    @BeforeEach
    void setUp() {

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                passwordEncoder.encode("Test1234")
        );

        user = userRepository.saveAndFlush(user);
    }

    private String generateToken() {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions getProfile(String token)
            throws Exception {

        return mockMvc.perform(
                get(PROFILE_URL)
                        .header("Authorization", "Bearer " + token)
        );
    }

    private String createToken(
            String subject,
            String issuer,
            Instant issuedAt,
            Instant expiresAt
    ) {

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(subject)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("role", "STUDENT")
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    @DisplayName("Geçerli JWT ile profil görüntülenebilmeli")
    void shouldReturnCurrentUser() throws Exception {

        getProfile(generateToken())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id")
                        .value(user.getId().intValue()))
                .andExpect(jsonPath("$.firstName").value("Ayşe"))
                .andExpect(jsonPath("$.lastName").value("Yılmaz"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("Profil yanıtı parola bilgisi içermemeli")
    void shouldNotExposePassword() throws Exception {

        getProfile(generateToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password_hash").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Bütün kullanıcı rolleri kendi profiline erişebilmeli")
    void shouldAllowAllRolesToAccessOwnProfile(Role role)
            throws Exception {

        user.changeRole(role);
        userRepository.saveAndFlush(user);

        getProfile(generateToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(role.name()));
    }

    @Test
    @DisplayName("Token olmadan erişim engellenmeli")
    void shouldRejectMissingToken() throws Exception {

        mockMvc.perform(get(PROFILE_URL))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid-token",
            "abc",
            "abc.def.ghi",
            "123456",
            "not-a-valid-jwt"
    })
    @DisplayName("Geçersiz token değerleri reddedilmeli")
    void shouldRejectInvalidTokens(String token)
            throws Exception {

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Boş Bearer başlığı reddedilmeli")
    void shouldRejectEmptyBearerToken() throws Exception {

        mockMvc.perform(
                get(PROFILE_URL)
                        .header("Authorization", "Bearer ")
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Bearer öneki olmayan token reddedilmeli")
    void shouldRejectTokenWithoutBearerPrefix() throws Exception {

        mockMvc.perform(
                get(PROFILE_URL)
                        .header("Authorization", generateToken())
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Süresi dolmuş token reddedilmeli")
    void shouldRejectExpiredToken() throws Exception {

        Instant now = Instant.now();

        String token = createToken(
                user.getId().toString(),
                "bulteslim",
                now.minusSeconds(7200),
                now.minusSeconds(3600)
        );

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Süresi yeni dolmuş token reddedilmeli")
    void shouldRejectRecentlyExpiredToken() throws Exception {

        Instant now = Instant.now();

        String token = createToken(
                user.getId().toString(),
                "bulteslim",
                now.minusSeconds(3600),
                now.minusSeconds(1)
        );

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Yanlış issuer içeren token reddedilmeli")
    void shouldRejectIncorrectIssuer() throws Exception {

        Instant now = Instant.now();

        String token = createToken(
                user.getId().toString(),
                "invalid-issuer",
                now.minusSeconds(10),
                now.plusSeconds(3600)
        );

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Geçersiz imzaya sahip token reddedilmeli")
    void shouldRejectInvalidSignature() throws Exception {

        String token = generateToken();

        String[] parts = token.split("\\.");

        String invalidSignature =
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";

        String invalidToken = parts[0]
                + "."
                + parts[1]
                + "."
                + invalidSignature;

        getProfile(invalidToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Silinen kullanıcı eski token ile erişememeli")
    void shouldRejectDeletedUser() throws Exception {

        String token = generateToken();

        userRepository.delete(user);
        userRepository.flush();

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Pasifleştirilen kullanıcı eski token ile erişememeli")
    void shouldRejectDeactivatedUser() throws Exception {

        String token = generateToken();

        user.deactivate();
        userRepository.saveAndFlush(user);

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Güncel kullanıcı rolü profilde gösterilmeli")
    void shouldReturnUpdatedRole() throws Exception {

        String token = generateToken();

        user.changeRole(Role.STAFF);
        userRepository.saveAndFlush(user);

        getProfile(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STAFF"));
    }

    @Test
    @DisplayName("Güncellenen profil bilgileri görüntülenebilmeli")
    void shouldReturnUpdatedProfile() throws Exception {

        String token = generateToken();

        user.updateProfile("Zeynep", "Demir");

        userRepository.saveAndFlush(user);

        getProfile(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Zeynep"))
                .andExpect(jsonPath("$.lastName").value("Demir"));
    }

    @Test
    @DisplayName("Kullanıcı yalnızca kendi profilini görüntülemeli")
    void shouldReturnOnlyAuthenticatedUserProfile()
            throws Exception {

        AppUser anotherUser = new AppUser(
                "Mehmet",
                "Kaya",
                "mehmet@example.com",
                passwordEncoder.encode("Example123")
        );

        userRepository.saveAndFlush(anotherUser);

        getProfile(generateToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.firstName").value("Ayşe"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc",
            "-1",
            "0",
            "1.5",
            "9223372036854775808"
    })
    @DisplayName("Geçersiz kullanıcı kimlikleri reddedilmeli")
    void shouldRejectInvalidSubject(String subject)
            throws Exception {

        Instant now = Instant.now();

        String token = createToken(
                subject,
                "bulteslim",
                now.minusSeconds(10),
                now.plusSeconds(3600)
        );

        getProfile(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Öğrenci yönetici alanına erişememeli")
    void shouldRejectStudentFromAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/users")
                        .header(
                                "Authorization",
                                "Bearer " + generateToken()
                        )
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Görevli yönetici alanına erişememeli")
    void shouldRejectStaffFromAdminEndpoint()
            throws Exception {

        user.changeRole(Role.STAFF);
        userRepository.saveAndFlush(user);

        mockMvc.perform(
                get("/api/admin/users")
                        .header(
                                "Authorization",
                                "Bearer " + generateToken()
                        )
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Yönetici yetkisi kaldırıldığında erişim engellenmeli")
    void shouldRejectFormerAdmin() throws Exception {

        user.changeRole(Role.ADMIN);
        userRepository.saveAndFlush(user);

        String token = generateToken();

        user.changeRole(Role.STUDENT);
        userRepository.saveAndFlush(user);

        mockMvc.perform(
                get("/api/admin/users")
                        .header("Authorization", "Bearer " + token)
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Profil erişimi HTTP oturumu oluşturmamalı")
    void shouldNotCreateSession() throws Exception {

        var result = getProfile(generateToken())
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getRequest().getSession(false))
                .isNull();
    }

    @Test
    @DisplayName("Profil görüntüleme kullanıcı sayısını değiştirmemeli")
    void shouldNotChangeUserCount() throws Exception {

        long countBefore = userRepository.count();

        getProfile(generateToken())
                .andExpect(status().isOk());

        assertThat(userRepository.count())
                .isEqualTo(countBefore);
    }
}