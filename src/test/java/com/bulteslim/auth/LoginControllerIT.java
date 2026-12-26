package com.bulteslim.auth;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kullanıcı giriş REST API entegrasyon testleri")
class LoginControllerIT {

    private static final String LOGIN_URL = "/api/auth/login";

    private static final String EMAIL = "student@example.com";

    private static final String PASSWORD = "Test1234";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private AppUser createUser() {

        AppUser user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                passwordEncoder.encode(PASSWORD)
        );

        return userRepository.saveAndFlush(user);
    }

    private String validRequest() {

        return """
                {
                    "email": "student@example.com",
                    "password": "Test1234"
                }
                """;
    }

    private ResultActions login(String json) throws Exception {

        return mockMvc.perform(
                post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    @Test
    @DisplayName("Geçerli giriş isteği 200 dönmeli")
    void shouldLoginSuccessfully() throws Exception {

        createUser();

        login(validRequest())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    @DisplayName("Giriş yanıtında doğru kullanıcı bilgileri dönmeli")
    void shouldReturnCorrectUserInformation() throws Exception {

        AppUser user = createUser();

        login(validRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id")
                        .value(user.getId().intValue()))
                .andExpect(jsonPath("$.user.firstName").value("Ayşe"))
                .andExpect(jsonPath("$.user.lastName").value("Yılmaz"))
                .andExpect(jsonPath("$.user.email").value(EMAIL))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andExpect(jsonPath("$.user.active").value(true));
    }

    @Test
    @DisplayName("Giriş yanıtında parola bilgileri bulunmamalı")
    void shouldNotExposePassword() throws Exception {

        createUser();

        login(validRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$.user.password_hash")
                        .doesNotExist());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Desteklenen bütün roller giriş yapabilmeli")
    void shouldAllowSupportedRoles(Role role) throws Exception {

        AppUser user = createUser();

        user.changeRole(role);
        userRepository.saveAndFlush(user);

        login(validRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role")
                        .value(role.name()))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    @DisplayName("Büyük harfli e-posta ile giriş yapılabilmeli")
    void shouldNormalizeEmail() throws Exception {

        createUser();

        String json = """
                {
                    "email": "STUDENT@EXAMPLE.COM",
                    "password": "Test1234"
                }
                """;

        login(json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(EMAIL));
    }

    @Test
    @DisplayName("E-posta başındaki ve sonundaki boşluklar temizlenmeli")
    void shouldTrimEmail() throws Exception {

        createUser();

        String json = """
                {
                    "email": "  student@example.com  ",
                    "password": "Test1234"
                }
                """;

        login(json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(EMAIL));
    }

    @Test
    @DisplayName("Kayıtlı olmayan kullanıcı 401 almalı")
    void shouldRejectUnknownUser() throws Exception {

        login(validRequest())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message")
                        .value("E-posta adresi veya parola hatalı."))
                .andExpect(jsonPath("$.path").value(LOGIN_URL))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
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
    @DisplayName("Hatalı parolalar 401 dönmeli")
    void shouldRejectIncorrectPassword(String password)
            throws Exception {

        createUser();

        String json = """
                {
                    "email": "student@example.com",
                    "password": "%s"
                }
                """.formatted(password);

        login(json)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message")
                        .value("E-posta adresi veya parola hatalı."))
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.user").doesNotExist());
    }

    @Test
    @DisplayName("Pasif kullanıcı giriş yapamamalı")
    void shouldRejectInactiveUser() throws Exception {

        AppUser user = createUser();

        user.deactivate();
        userRepository.saveAndFlush(user);

        login(validRequest())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message")
                        .value("E-posta adresi veya parola hatalı."))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    @DisplayName("Yeniden aktifleştirilen kullanıcı giriş yapabilmeli")
    void shouldAllowReactivatedUser() throws Exception {

        AppUser user = createUser();

        user.deactivate();
        userRepository.saveAndFlush(user);

        login(validRequest())
                .andExpect(status().isUnauthorized());

        user.activate();
        userRepository.saveAndFlush(user);

        login(validRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "invalid-email",
            "student@",
            "@example.com"
    })
    @DisplayName("Geçersiz e-posta adresleri 400 dönmeli")
    void shouldRejectInvalidEmail(String email) throws Exception {

        String json = """
                {
                    "email": "%s",
                    "password": "Test1234"
                }
                """.formatted(email);

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   "
    })
    @DisplayName("Boş parola reddedilmeli")
    void shouldRejectBlankPassword(String password)
            throws Exception {

        String json = """
                {
                    "email": "student@example.com",
                    "password": "%s"
                }
                """.formatted(password);

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());
    }

    @Test
    @DisplayName("Eksik e-posta alanı reddedilmeli")
    void shouldRejectMissingEmail() throws Exception {

        String json = """
                {
                    "password": "Test1234"
                }
                """;

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    @DisplayName("Eksik parola alanı reddedilmeli")
    void shouldRejectMissingPassword() throws Exception {

        String json = """
                {
                    "email": "student@example.com"
                }
                """;

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());
    }

    @Test
    @DisplayName("Null e-posta reddedilmeli")
    void shouldRejectNullEmail() throws Exception {

        String json = """
                {
                    "email": null,
                    "password": "Test1234"
                }
                """;

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    @DisplayName("Null parola reddedilmeli")
    void shouldRejectNullPassword() throws Exception {

        String json = """
                {
                    "email": "student@example.com",
                    "password": null
                }
                """;

        login(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());
    }

    @Test
    @DisplayName("Boş JSON nesnesi reddedilmeli")
    void shouldRejectEmptyJson() throws Exception {

        login("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());
    }

    @Test
    @DisplayName("Bozuk JSON isteği reddedilmeli")
    void shouldRejectMalformedJson() throws Exception {

        login("{invalid-json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_JSON"))
                .andExpect(jsonPath("$.path").value(LOGIN_URL));
    }

    @Test
    @DisplayName("Eksik istek gövdesi reddedilmeli")
    void shouldRejectMissingBody() throws Exception {

        mockMvc.perform(
                post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));
    }

    @Test
    @DisplayName("Desteklenmeyen içerik türü 415 dönmeli")
    void shouldRejectUnsupportedMediaType() throws Exception {

        mockMvc.perform(
                post(LOGIN_URL)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(validRequest())
        )
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code")
                        .value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    @DisplayName("Başarılı giriş yeni kullanıcı oluşturmamalı")
    void shouldNotCreateUserDuringLogin() throws Exception {

        createUser();

        long countBefore = userRepository.count();

        login(validRequest())
                .andExpect(status().isOk());

        assertThat(userRepository.count())
                .isEqualTo(countBefore);
    }

    @Test
    @DisplayName("Başarısız giriş veritabanına kayıt eklememeli")
    void shouldNotCreateUserAfterFailedLogin() throws Exception {

        long countBefore = userRepository.count();

        login(validRequest())
                .andExpect(status().isUnauthorized());

        assertThat(userRepository.count())
                .isEqualTo(countBefore);
    }

    @Test
    @DisplayName("Giriş endpointine anonim GET isteği reddedilmeli")
    void shouldRejectAnonymousGetRequest() throws Exception {

        mockMvc.perform(get(LOGIN_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Korumalı API adresine anonim erişim engellenmeli")
    void shouldRejectAnonymousProtectedRequest() throws Exception {

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Giriş işlemi HTTP oturumu oluşturmamalı")
    void shouldNotCreateHttpSession() throws Exception {

        createUser();

        var result = login(validRequest())
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getRequest().getSession(false))
                .isNull();
    }
}