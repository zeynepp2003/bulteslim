package com.bulteslim.reference;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.auth.TokenService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kategori ve konum REST API entegrasyon testleri")
class ReferenceControllerIT {

    private static final String CATEGORIES = "/api/categories";

    private static final String LOCATIONS = "/api/locations";

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private static final List<String> CATEGORY_NAMES = List.of(
            "Elektronik",
            "Kimlik ve Kartlar",
            "Anahtar",
            "Cüzdan",
            "Çanta",
            "Kitap ve Defter",
            "Giyim",
            "Takı ve Aksesuar",
            "Kırtasiye",
            "Diğer"
    );

    private static final List<String> LOCATION_NAMES = List.of(
            "Merkezi Kütüphane",
            "Mühendislik Fakültesi",
            "Eğitim Fakültesi",
            "Fen Edebiyat Fakültesi",
            "Merkezi Yemekhane",
            "Öğrenci Merkezi",
            "Spor Salonu",
            "Kampüs Girişi",
            "Otobüs Durakları",
            "Otopark",
            "Diğer"
    );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenService tokenService;

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private String generateToken(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions request(
            String url,
            Role role
    ) throws Exception {

        AppUser user = createUser(role);

        return mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                "Bearer " + generateToken(user)
                        )
        );
    }

    @Test
    @DisplayName("Başlangıç kategorilerinin tamamı bulunmalı")
    void shouldInsertInitialCategories() {

        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM categories",
                String.class
        );

        assertThat(names)
                .containsExactlyInAnyOrderElementsOf(CATEGORY_NAMES);
    }

    @Test
    @DisplayName("Başlangıç konumlarının tamamı bulunmalı")
    void shouldInsertInitialLocations() {

        List<String> names = jdbcTemplate.queryForList(
                "SELECT name FROM locations",
                String.class
        );

        assertThat(names)
                .containsExactlyInAnyOrderElementsOf(LOCATION_NAMES);
    }

    @Test
    @DisplayName("Başlangıç kategorileri aktif olmalı")
    void shouldActivateInitialCategories() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM categories
                WHERE is_active = TRUE
                """,
                Long.class
        );

        assertThat(count).isEqualTo(10L);
    }

    @Test
    @DisplayName("Başlangıç konumları aktif olmalı")
    void shouldActivateInitialLocations() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM locations
                WHERE is_active = TRUE
                """,
                Long.class
        );

        assertThat(count).isEqualTo(11L);
    }

    @Test
    @DisplayName("Başlangıç kategorilerinin açıklamaları bulunmalı")
    void shouldProvideCategoryDescriptions() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM categories
                WHERE description IS NULL
                    OR TRIM(description) = ''
                """,
                Long.class
        );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("Başlangıç konumlarının açıklamaları bulunmalı")
    void shouldProvideLocationDescriptions() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM locations
                WHERE description IS NULL
                    OR TRIM(description) = ''
                """,
                Long.class
        );

        assertThat(count).isZero();
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Tüm roller kategorileri listeleyebilmeli")
    void shouldListCategoriesForAllRoles(Role role)
            throws Exception {

        request(CATEGORIES, role)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].description").isString());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Tüm roller konumları listeleyebilmeli")
    void shouldListLocationsForAllRoles(Role role)
            throws Exception {

        request(LOCATIONS, role)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].name").isString())
                .andExpect(jsonPath("$[0].description").isString());
    }

    @ParameterizedTest
    @ValueSource(strings = {CATEGORIES, LOCATIONS})
    @DisplayName("JWT olmadan erişim reddedilmeli")
    void shouldRejectAnonymousRequests(String url)
            throws Exception {

        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {CATEGORIES, LOCATIONS})
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken(String url)
            throws Exception {

        mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {CATEGORIES, LOCATIONS})
    @DisplayName("Pasif kullanıcı erişememeli")
    void shouldRejectInactiveUser(String url)
            throws Exception {

        AppUser user = createUser(Role.STUDENT);

        String token = generateToken(user);

        user.deactivate();

        userRepository.saveAndFlush(user);

        mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("BR-24 Pasif kategori listelenmemeli")
    void shouldHideInactiveCategory() throws Exception {

        jdbcTemplate.update(
                """
                UPDATE categories
                SET is_active = FALSE
                WHERE name = ?
                """,
                "Elektronik"
        );

        request(CATEGORIES, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath(
                        "$[*].name",
                        not(hasItem("Elektronik"))
                ));
    }

    @Test
    @DisplayName("BR-25 Pasif konum listelenmemeli")
    void shouldHideInactiveLocation() throws Exception {

        jdbcTemplate.update(
                """
                UPDATE locations
                SET is_active = FALSE
                WHERE name = ?
                """,
                "Merkezi Kütüphane"
        );

        request(LOCATIONS, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath(
                        "$[*].name",
                        not(hasItem("Merkezi Kütüphane"))
                ));
    }

    @Test
    @DisplayName("Aktif kategori yoksa boş liste dönmeli")
    void shouldReturnEmptyCategoryList() throws Exception {

        jdbcTemplate.update(
                "UPDATE categories SET is_active = FALSE"
        );

        request(CATEGORIES, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("Aktif konum yoksa boş liste dönmeli")
    void shouldReturnEmptyLocationList() throws Exception {

        jdbcTemplate.update(
                "UPDATE locations SET is_active = FALSE"
        );

        request(LOCATIONS, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("Kategoriler isme göre sıralanmalı")
    void shouldOrderCategoriesByName() throws Exception {

        List<String> expected = jdbcTemplate.queryForList(
                """
                SELECT name
                FROM categories
                WHERE is_active = TRUE
                ORDER BY name ASC
                """,
                String.class
        );

        request(CATEGORIES, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[*].name",
                        contains(expected.toArray(String[]::new))
                ));
    }

    @Test
    @DisplayName("Konumlar isme göre sıralanmalı")
    void shouldOrderLocationsByName() throws Exception {

        List<String> expected = jdbcTemplate.queryForList(
                """
                SELECT name
                FROM locations
                WHERE is_active = TRUE
                ORDER BY name ASC
                """,
                String.class
        );

        request(LOCATIONS, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[*].name",
                        contains(expected.toArray(String[]::new))
                ));
    }

    @Test
    @DisplayName("Yeni aktif kategori API yanıtında bulunmalı")
    void shouldIncludeNewActiveCategory() throws Exception {

        jdbcTemplate.update(
                """
                INSERT INTO categories(name)
                VALUES (?)
                """,
                "Yeni Test Kategorisi"
        );

        request(CATEGORIES, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath(
                        "$[*].name",
                        hasItem("Yeni Test Kategorisi")
                ));
    }

    @Test
    @DisplayName("Yeni aktif konum API yanıtında bulunmalı")
    void shouldIncludeNewActiveLocation() throws Exception {

        jdbcTemplate.update(
                """
                INSERT INTO locations(name)
                VALUES (?)
                """,
                "Yeni Test Konumu"
        );

        request(LOCATIONS, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(12)))
                .andExpect(jsonPath(
                        "$[*].name",
                        hasItem("Yeni Test Konumu")
                ));
    }

    @ParameterizedTest
    @ValueSource(strings = {CATEGORIES, LOCATIONS})
    @DisplayName("Yanıtta yalnızca gerekli bilgiler bulunmalı")
    void shouldHideInternalFields(String url)
            throws Exception {

        request(url, Role.STUDENT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].active").doesNotExist())
                .andExpect(jsonPath("$[0].isActive").doesNotExist())
                .andExpect(jsonPath("$[0].createdAt").doesNotExist());
    }

    @Test
    @DisplayName("Listeleme kategori verilerini değiştirmemeli")
    void shouldNotModifyCategories() throws Exception {

        Long before = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories",
                Long.class
        );

        request(CATEGORIES, Role.STUDENT)
                .andExpect(status().isOk());

        Long after = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories",
                Long.class
        );

        assertThat(after).isEqualTo(before);
    }

    @Test
    @DisplayName("Listeleme konum verilerini değiştirmemeli")
    void shouldNotModifyLocations() throws Exception {

        Long before = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM locations",
                Long.class
        );

        request(LOCATIONS, Role.STUDENT)
                .andExpect(status().isOk());

        Long after = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM locations",
                Long.class
        );

        assertThat(after).isEqualTo(before);
    }
}