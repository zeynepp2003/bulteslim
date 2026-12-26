package com.bulteslim.auth;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
@DisplayName("Kullanıcı kayıt REST API entegrasyon testleri")
class AuthControllerIT {

    private static final String REGISTER_URL =
            "/api/auth/register";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private String validRequest() {

        return """
                {
                    "firstName": "Ayşe",
                    "lastName": "Yılmaz",
                    "email": "student@example.com",
                    "password": "Test1234"
                }
                """;
    }

    private ResultActions register(String json) throws Exception {

        return mockMvc.perform(
                post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    @Test
    @DisplayName("FR-01 Geçerli kayıt isteği 201 dönmeli")
    void shouldRegisterSuccessfully() throws Exception {

        register(validRequest())
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Ayşe"))
                .andExpect(jsonPath("$.lastName").value("Yılmaz"))
                .andExpect(jsonPath("$.email")
                        .value("student@example.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("Kayıt işlemi veritabanına yansımalı")
    void shouldPersistRegisteredUser() throws Exception {

        register(validRequest())
                .andExpect(status().isCreated());

        AppUser user = userRepository
                .findByEmail("student@example.com")
                .orElseThrow();

        assertThat(user.getFirstName()).isEqualTo("Ayşe");
        assertThat(user.getLastName()).isEqualTo("Yılmaz");
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    @DisplayName("FR-02 Mükerrer kayıt 409 dönmeli")
    void shouldRejectDuplicateEmail() throws Exception {

        register(validRequest())
                .andExpect(status().isCreated());

        register(validRequest())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(REGISTER_URL))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("Büyük harfli mükerrer e-posta reddedilmeli")
    void shouldRejectDuplicateNormalizedEmail() throws Exception {

        register(validRequest())
                .andExpect(status().isCreated());

        String duplicate = validRequest().replace(
                "student@example.com",
                "STUDENT@EXAMPLE.COM"
        );

        register(duplicate)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("NFR-11 Yanıtta parola bilgileri bulunmamalı")
    void shouldNotExposePassword() throws Exception {

        String response = register(validRequest())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password_hash").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(response).doesNotContain("Test1234");
    }

    @Test
    @DisplayName("E-posta küçük harfe dönüştürülmeli")
    void shouldNormalizeEmail() throws Exception {

        String request = validRequest().replace(
                "student@example.com",
                "  STUDENT@EXAMPLE.COM  "
        );

        register(request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email")
                        .value("student@example.com"));
    }

    @Test
    @DisplayName("Ad ve soyad boşlukları temizlenmeli")
    void shouldTrimNames() throws Exception {

        String request = validRequest()
                .replace("Ayşe", "  Ayşe  ")
                .replace("Yılmaz", "  Yılmaz  ");

        register(request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Ayşe"))
                .andExpect(jsonPath("$.lastName").value("Yılmaz"));
    }

    @Test
    @DisplayName("BR-01 Boş ad reddedilmeli")
    void shouldRejectBlankFirstName() throws Exception {

        String request = validRequest().replace("Ayşe", "   ");

        register(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists());

        assertThat(userRepository.existsByEmail(
                "student@example.com"
        )).isFalse();
    }

    @Test
    @DisplayName("BR-01 Boş soyad reddedilmeli")
    void shouldRejectBlankLastName() throws Exception {

        String request = validRequest().replace("Yılmaz", "");

        register(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.lastName")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 51})
    @DisplayName("BR-02 Geçersiz ad uzunluğu reddedilmeli")
    void shouldRejectInvalidFirstNameLength(int length)
            throws Exception {

        String request = validRequest().replace(
                "Ayşe",
                "A".repeat(length)
        );

        register(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 50})
    @DisplayName("BR-02 Geçerli sınır değerleri kabul edilmeli")
    void shouldAcceptValidFirstNameLength(int length)
            throws Exception {

        String request = validRequest().replace(
                "Ayşe",
                "A".repeat(length)
        );

        register(request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName")
                        .value("A".repeat(length)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "invalid",
        "student@",
        "@example.com",
        "student@@example.com",
        "student name@example.com",
        ""
    })
    @DisplayName("BR-03 Geçersiz e-posta 400 dönmeli")
    void shouldRejectInvalidEmail(String email) throws Exception {

        String request = validRequest().replace(
                "student@example.com",
                email
        );

        register(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email")
                        .exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Test123",
        "test1234",
        "TEST1234",
        "TestTest",
        "12345678",
        "",
        "   "
    })
    @DisplayName("BR-05 Geçersiz parola reddedilmeli")
    void shouldRejectInvalidPassword(String password)
            throws Exception {

        String request = validRequest().replace(
                "Test1234",
                password
        );

        register(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());

        assertThat(userRepository.existsByEmail(
                "student@example.com"
        )).isFalse();
    }

    @Test
    @DisplayName("Boş JSON nesnesi reddedilmeli")
    void shouldRejectEmptyJsonObject() throws Exception {

        register("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.lastName")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.email")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());
    }

    @Test
    @DisplayName("Bozuk JSON 400 dönmeli")
    void shouldRejectMalformedJson() throws Exception {

        register("{invalid-json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));
    }

    @Test
    @DisplayName("Boş istek gövdesi reddedilmeli")
    void shouldRejectEmptyRequestBody() throws Exception {

        register("")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));
    }

    @Test
    @DisplayName("Desteklenmeyen içerik türü 415 dönmeli")
    void shouldRejectUnsupportedContentType() throws Exception {

        mockMvc.perform(
                post(REGISTER_URL)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(validRequest())
        )
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code")
                        .value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    @DisplayName("FR-08 Korumalı istek 401 dönmeli")
    void shouldRejectUnauthenticatedRequest() throws Exception {

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Sağlık kontrolü erişilebilir olmalı")
    void shouldAllowHealthEndpoint() throws Exception {

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @DisplayName("NFR-09 Hata yanıtı teknik detay içermemeli")
    void shouldNotExposeTechnicalDetails() throws Exception {

        String response = register("{invalid-json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trace").doesNotExist())
                .andExpect(jsonPath("$.exception").doesNotExist())
                .andExpect(jsonPath("$.stackTrace").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(response)
                .doesNotContain("java.lang")
                .doesNotContain("org.springframework");
    }

    @Test
    @DisplayName("FR-03 Kullanıcı kendisine ADMIN rolü atayamamalı")
    void shouldPreventAdminRoleAssignment() throws Exception {

        String request = """
                {
                    "firstName": "Ayşe",
                    "lastName": "Yılmaz",
                    "email": "student@example.com",
                    "password": "Test1234",
                    "role": "ADMIN"
                }
                """;

        int responseStatus = register(request)
                .andReturn()
                .getResponse()
                .getStatus();

        assertThat(responseStatus).isIn(201, 400);

        if (responseStatus == 201) {

            AppUser user = userRepository
                    .findByEmail("student@example.com")
                    .orElseThrow();

            assertThat(user.getRole()).isEqualTo(Role.STUDENT);

        } else {

            assertThat(userRepository.existsByEmail(
                    "student@example.com"
            )).isFalse();
        }
    }
}