package com.bulteslim.user;

import java.time.Instant;
import java.util.UUID;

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
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.auth.TokenService;

import jakarta.persistence.EntityManager;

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
    private EntityManager entityManager;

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
        private static final String PASSWORD_URL =
            "/api/users/me/password";

    private ResultActions updateProfile(
            String token,
            String json
    ) throws Exception {

        return mockMvc.perform(
                put(PROFILE_URL)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private ResultActions changePassword(
            String token,
            String json
    ) throws Exception {

        return mockMvc.perform(
                put(PASSWORD_URL)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private String validProfileRequest() {

        return """
                {
                    "firstName": "Zeynep",
                    "lastName": "Demir"
                }
                """;
    }

    private String validPasswordRequest() {

        return """
                {
                    "currentPassword": "Test1234",
                    "newPassword": "YeniParola123"
                }
                """;
    }

    private AppUser reloadCurrentUser() {

        Long userId = user.getId();

        entityManager.flush();
        entityManager.clear();

        return userRepository.findById(userId)
                .orElseThrow();
    }

    @Test
    @DisplayName("FR-12 Profil başarıyla güncellenmeli")
    void shouldUpdateProfileSuccessfully() throws Exception {

        updateProfile(
                generateToken(),
                validProfileRequest()
        )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.firstName").value("Zeynep"))
                .andExpect(jsonPath("$.lastName").value("Demir"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("Profil değişiklikleri veritabanına kaydedilmeli")
    void shouldPersistUpdatedProfile() throws Exception {

        updateProfile(
                generateToken(),
                validProfileRequest()
        ).andExpect(status().isOk());

        AppUser updated = reloadCurrentUser();

        assertThat(updated.getFirstName()).isEqualTo("Zeynep");
        assertThat(updated.getLastName()).isEqualTo("Demir");
        assertThat(updated.getEmail()).isEqualTo(EMAIL);
        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);
        assertThat(updated.isActive()).isTrue();
    }

    @Test
    @DisplayName("Profil güncellemesi parola hashini değiştirmemeli")
    void shouldPreservePasswordDuringProfileUpdate()
            throws Exception {

        String originalHash = user.getPasswordHash();

        updateProfile(
                generateToken(),
                validProfileRequest()
        ).andExpect(status().isOk());

        AppUser updated = reloadCurrentUser();

        assertThat(updated.getPasswordHash())
                .isEqualTo(originalHash);
    }

    @Test
    @DisplayName("Profil güncellemesi JWT'yi geçersiz kılmamalı")
    void shouldKeepTokenAfterProfileUpdate() throws Exception {

        String token = generateToken();

        updateProfile(
                token,
                validProfileRequest()
        ).andExpect(status().isOk());

        getProfile(token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Zeynep"))
                .andExpect(jsonPath("$.lastName").value("Demir"));
    }

    @Test
    @DisplayName("Profil yanıtında hassas bilgiler bulunmamalı")
    void shouldHideSensitiveFieldsAfterUpdate() throws Exception {

        updateProfile(
                generateToken(),
                validProfileRequest()
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.passwordVersion")
                        .doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "A"})
    @DisplayName("Geçersiz ad reddedilmeli")
    void shouldRejectInvalidProfileFirstName(
            String firstName
    ) throws Exception {

        String json = """
                {
                    "firstName": "%s",
                    "lastName": "Demir"
                }
                """.formatted(firstName);

        updateProfile(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   ", "D"})
    @DisplayName("Geçersiz soyad reddedilmeli")
    void shouldRejectInvalidProfileLastName(
            String lastName
    ) throws Exception {

        String json = """
                {
                    "firstName": "Zeynep",
                    "lastName": "%s"
                }
                """.formatted(lastName);

        updateProfile(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.lastName")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 50})
    @DisplayName("Ad ve soyad geçerli sınır değerlerini kabul etmeli")
    void shouldAcceptProfileBoundaryValues(
            int length
    ) throws Exception {

        String name = "A".repeat(length);

        String json = """
                {
                    "firstName": "%s",
                    "lastName": "%s"
                }
                """.formatted(name, name);

        updateProfile(generateToken(), json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value(name))
                .andExpect(jsonPath("$.lastName").value(name));
    }

    @Test
    @DisplayName("50 karakterden uzun ad reddedilmeli")
    void shouldRejectTooLongProfileName() throws Exception {

        String json = """
                {
                    "firstName": "%s",
                    "lastName": "Demir"
                }
                """.formatted("A".repeat(51));

        updateProfile(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists());
    }

    @Test
    @DisplayName("Eksik profil alanları reddedilmeli")
    void shouldRejectEmptyProfileRequest() throws Exception {

        updateProfile(generateToken(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.lastName")
                        .exists());
    }

    @Test
    @DisplayName("Bozuk profil JSON verisi reddedilmeli")
    void shouldRejectMalformedProfileJson() throws Exception {

        updateProfile(generateToken(), "{")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));
    }

    @Test
    @DisplayName("Geçersiz profil güncellemesi verileri korumalı")
    void shouldPreserveProfileAfterInvalidUpdate()
            throws Exception {

        updateProfile(generateToken(), "{}")
                .andExpect(status().isBadRequest());

        AppUser unchanged = reloadCurrentUser();

        assertThat(unchanged.getFirstName()).isEqualTo("Ayşe");
        assertThat(unchanged.getLastName()).isEqualTo("Yılmaz");
    }

    @Test
    @DisplayName("FR-13 Parola başarıyla değiştirilmeli")
    void shouldChangePasswordSuccessfully() throws Exception {

        changePassword(
                generateToken(),
                validPasswordRequest()
        )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    @DisplayName("Yeni parola BCrypt ile saklanmalı")
    void shouldStoreNewPasswordAsHash() throws Exception {

        String originalHash = user.getPasswordHash();

        changePassword(
                generateToken(),
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        AppUser updated = reloadCurrentUser();

        assertThat(updated.getPasswordHash())
                .isNotEqualTo(originalHash)
                .isNotEqualTo("YeniParola123");

        assertThat(passwordEncoder.matches(
                "YeniParola123",
                updated.getPasswordHash()
        )).isTrue();

        assertThat(passwordEncoder.matches(
                "Test1234",
                updated.getPasswordHash()
        )).isFalse();
    }

    @Test
    @DisplayName("Parola değişikliği parola sürümü oluşturmalı")
    void shouldGeneratePasswordVersion() throws Exception {

        assertThat(user.getPasswordVersion()).isNull();

        changePassword(
                generateToken(),
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        AppUser updated = reloadCurrentUser();

        assertThat(updated.getPasswordVersion()).isNotNull();
    }

    @Test
    @DisplayName("Yanlış mevcut parola reddedilmeli")
    void shouldRejectIncorrectCurrentPassword() throws Exception {

        String json = """
                {
                    "currentPassword": "Yanlis123",
                    "newPassword": "YeniParola123"
                }
                """;

        changePassword(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CURRENT_PASSWORD"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(PASSWORD_URL))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Başarısız parola değişikliği eski parolayı korumalı")
    void shouldPreservePasswordAfterFailure() throws Exception {

        String originalHash = user.getPasswordHash();

        String json = """
                {
                    "currentPassword": "Yanlis123",
                    "newPassword": "YeniParola123"
                }
                """;

        changePassword(generateToken(), json)
                .andExpect(status().isBadRequest());

        AppUser unchanged = reloadCurrentUser();

        assertThat(unchanged.getPasswordHash())
                .isEqualTo(originalHash);

        assertThat(unchanged.getPasswordVersion()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "12345678",
            "abcdefgh",
            "ABCDEFGH",
            "Test123",
            "test1234",
            "TEST1234",
            "TestTest"
    })
    @DisplayName("Geçersiz yeni parolalar reddedilmeli")
    void shouldRejectWeakNewPassword(
            String newPassword
    ) throws Exception {

        String json = """
                {
                    "currentPassword": "Test1234",
                    "newPassword": "%s"
                }
                """.formatted(newPassword);

        changePassword(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.newPassword")
                        .exists());
    }

    @Test
    @DisplayName("Mevcut parola tekrar kullanılamamalı")
    void shouldRejectSamePassword() throws Exception {

        String json = """
                {
                    "currentPassword": "Test1234",
                    "newPassword": "Test1234"
                }
                """;

        changePassword(generateToken(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword")
                        .exists());
    }

    @Test
    @DisplayName("Eksik parola alanları reddedilmeli")
    void shouldRejectMissingPasswordFields() throws Exception {

        changePassword(generateToken(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.currentPassword")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.newPassword")
                        .exists());
    }

    @Test
    @DisplayName("Parola değişince eski JWT reddedilmeli")
    void shouldInvalidateOldTokenAfterPasswordChange()
            throws Exception {

        String oldToken = generateToken();

        changePassword(
                oldToken,
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        reloadCurrentUser();

        getProfile(oldToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Parola değişince tüm eski oturumlar reddedilmeli")
    void shouldInvalidateAllPreviousTokens()
            throws Exception {

        String firstToken = generateToken();
        String secondToken = generateToken();
        String thirdToken = generateToken();

        assertThat(firstToken).isNotEqualTo(secondToken);
        assertThat(secondToken).isNotEqualTo(thirdToken);

        changePassword(
                firstToken,
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        reloadCurrentUser();

        getProfile(firstToken)
                .andExpect(status().isUnauthorized());

        getProfile(secondToken)
                .andExpect(status().isUnauthorized());

        getProfile(thirdToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Yeni parola sürümüyle üretilen JWT kabul edilmeli")
    void shouldAcceptNewTokenAfterPasswordChange()
            throws Exception {

        String oldToken = generateToken();

        changePassword(
                oldToken,
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        AppUser updated = reloadCurrentUser();

        String newToken = tokenService.generateToken(updated)
                .accessToken();

        getProfile(newToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));

        getProfile(oldToken)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Başarısız parola değişikliği JWT'yi korumalı")
    void shouldKeepTokenAfterFailedPasswordChange()
            throws Exception {

        String token = generateToken();

        String json = """
                {
                    "currentPassword": "Yanlis123",
                    "newPassword": "YeniParola123"
                }
                """;

        changePassword(token, json)
                .andExpect(status().isBadRequest());

        getProfile(token)
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Eski parola ile tekrar giriş yapılamamalı")
    void shouldRejectLoginWithOldPassword() throws Exception {

        changePassword(
                generateToken(),
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        reloadCurrentUser();

        mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "student@example.com",
                                    "password": "Test1234"
                                }
                                """)
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Yeni parola ile tekrar giriş yapılabilmeli")
    void shouldLoginWithNewPassword() throws Exception {

        changePassword(
                generateToken(),
                validPasswordRequest()
        ).andExpect(status().isNoContent());

        reloadCurrentUser();

        mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "student@example.com",
                                    "password": "YeniParola123"
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/users/me",
            "/api/users/me/password"
    })
    @DisplayName("Geçersiz JWT ile güncelleme yapılamamalı")
    void shouldRejectInvalidBearerForUpdate(
            String url
    ) throws Exception {

        mockMvc.perform(
                put(url)
                        .header("Authorization", "Bearer invalid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/users/me",
            "/api/users/me/password"
    })
    @DisplayName("Desteklenmeyen içerik türü reddedilmeli")
    void shouldRejectUnsupportedUpdateContentType(
            String url
    ) throws Exception {

        mockMvc.perform(
                put(url)
                        .header(
                                "Authorization",
                                "Bearer " + generateToken()
                        )
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("invalid")
        ).andExpect(status().isUnsupportedMediaType());
    }
}