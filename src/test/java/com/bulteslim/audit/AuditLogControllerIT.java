package com.bulteslim.audit;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
@DisplayName("Denetim kayıtları REST API entegrasyon testleri")
class AuditLogControllerIT {

    private static final String URL =
            "/api/admin/audit-logs";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository users;

    @Autowired
    private AuditLogService audit;

    @Autowired
    private AuditLogRepository logs;

    @Autowired
    private EntityManager manager;

    private AppUser admin;

    private AppUser staff;

    private AppUser student;

    @BeforeEach
    void setUp() {

        admin = createUser(Role.ADMIN);

        staff = createUser(Role.STAFF);

        student = createUser(Role.STUDENT);

        audit.logUserRegistration(student.getId());

        audit.logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );

        manager.flush();

        manager.clear();
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return users.saveAndFlush(user);
    }

    private String authorization(AppUser user) {

        return "Bearer " + tokenService
                .generateToken(user)
                .accessToken();
    }

    @Test
    @DisplayName("FR-83 Yönetici denetim kayıtlarını görüntüleyebilmeli")
    void shouldListAuditLogs() throws Exception {

        long total = logs.count();

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements")
                        .value(total))
                .andExpect(jsonPath("$.totalPages").isNumber())
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").isBoolean());
    }

    @Test
    @DisplayName("BR-94 Oturumsuz kullanıcı erişememeli")
    void shouldRejectAnonymous() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BR-94 Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer invalid.jwt.token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BR-94 Öğrenci erişememeli")
    void shouldRejectStudent() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(student)
                        )
        ).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("BR-94 Görevli erişememeli")
    void shouldRejectStaff() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
        ).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Kullanıcı parametreyle yönetici yetkisi elde edememeli")
    void shouldRejectForgedAdminParameter()
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(student)
                        )
                        .param(
                                "adminId",
                                admin.getId().toString()
                        )
                        .param("role", "ADMIN")
        ).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("İşlem yapan kullanıcı filtrelenebilmeli")
    void shouldFilterByActor() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param(
                                "actorId",
                                admin.getId().toString()
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.content[0].actorId")
                        .value(admin.getId()))
                .andExpect(jsonPath("$.content[0].action")
                        .value("USER_ROLE_CHANGED"));
    }

    @Test
    @DisplayName("BR-91 Denetim kaydı alanları doğru dönmeli")
    void shouldReturnAuditFields() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("action", "USER_ROLE_CHANGED")
                        .param("entityType", "USER")
                        .param(
                                "entityId",
                                student.getId().toString()
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .isNumber())
                .andExpect(jsonPath("$.content[0].actorId")
                        .value(admin.getId()))
                .andExpect(jsonPath("$.content[0].entityId")
                        .value(student.getId()))
                .andExpect(jsonPath("$.content[0].entityType")
                        .value("USER"))
                .andExpect(jsonPath("$.content[0].oldValue.role")
                        .value("STUDENT"))
                .andExpect(jsonPath("$.content[0].newValue.role")
                        .value("STAFF"))
                .andExpect(jsonPath("$.content[0].createdAt")
                        .isNotEmpty())
                .andExpect(jsonPath("$.content[0].description")
                        .isNotEmpty());
    }

    @Test
    @DisplayName("BR-92 Hassas kullanıcı bilgileri dönmemeli")
    void shouldProtectSensitiveFields() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("action", "USER_REGISTERED")
                        .param("entityType", "USER")
                        .param(
                                "entityId",
                                student.getId().toString()
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.content[0].newValue.role")
                        .value("STUDENT"))
                .andExpect(jsonPath("$.content[0].newValue.active")
                        .value(true))
                .andExpect(jsonPath(
                        "$.content[0].newValue.password"
                ).doesNotHaveJsonPath())
                .andExpect(jsonPath(
                        "$.content[0].newValue.passwordHash"
                ).doesNotHaveJsonPath())
                .andExpect(jsonPath(
                        "$.content[0].newValue.accessToken"
                ).doesNotHaveJsonPath())
                .andExpect(jsonPath(
                        "$.content[0].newValue.apiKey"
                ).doesNotHaveJsonPath())
                .andExpect(jsonPath(
                        "$.content[0].newValue.ownershipDescription"
                ).doesNotHaveJsonPath());
    }

    @Test
    @DisplayName("Birden fazla filtre birlikte uygulanmalı")
    void shouldCombineFilters() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param(
                                "actorId",
                                admin.getId().toString()
                        )
                        .param("action", "USER_ROLE_CHANGED")
                        .param("entityType", "user")
                        .param(
                                "entityId",
                                student.getId().toString()
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.content[0].entityType")
                        .value("USER"));
    }

    @Test
    @DisplayName("Eşleşmeyen filtreler boş sonuç döndürmeli")
    void shouldReturnEmptyResult() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param(
                                "actorId",
                                Long.toString(Long.MAX_VALUE)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements")
                        .value(0));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptPageSize(int size) throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("size", String.valueOf(size))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.page").value(0));
    }

    @ParameterizedTest
    @CsvSource({
        "-1,20",
        "-2,20",
        "0,0",
        "0,-1",
        "0,101",
        "0,102",
        "0,1000"
    })
    @DisplayName("Geçersiz sayfalama HTTP 400 döndürmeli")
    void shouldRejectInvalidPagination(
            int page,
            int size
    ) throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("page", String.valueOf(page))
                        .param("size", String.valueOf(size))
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "2147483648"
    })
    @DisplayName("Sayısal olmayan sayfa reddedilmeli")
    void shouldRejectMalformedPage(String page)
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("page", page)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "UNKNOWN",
        "INVALID",
        "123",
        "DELETE_USER"
    })
    @DisplayName("Geçersiz işlem türü reddedilmeli")
    void shouldRejectInvalidAction(String action)
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("action", action)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "UNKNOWN",
        "ADMIN",
        "INVALID",
        "123",
        "USERS"
    })
    @DisplayName("Geçersiz kayıt türü reddedilmeli")
    void shouldRejectInvalidEntityType(String type)
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("entityType", type)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "-1",
        "0",
        "abc",
        "1.5",
        "9223372036854775808"
    })
    @DisplayName("Geçersiz işlem yapan kimliği reddedilmeli")
    void shouldRejectInvalidActorId(String id)
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("actorId", id)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "-1",
        "0",
        "abc",
        "1.5",
        "9223372036854775808"
    })
    @DisplayName("Geçersiz kayıt kimliği reddedilmeli")
    void shouldRejectInvalidEntityId(String id)
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .param("entityId", id)
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-84 Yönetici API üzerinden kayıt ekleyememeli")
    void shouldPreventPost() throws Exception {

        long before = logs.count();

        mockMvc.perform(
                post(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(csrf())
        ).andExpect(status().isMethodNotAllowed());

        assertThat(logs.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("BR-93 Yönetici API üzerinden kayıt silememeli")
    void shouldPreventDelete() throws Exception {

        long before = logs.count();

        mockMvc.perform(
                delete(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .with(csrf())
        ).andExpect(status().isMethodNotAllowed());

        assertThat(logs.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("BR-93 Yönetici API üzerinden kayıt değiştirememeli")
    void shouldPreventPut() throws Exception {

        long before = logs.count();

        mockMvc.perform(
                put(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(csrf())
        ).andExpect(status().isMethodNotAllowed());

        assertThat(logs.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("BR-93 Kısmi güncelleme engellenmeli")
    void shouldPreventPatch() throws Exception {

        long before = logs.count();

        mockMvc.perform(
                patch(URL)
                        .header(
                                "Authorization",
                                authorization(admin)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(csrf())
        ).andExpect(status().isMethodNotAllowed());

        assertThat(logs.count()).isEqualTo(before);
    }
}