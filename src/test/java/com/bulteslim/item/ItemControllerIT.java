package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;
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
import org.springframework.jdbc.core.JdbcTemplate;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
@DisplayName("İlan oluşturma REST API entegrasyon testleri")
class ItemControllerIT {

    private static final String URL = "/api/items";

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AppUser student;

    private Long categoryId;

    private Long locationId;

    private LocalDate today;

    @BeforeEach
    void setUp() {

        student = createUser(Role.STUDENT);

        String key = UUID.randomUUID().toString();

        categoryId = jdbcTemplate.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        locationId = jdbcTemplate.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );
    }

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

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private String body(
            String title,
            String description,
            String type,
            Long category,
            Long location,
            LocalDate date
    ) {

        return """
                {
                    "title": "%s",
                    "description": "%s",
                    "itemType": "%s",
                    "categoryId": %d,
                    "locationId": %d,
                    "eventDate": "%s"
                }
                """.formatted(
                        title,
                        description,
                        type,
                        category,
                        location,
                        date
                );
    }

    private String validBody() {

        return body(
                "Siyah cüzdan",
                "Kütüphane girişinde kaybettim.",
                "LOST",
                categoryId,
                locationId,
                today
        );
    }

    private ResultActions create(
            AppUser user,
            String request
    ) throws Exception {

        return mockMvc.perform(
                post(URL)
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request)
        );
    }

    private long itemCount() {

        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM items WHERE owner_id = ?",
                Long.class,
                student.getId()
        );
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-19 FR-20 İlan oluşturulabilmeli")
    void shouldCreateItem(ItemType type) throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Kütüphane girişinde siyah cüzdan.",
                type.name(),
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.itemNumber").isString())
                .andExpect(jsonPath("$.itemType").value(type.name()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        assertThat(itemCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-21 İlan bilgileri doğru dönmeli")
    void shouldReturnCorrectItemDetails() throws Exception {

        create(student, validBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Siyah cüzdan"))
                .andExpect(jsonPath("$.description")
                        .value("Kütüphane girişinde kaybettim."))
                .andExpect(jsonPath("$.categoryId")
                        .value(categoryId.intValue()))
                .andExpect(jsonPath("$.locationId")
                        .value(locationId.intValue()))
                .andExpect(jsonPath("$.eventDate")
                        .value(today.toString()));
    }

    @Test
    @DisplayName("FR-23 İlan numaraları benzersiz olmalı")
    void shouldGenerateUniqueItemNumbers() throws Exception {

        create(student, validBody())
                .andExpect(status().isCreated());

        create(student, validBody())
                .andExpect(status().isCreated());

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(DISTINCT item_number)
                FROM items
                WHERE owner_id = ?
                """,
                Long.class,
                student.getId()
        );

        assertThat(count).isEqualTo(2L);
    }

    @Test
    @DisplayName("FR-24 İlan sahibi JWT üzerinden belirlenmeli")
    void shouldAssignAuthenticatedOwner() throws Exception {

        create(student, validBody())
                .andExpect(status().isCreated());

        Long ownerId = jdbcTemplate.queryForObject(
                """
                SELECT owner_id
                FROM items
                WHERE category_id = ?
                """,
                Long.class,
                categoryId
        );

        assertThat(ownerId).isEqualTo(student.getId());
    }

    @Test
    @DisplayName("İlan oluşturulurken hassas bilgiler dönmemeli")
    void shouldNotExposeSensitiveFields() throws Exception {

        create(student, validBody())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.ownerId").doesNotExist());
    }

    @Test
    @DisplayName("Başlık ve açıklama boşlukları temizlenmeli")
    void shouldTrimTitleAndDescription() throws Exception {

        String request = body(
                "   Siyah cüzdan   ",
                "   Kütüphanede kaybettim.   ",
                "LOST",
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title")
                        .value("Siyah cüzdan"))
                .andExpect(jsonPath("$.description")
                        .value("Kütüphanede kaybettim."));
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 100})
    @DisplayName("BR-20 Geçerli başlık sınırları kabul edilmeli")
    void shouldAcceptValidTitleLength(int length)
            throws Exception {

        String request = body(
                "a".repeat(length),
                "Geçerli açıklama",
                "LOST",
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 4, 101})
    @DisplayName("BR-20 Geçersiz başlık reddedilmeli")
    void shouldRejectInvalidTitleLength(int length)
            throws Exception {

        String request = body(
                "a".repeat(length),
                "Geçerli açıklama",
                "LOST",
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 1000})
    @DisplayName("BR-21 Geçerli açıklama sınırları kabul edilmeli")
    void shouldAcceptValidDescriptionLength(int length)
            throws Exception {

        String request = body(
                "Siyah cüzdan",
                "a".repeat(length),
                "FOUND",
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 9, 1001})
    @DisplayName("BR-21 Geçersiz açıklama reddedilmeli")
    void shouldRejectInvalidDescriptionLength(int length)
            throws Exception {

        String request = body(
                "Siyah cüzdan",
                "a".repeat(length),
                "FOUND",
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "INVALID", "OTHER"})
    @DisplayName("BR-22 Geçersiz ilan türü reddedilmeli")
    void shouldRejectInvalidItemType(String type)
            throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Geçerli açıklama",
                type,
                categoryId,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-33 Boş JSON reddedilmeli")
    void shouldRejectEmptyJson() throws Exception {

        create(student, "{}")
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @Test
    @DisplayName("Bozuk JSON reddedilmeli")
    void shouldRejectMalformedJson() throws Exception {

        create(student, "{invalid")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-34 Gelecek tarih reddedilmeli")
    void shouldRejectFutureDate() throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Geçerli açıklama",
                "LOST",
                categoryId,
                locationId,
                today.plusDays(1)
        );

        create(student, request)
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @Test
    @DisplayName("Geçmiş tarih kabul edilmeli")
    void shouldAcceptPastDate() throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Geçerli açıklama",
                "LOST",
                categoryId,
                locationId,
                today.minusDays(1)
        );

        create(student, request)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("BR-24 Pasif kategori reddedilmeli")
    void shouldRejectInactiveCategory() throws Exception {

        jdbcTemplate.update(
                "UPDATE categories SET is_active = false WHERE id = ?",
                categoryId
        );

        create(student, validBody())
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @Test
    @DisplayName("BR-25 Pasif konum reddedilmeli")
    void shouldRejectInactiveLocation() throws Exception {

        jdbcTemplate.update(
                "UPDATE locations SET is_active = false WHERE id = ?",
                locationId
        );

        create(student, validBody())
                .andExpect(status().isBadRequest());

        assertThat(itemCount()).isZero();
    }

    @Test
    @DisplayName("Olmayan kategori reddedilmeli")
    void shouldRejectMissingCategory() throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Geçerli açıklama",
                "LOST",
                Long.MAX_VALUE,
                locationId,
                today
        );

        create(student, request)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Olmayan konum reddedilmeli")
    void shouldRejectMissingLocation() throws Exception {

        String request = body(
                "Siyah cüzdan",
                "Geçerli açıklama",
                "LOST",
                categoryId,
                Long.MAX_VALUE,
                today
        );

        create(student, request)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("BR-18 Öğrenci olmayan ilan oluşturamamalı")
    void shouldRejectNonStudent(Role role) throws Exception {

        AppUser user = createUser(role);

        create(user, validBody())
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("JWT olmadan ilan oluşturulamamalı")
    void shouldRejectAnonymousRequest() throws Exception {

        mockMvc.perform(
                post(URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody())
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(
                post(URL)
                        .with(csrf())
                        .header("Authorization", "Bearer invalid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody())
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Desteklenmeyen içerik türü reddedilmeli")
    void shouldRejectUnsupportedMediaType() throws Exception {

        mockMvc.perform(
                post(URL)
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(validBody())
        ).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @DisplayName("FR-82 İlan oluşturma denetim kaydı oluşturmalı")
    void shouldCreateAuditLog() throws Exception {

        create(student, validBody())
                .andExpect(status().isCreated());

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs a
                JOIN items i ON a.entity_id = i.id
                WHERE a.actor_id = ?
                    AND a.entity_type = 'ITEM'
                    AND a.action = 'ITEM_CREATED'
                    AND i.owner_id = ?
                    AND a.new_value ->> 'itemType' = 'LOST'
                    AND a.new_value ->> 'status' = 'ACTIVE'
                """,
                Long.class,
                student.getId(),
                student.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("Başarısız ilanda denetim kaydı oluşmamalı")
    void shouldNotAuditInvalidItem() throws Exception {

        create(student, "{}")
                .andExpect(status().isBadRequest());

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE actor_id = ?
                    AND action = 'ITEM_CREATED'
                """,
                Long.class,
                student.getId()
        );

        assertThat(count).isZero();
    }
}