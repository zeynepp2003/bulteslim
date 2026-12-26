package com.bulteslim.admin;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.auth.TokenService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Yönetici REST API entegrasyon testleri")
class AdminControllerIT {

    private static final String USERS_URL =
            "/api/admin/users";

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private EntityManager entityManager;

    @Value("${app.jwt.issuer}")
    private String issuer;

    private AppUser admin;

    private AppUser student;

    private AppUser staff;

    @BeforeEach
    void setUp() {

        admin = createUser(
                "Zeynep",
                "Demir",
                "admin@example.com",
                Role.ADMIN
        );

        student = createUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                Role.STUDENT
        );

        staff = createUser(
                "Mehmet",
                "Kaya",
                "staff@example.com",
                Role.STAFF
        );

        entityManager.flush();
        entityManager.clear();
    }

    private AppUser createUser(
            String firstName,
            String lastName,
            String email,
            Role role
    ) {

        AppUser user = new AppUser(
                firstName,
                lastName,
                email,
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private String generateToken(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions listUsers(String token)
            throws Exception {

        return mockMvc.perform(
                get(USERS_URL)
                        .header("Authorization", "Bearer " + token)
        );
    }

    private ResultActions listUsers(
            String token,
            String page,
            String size
    ) throws Exception {

        return mockMvc.perform(
                get(USERS_URL)
                        .header("Authorization", "Bearer " + token)
                        .param("page", page)
                        .param("size", size)
        );
    }

    private String createExpiredToken() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(admin.getId().toString())
                .issuedAt(now.minusSeconds(7200))
                .expiresAt(now.minusSeconds(3600))
                .id(UUID.randomUUID().toString())
                .claim("role", "ADMIN")
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    @DisplayName("FR-14 Yönetici kullanıcıları listeleyebilmeli")
    void shouldListUsersAsAdmin() throws Exception {

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    @DisplayName("Varsayılan sayfalama bilgileri doğru olmalı")
    void shouldReturnDefaultPagination() throws Exception {

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("Yönetici bilgileri doğru dönmeli")
    void shouldReturnAdministratorInformation() throws Exception {

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id")
                        .value(admin.getId().intValue()))
                .andExpect(jsonPath("$.content[0].firstName")
                        .value("Zeynep"))
                .andExpect(jsonPath("$.content[0].lastName")
                        .value("Demir"))
                .andExpect(jsonPath("$.content[0].email")
                        .value("admin@example.com"))
                .andExpect(jsonPath("$.content[0].role")
                        .value("ADMIN"))
                .andExpect(jsonPath("$.content[0].active")
                        .value(true));
    }

    @Test
    @DisplayName("Tüm roller JSON yanıtında bulunmalı")
    void shouldReturnAllRoles() throws Exception {

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].role")
                        .value("ADMIN"))
                .andExpect(jsonPath("$.content[1].role")
                        .value("STUDENT"))
                .andExpect(jsonPath("$.content[2].role")
                        .value("STAFF"));
    }

    @Test
    @DisplayName("Kullanıcılar artan id sırasıyla dönmeli")
    void shouldReturnUsersOrderedById() throws Exception {

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id")
                        .value(admin.getId().intValue()))
                .andExpect(jsonPath("$.content[1].id")
                        .value(student.getId().intValue()))
                .andExpect(jsonPath("$.content[2].id")
                        .value(staff.getId().intValue()));
    }

    @Test
    @DisplayName("Pasif kullanıcılar listelenebilmeli")
    void shouldIncludeInactiveAccounts() throws Exception {

        student.deactivate();

        userRepository.saveAndFlush(student);
        entityManager.clear();

        listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[1].active")
                        .value(false))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    @DisplayName("Hassas kullanıcı alanları JSON içinde bulunmamalı")
    void shouldHideSensitiveInformation() throws Exception {

        String response = listUsers(generateToken(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].password")
                        .doesNotExist())
                .andExpect(jsonPath("$.content[*].passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$.content[*].passwordVersion")
                        .doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(response)
                .doesNotContain(HASH)
                .doesNotContain("accessToken")
                .doesNotContain("passwordHash")
                .doesNotContain("passwordVersion");
    }

    @Test
    @DisplayName("Tokensız erişim 401 dönmeli")
    void shouldRejectMissingToken() throws Exception {

        mockMvc.perform(get(USERS_URL))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yönetici olmayan roller 403 almalı")
    void shouldRejectNonAdminRoles(Role role) throws Exception {

        AppUser user = role == Role.STUDENT
                ? student
                : staff;

        listUsers(generateToken(user))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid",
            "invalid-token",
            "abc.def.ghi",
            "123456789"
    })
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidTokens(String token)
            throws Exception {

        listUsers(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Süresi dolmuş yönetici JWT'si reddedilmeli")
    void shouldRejectExpiredToken() throws Exception {

        listUsers(createExpiredToken())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Pasifleştirilen yönetici eski JWT ile erişememeli")
    void shouldRejectDeactivatedAdministrator()
            throws Exception {

        String token = generateToken(admin);

        admin.deactivate();

        userRepository.saveAndFlush(admin);
        entityManager.clear();

        listUsers(token)
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Yetkisi kaldırılan yönetici 403 almalı")
    void shouldRejectDemotedAdministrator() throws Exception {

        String token = generateToken(admin);

        admin.changeRole(Role.STUDENT);

        userRepository.saveAndFlush(admin);
        entityManager.clear();

        listUsers(token)
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Silinmiş yönetici hesabının JWT'si reddedilmeli")
    void shouldRejectDeletedAdministrator() throws Exception {

        String token = generateToken(admin);

        userRepository.deleteById(admin.getId());
        userRepository.flush();
        entityManager.clear();

        listUsers(token)
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 20, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptValidPageSizes(int size)
            throws Exception {

        listUsers(
                generateToken(admin),
                "0",
                String.valueOf(size)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath(
                        "$.content",
                        hasSize(Math.min(size, 3))
                ));
    }

    @ParameterizedTest
    @ValueSource(ints = {-100, -1, 0, 101, 1000})
    @DisplayName("Geçersiz sayfa boyutları 400 dönmeli")
    void shouldRejectInvalidPageSizes(int size)
            throws Exception {

        listUsers(
                generateToken(admin),
                "0",
                String.valueOf(size)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.path").value(USERS_URL));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10, -100})
    @DisplayName("Negatif sayfa numaraları reddedilmeli")
    void shouldRejectNegativePageNumbers(int page)
            throws Exception {

        listUsers(
                generateToken(admin),
                String.valueOf(page),
                "20"
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc",
            "1.5",
            "true",
            "2147483648"
    })
    @DisplayName("Sayısal olmayan veya taşan page reddedilmeli")
    void shouldRejectInvalidPageType(String page)
            throws Exception {

        listUsers(generateToken(admin), page, "20")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.fieldErrors.page")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc",
            "2.5",
            "false",
            "2147483648"
    })
    @DisplayName("Sayısal olmayan veya taşan size reddedilmeli")
    void shouldRejectInvalidSizeType(String size)
            throws Exception {

        listUsers(generateToken(admin), "0", size)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.fieldErrors.size")
                        .exists());
    }

    @Test
    @DisplayName("İlk sayfa doğru dönmeli")
    void shouldReturnFirstPage() throws Exception {

        listUsers(generateToken(admin), "0", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    @DisplayName("Son sayfa doğru dönmeli")
    void shouldReturnLastPage() throws Exception {

        listUsers(generateToken(admin), "1", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id")
                        .value(staff.getId().intValue()));
    }

    @Test
    @DisplayName("Son sayfa aşıldığında boş liste dönmeli")
    void shouldReturnEmptyPageBeyondLimit() throws Exception {

        listUsers(generateToken(admin), "100", "20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.page").value(100));
    }

    @Test
    @DisplayName("Listeleme veritabanı kayıtlarını değiştirmemeli")
    void shouldPreserveDatabaseRecords() throws Exception {

        long before = userRepository.count();

        listUsers(generateToken(admin))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();

        assertThat(userRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("Geçersiz parametre standart hata yanıtı üretmeli")
    void shouldReturnStandardErrorResponse() throws Exception {

        listUsers(generateToken(admin), "abc", "20")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(USERS_URL))
                .andExpect(jsonPath("$.fieldErrors.page")
                        .isNotEmpty());
    }
        private ResultActions patchUser(
            AppUser actor,
            Long targetId,
            String operation,
            String version,
            String body
    ) throws Exception {

        return mockMvc.perform(
                patch(USERS_URL + "/" + targetId + "/" + operation)
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + generateToken(actor)
                        )
                        .param("version", version)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        );
    }

    @Test
    @DisplayName("FR-15 Öğrenci görevli yapılabilmeli")
    void shouldPromoteStudentToStaff() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "role",
                "0",
                "{\"role\":\"STAFF\"}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STAFF"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        entityManager.clear();

        AppUser updated = userRepository.findById(student.getId())
                .orElseThrow();

        assertThat(updated.getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("FR-15 Görevli öğrenci yapılabilmeli")
    void shouldDemoteStaffToStudent() throws Exception {

        patchUser(
                admin,
                staff.getId(),
                "role",
                "0",
                "{\"role\":\"STUDENT\"}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    @DisplayName("FR-16 Hesap pasifleştirilebilmeli")
    void shouldDeactivateStudentAccount() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                "{\"active\":false}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(1));

        entityManager.clear();

        assertThat(userRepository.findById(student.getId())
                .orElseThrow().isActive()).isFalse();
    }

    @Test
    @DisplayName("FR-16 Hesap tekrar aktifleştirilebilmeli")
    void shouldReactivateStudentAccount() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                "{\"active\":false}"
        ).andExpect(status().isOk());

        patchUser(
                admin,
                student.getId(),
                "status",
                "1",
                "{\"active\":true}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(2));
    }

    @Test
    @DisplayName("FR-17 Yönetici kendi rolünü değiştirememeli")
    void shouldForbidOwnRoleChange() throws Exception {

        patchUser(
                admin,
                admin.getId(),
                "role",
                "0",
                "{\"role\":\"STUDENT\"}"
        ).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("FR-18 Yönetici kendisini pasifleştirememeli")
    void shouldForbidOwnDeactivation() throws Exception {

        patchUser(
                admin,
                admin.getId(),
                "status",
                "0",
                "{\"active\":false}"
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yönetici olmayanlar rol değiştirememeli")
    void shouldForbidRoleUpdateForNonAdmins(Role role)
            throws Exception {

        AppUser actor = role == Role.STUDENT
                ? student : staff;

        patchUser(
                actor,
                admin.getId(),
                "role",
                "0",
                "{\"role\":\"STAFF\"}"
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yönetici olmayanlar hesap durumu değiştirememeli")
    void shouldForbidStatusUpdateForNonAdmins(Role role)
            throws Exception {

        AppUser actor = role == Role.STUDENT
                ? student : staff;

        patchUser(
                actor,
                admin.getId(),
                "status",
                "0",
                "{\"active\":false}"
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"role\":\"ADMIN\"}",
            "{\"role\":null}",
            "{\"role\":\"UNKNOWN\"}",
            "{}"
    })
    @DisplayName("Geçersiz rol bilgileri reddedilmeli")
    void shouldRejectInvalidRoleBody(String body)
            throws Exception {

        patchUser(
                admin,
                student.getId(),
                "role",
                "0",
                body
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"active\":null}",
            "{}",
            "{\"active\":\"invalid\"}"
    })
    @DisplayName("Geçersiz hesap durumu reddedilmeli")
    void shouldRejectInvalidStatusBody(String body)
            throws Exception {

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                body
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Olmayan kullanıcının rolü değiştirilememeli")
    void shouldRejectMissingRoleTarget() throws Exception {

        patchUser(
                admin,
                Long.MAX_VALUE,
                "role",
                "0",
                "{\"role\":\"STAFF\"}"
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Olmayan hesabın durumu değiştirilememeli")
    void shouldRejectMissingStatusTarget() throws Exception {

        patchUser(
                admin,
                Long.MAX_VALUE,
                "status",
                "0",
                "{\"active\":false}"
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("BR-88 Eski sürümle rol değiştirilmemeli")
    void shouldRejectStaleRoleUpdate() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "role",
                "0",
                "{\"role\":\"STAFF\"}"
        ).andExpect(status().isOk());

        patchUser(
                admin,
                student.getId(),
                "role",
                "0",
                "{\"role\":\"STUDENT\"}"
        ).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("BR-88 Eski sürümle hesap değiştirilmemeli")
    void shouldRejectStaleStatusUpdate() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                "{\"active\":false}"
        ).andExpect(status().isOk());

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                "{\"active\":true}"
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-100", "abc"})
    @DisplayName("Geçersiz sürüm parametresi reddedilmeli")
    void shouldRejectInvalidVersionParameter(String version)
            throws Exception {

        patchUser(
                admin,
                student.getId(),
                "role",
                version,
                "{\"role\":\"STAFF\"}"
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Sürüm parametresi zorunlu olmalı")
    void shouldRequireVersionParameter() throws Exception {

        mockMvc.perform(
                patch(USERS_URL + "/" + student.getId() + "/role")
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + generateToken(admin)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"STAFF\"}")
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("JWT olmadan rol değiştirilememeli")
    void shouldRejectRoleUpdateWithoutToken() throws Exception {

        mockMvc.perform(
                patch(USERS_URL + "/" + student.getId() + "/role")
                        .with(csrf())
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"STAFF\"}")
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Aynı rol tekrar atanırsa sürüm artmamalı")
    void shouldPreserveVersionForUnchangedRole() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "role",
                "0",
                "{\"role\":\"STUDENT\"}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    @DisplayName("Aynı hesap durumunda sürüm artmamalı")
    void shouldPreserveVersionForUnchangedStatus() throws Exception {

        patchUser(
                admin,
                student.getId(),
                "status",
                "0",
                "{\"active\":true}"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(0));
    }
}