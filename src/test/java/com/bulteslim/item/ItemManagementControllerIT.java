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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
@DisplayName("İlan yönetimi REST API entegrasyon testleri")
class ItemManagementControllerIT {

    private static final String URL = "/api/items";

    private static final String REASON =
            "İlan içeriği kullanım kurallarına uygun değildir.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private AppUser student;

    private AppUser otherStudent;

    private AppUser staff;

    private AppUser admin;

    private Long categoryId;

    private Long locationId;

    private LocalDate today;

    private Item lost;

    private Item found;

    private enum Operation {
        UPDATE,
        DELETE,
        CLOSE,
        REMOVE
    }

    @BeforeEach
    void setUp() {

        student = createUser(Role.STUDENT);

        otherStudent = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

        admin = createUser(Role.ADMIN);

        categoryId = jdbcTemplate.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );

        locationId = jdbcTemplate.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );

        today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );

        lost = createItem(ItemType.LOST);

        found = createItem(ItemType.FOUND);

        entityManager.clear();
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Item createItem(ItemType type) {

        return itemRepository.saveAndFlush(
                new Item(
                        "Siyah cüzdan",
                        "Kütüphane girişinde bulunan cüzdan.",
                        type,
                        categoryId,
                        locationId,
                        student.getId(),
                        today
                )
        );
    }

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private String updateBody(
            String title,
            String description,
            LocalDate date
    ) {

        return """
                {
                    "title": "%s",
                    "description": "%s",
                    "categoryId": %d,
                    "locationId": %d,
                    "eventDate": "%s"
                }
                """.formatted(
                        title,
                        description,
                        categoryId,
                        locationId,
                        date
                );
    }

    private String validUpdateBody() {

        return updateBody(
                "Kırmızı çanta",
                "Yemekhane girişinde kayboldu.",
                today.minusDays(1)
        );
    }

    private String removalBody(String reason) {

        return """
                {
                    "reason": "%s"
                }
                """.formatted(reason);
    }

    private MockHttpServletRequestBuilder buildRequest(
            Operation operation,
            Long itemId
    ) {

        String url = URL + "/" + itemId;

        return switch (operation) {

            case UPDATE -> put(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(validUpdateBody());

            case DELETE -> delete(url);

            case CLOSE -> patch(url + "/close");

            case REMOVE -> patch(url + "/remove")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(removalBody(REASON));
        };
    }

    private AppUser authorizedUser(Operation operation) {

        return operation == Operation.REMOVE
                ? staff : student;
    }

    private ResultActions perform(
            Operation operation,
            AppUser user,
            Long itemId,
            String version
    ) throws Exception {

        return mockMvc.perform(
                buildRequest(operation, itemId)
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
                        .param("version", version)
        );
    }

    private ResultActions update(String body)
            throws Exception {

        return mockMvc.perform(
                put(URL + "/" + lost.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        );
    }

    private ResultActions removeByStaff(String body)
            throws Exception {

        return mockMvc.perform(
                patch(URL + "/" + lost.getId() + "/remove")
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(staff)
                        )
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
        );
    }

    private Item reload(Item item) {

        entityManager.flush();
        entityManager.clear();

        return itemRepository.findById(item.getId())
                .orElseThrow();
    }

    private void changeStatus(Item item, ItemStatus status) {

        if (status == ItemStatus.REMOVED) {

            jdbcTemplate.update(
                    """
                    UPDATE items
                    SET status = 'REMOVED',
                        removed_by = owner_id,
                        removed_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """,
                    item.getId()
            );

        } else {

            jdbcTemplate.update(
                    "UPDATE items SET status = ? WHERE id = ?",
                    status.name(),
                    item.getId()
            );
        }

        entityManager.clear();
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-28 İlan başarıyla güncellenebilmeli")
    void shouldUpdateItem(ItemType type) throws Exception {

        Item item = type == ItemType.LOST ? lost : found;

        perform(
                Operation.UPDATE,
                student,
                item.getId(),
                "0"
        )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.title")
                        .value("Kırmızı çanta"))
                .andExpect(jsonPath("$.itemType")
                        .value(type.name()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(1));

        Item updated = reload(item);

        assertThat(updated.getTitle()).isEqualTo("Kırmızı çanta");

        assertThat(updated.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Güncellemede değiştirilemeyen alanlar korunmalı")
    void shouldPreserveImmutableFields() throws Exception {

        update(validUpdateBody())
                .andExpect(status().isOk());

        Item updated = reload(lost);

        assertThat(updated.getOwnerId()).isEqualTo(student.getId());

        assertThat(updated.getItemNumber())
                .isEqualTo(lost.getItemNumber());

        assertThat(updated.getItemType()).isEqualTo(ItemType.LOST);

        assertThat(updated.getCreatedAt())
                .isEqualTo(lost.getCreatedAt());
    }

    @Test
    @DisplayName("Güncelleme yanıtı hassas bilgi içermemeli")
    void shouldNotExposeSensitiveFields() throws Exception {

        update(validUpdateBody())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.removalReason").doesNotExist());
    }

    @Test
    @DisplayName("Güncellemede çevresel boşluklar temizlenmeli")
    void shouldTrimUpdatedFields() throws Exception {

        update(
                updateBody(
                        "   Kırmızı çanta   ",
                        "   Yeni açıklama bilgisi   ",
                        today
                )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Kırmızı çanta"))
                .andExpect(jsonPath("$.description")
                        .value("Yeni açıklama bilgisi"));
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 6, 99, 100})
    @DisplayName("Geçerli başlık uzunlukları kabul edilmeli")
    void shouldAcceptValidTitles(int length) throws Exception {

        update(
                updateBody(
                        "a".repeat(length),
                        "Geçerli açıklama bilgisi",
                        today
                )
        ).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 4, 101})
    @DisplayName("Geçersiz başlık uzunluğu reddedilmeli")
    void shouldRejectInvalidTitles(int length) throws Exception {

        update(
                updateBody(
                        "a".repeat(length),
                        "Geçerli açıklama bilgisi",
                        today
                )
        ).andExpect(status().isBadRequest());

        assertThat(reload(lost).getVersion()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 999, 1000})
    @DisplayName("Geçerli açıklama uzunluğu kabul edilmeli")
    void shouldAcceptValidDescriptions(int length)
            throws Exception {

        update(
                updateBody(
                        "Test ilanı",
                        "a".repeat(length),
                        today
                )
        ).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 9, 1001})
    @DisplayName("Geçersiz açıklama uzunluğu reddedilmeli")
    void shouldRejectInvalidDescriptions(int length)
            throws Exception {

        update(
                updateBody(
                        "Test ilanı",
                        "a".repeat(length),
                        today
                )
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Gelecek tarihli güncelleme reddedilmeli")
    void shouldRejectFutureDate() throws Exception {

        update(
                updateBody(
                        "Test ilanı",
                        "Geçerli açıklama bilgisi",
                        today.plusDays(1)
                )
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Boş güncelleme isteği reddedilmeli")
    void shouldRejectEmptyUpdateBody() throws Exception {

        update("{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Bozuk JSON reddedilmeli")
    void shouldRejectMalformedUpdateJson() throws Exception {

        update("{invalid")
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(
            value = Operation.class,
            names = {"UPDATE", "DELETE", "CLOSE"}
    )
    @DisplayName("FR-30 Başkasının ilanına müdahale engellenmeli")
    void shouldRejectOtherStudent(Operation operation)
            throws Exception {

        perform(
                operation,
                otherStudent,
                lost.getId(),
                "0"
        ).andExpect(status().isForbidden());

        Item unchanged = reload(lost);

        assertThat(unchanged.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertThat(unchanged.getVersion()).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Operation.class,
            names = {"UPDATE", "DELETE", "CLOSE"}
    )
    @DisplayName("Görevli öğrenci işlemlerini gerçekleştirememeli")
    void shouldRejectStaffForStudentOperations(
            Operation operation
    ) throws Exception {

        perform(
                operation,
                staff,
                lost.getId(),
                "0"
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Yönetici ilan yönetimi işlemlerini yapamamalı")
    void shouldRejectAdminOperations(Operation operation)
            throws Exception {

        perform(
                operation,
                admin,
                lost.getId(),
                "0"
        ).andExpect(status().isForbidden());

        assertThat(reload(lost).getVersion()).isZero();
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-29 İlan sahibi ilanı kaldırabilmeli")
    void shouldRemoveOwnItem(ItemType type) throws Exception {

        Item item = type == ItemType.LOST ? lost : found;

        perform(
                Operation.DELETE,
                student,
                item.getId(),
                "0"
        )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        Item removed = reload(item);

        assertThat(removed.getStatus())
                .isEqualTo(ItemStatus.REMOVED);

        assertThat(removed.getRemovedBy())
                .isEqualTo(student.getId());

        assertThat(removed.getRemovedAt()).isNotNull();

        assertThat(removed.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-41 Silinen ilan veritabanında korunmalı")
    void shouldPreserveRemovedItem() throws Exception {

        perform(
                Operation.DELETE,
                student,
                lost.getId(),
                "0"
        ).andExpect(status().isNoContent());

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM items
                WHERE id = ?
                    AND status = 'REMOVED'
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("Tekrar kaldırma işlemi reddedilmeli")
    void shouldRejectRepeatedRemoval() throws Exception {

        perform(
                Operation.DELETE,
                student,
                lost.getId(),
                "0"
        ).andExpect(status().isNoContent());

        perform(
                Operation.DELETE,
                student,
                lost.getId(),
                "1"
        ).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("FR-35 Kayıp ilanı kapatılabilmeli")
    void shouldCloseLostItem() throws Exception {

        perform(
                Operation.CLOSE,
                student,
                lost.getId(),
                "0"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.version").value(1));

        assertThat(reload(lost).getStatus())
                .isEqualTo(ItemStatus.CLOSED);
    }

    @Test
    @DisplayName("Bulunan eşya ilanı kapatılamamalı")
    void shouldRejectClosingFoundItem() throws Exception {

        perform(
                Operation.CLOSE,
                student,
                found.getId(),
                "0"
        ).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Kapatılan ilan tekrar kapatılamamalı")
    void shouldRejectRepeatedClosure() throws Exception {

        perform(
                Operation.CLOSE,
                student,
                lost.getId(),
                "0"
        ).andExpect(status().isOk());

        perform(
                Operation.CLOSE,
                student,
                lost.getId(),
                "1"
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RECEIVED",
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("Aktif olmayan ilan güncellenememeli")
    void shouldRejectInvalidUpdateStatus(ItemStatus status)
            throws Exception {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        perform(
                Operation.UPDATE,
                student,
                item.getId(),
                "0"
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RECEIVED",
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("Aktif olmayan ilan sahibi tarafından kaldırılamamalı")
    void shouldRejectInvalidDeleteStatus(ItemStatus status)
            throws Exception {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        perform(
                Operation.DELETE,
                student,
                item.getId(),
                "0"
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-31 Görevli aktif ilanı kaldırabilmeli")
    void shouldAllowStaffRemoval(ItemType type)
            throws Exception {

        Item item = type == ItemType.LOST ? lost : found;

        perform(
                Operation.REMOVE,
                staff,
                item.getId(),
                "0"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMOVED"))
                .andExpect(jsonPath("$.version").value(1));

        Item removed = reload(item);

        assertThat(removed.getRemovalReason())
                .isEqualTo(REASON);

        assertThat(removed.getRemovedBy())
                .isEqualTo(staff.getId());
    }

    @Test
    @DisplayName("Görevli teslim alınmış ilanı kaldırabilmeli")
    void shouldAllowStaffToRemoveReceivedItem()
            throws Exception {

        changeStatus(found, ItemStatus.RECEIVED);

        perform(
                Operation.REMOVE,
                staff,
                found.getId(),
                "0"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMOVED"));
    }

    @Test
    @DisplayName("Öğrenci görevli kaldırma API kullanamamalı")
    void shouldRejectStudentStaffRemoval() throws Exception {

        perform(
                Operation.REMOVE,
                student,
                lost.getId(),
                "0"
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                    "RESERVED",
                    "DELIVERED",
                    "CLOSED",
                    "REMOVED"
            }
    )
    @DisplayName("Görevli yasak durumdaki ilanı kaldıramamalı")
    void shouldRejectInvalidStaffRemovalStatus(
            ItemStatus status
    ) throws Exception {

        Item item = status == ItemStatus.CLOSED ? lost : found;

        changeStatus(item, status);

        perform(
                Operation.REMOVE,
                staff,
                item.getId(),
                "0"
        ).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 499, 500})
    @DisplayName("BR-39 Geçerli gerekçe sınırları kabul edilmeli")
    void shouldAcceptValidReasonLength(int length)
            throws Exception {

        removeByStaff(
                removalBody("a".repeat(length))
        ).andExpect(status().isOk());

        assertThat(reload(lost).getRemovalReason())
                .hasSize(length);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 9, 501, 1000})
    @DisplayName("BR-39 Geçersiz gerekçe uzunluğu reddedilmeli")
    void shouldRejectInvalidReasonLength(int length)
            throws Exception {

        removeByStaff(
                removalBody("a".repeat(length))
        ).andExpect(status().isBadRequest());

        assertThat(reload(lost).getStatus())
                .isEqualTo(ItemStatus.ACTIVE);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"reason\":null}",
            "{\"reason\":\"\"}",
            "{\"reason\":\"             \"}"
    })
    @DisplayName("Eksik veya boş gerekçe reddedilmeli")
    void shouldRejectMissingReason(String body)
            throws Exception {

        removeByStaff(body)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("JWT olmadan işlem gerçekleştirilememeli")
    void shouldRejectAnonymousRequests(Operation operation)
            throws Exception {

        mockMvc.perform(
                buildRequest(operation, lost.getId())
                        .with(csrf())
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken(Operation operation)
            throws Exception {

        mockMvc.perform(
                buildRequest(operation, lost.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer invalid-token"
                        )
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Pasif hesap işlem gerçekleştirememeli")
    void shouldRejectInactiveAccount(Operation operation)
            throws Exception {

        AppUser actor = authorizedUser(operation);

        String accessToken = token(actor);

        actor.deactivate();

        userRepository.saveAndFlush(actor);

        entityManager.clear();

        mockMvc.perform(
                buildRequest(operation, lost.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Olmayan ilan için 404 dönmeli")
    void shouldRejectMissingItem(Operation operation)
            throws Exception {

        perform(
                operation,
                authorizedUser(operation),
                Long.MAX_VALUE,
                "0"
        ).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Sıfır ilan kimliği reddedilmeli")
    void shouldRejectZeroItemId(Operation operation)
            throws Exception {

        perform(
                operation,
                authorizedUser(operation),
                0L,
                "0"
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Negatif sürüm reddedilmeli")
    void shouldRejectNegativeVersion(Operation operation)
            throws Exception {

        perform(
                operation,
                authorizedUser(operation),
                lost.getId(),
                "-1"
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Sayısal olmayan sürüm reddedilmeli")
    void shouldRejectNonNumericVersion(Operation operation)
            throws Exception {

        perform(
                operation,
                authorizedUser(operation),
                lost.getId(),
                "abc"
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Sürüm parametresi zorunlu olmalı")
    void shouldRejectMissingVersion(Operation operation)
            throws Exception {

        AppUser actor = authorizedUser(operation);

        mockMvc.perform(
                buildRequest(operation, lost.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(actor)
                        )
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("BR-88 Gelecekteki sürüm reddedilmeli")
    void shouldRejectFutureVersion(Operation operation)
            throws Exception {

        perform(
                operation,
                authorizedUser(operation),
                lost.getId(),
                "99"
        ).andExpect(status().isConflict());

        assertThat(reload(lost).getVersion()).isZero();
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("BR-88 Eski sürümle işlem yapılamamalı")
    void shouldRejectStaleVersion(Operation operation)
            throws Exception {

        update(validUpdateBody())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        perform(
                operation,
                authorizedUser(operation),
                lost.getId(),
                "0"
        ).andExpect(status().isConflict());

        Item current = reload(lost);

        assertThat(current.getVersion()).isEqualTo(1L);

        assertThat(current.getStatus()).isEqualTo(ItemStatus.ACTIVE);

        assertThat(current.getTitle()).isEqualTo("Kırmızı çanta");
    }

    @ParameterizedTest
    @EnumSource(
            value = Operation.class,
            names = {"UPDATE", "REMOVE"}
    )
    @DisplayName("Desteklenmeyen içerik türü reddedilmeli")
    void shouldRejectUnsupportedMediaType(Operation operation)
            throws Exception {

        AppUser actor = authorizedUser(operation);

        mockMvc.perform(
                buildRequest(operation, lost.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer " + token(actor)
                        )
                        .param("version", "0")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("invalid")
        ).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @DisplayName("Ardışık güncelleme ve kapatma çalışmalı")
    void shouldUpdateAndCloseSequentially() throws Exception {

        update(validUpdateBody())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        perform(
                Operation.CLOSE,
                student,
                lost.getId(),
                "1"
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.status").value("CLOSED"));

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = 'ITEM'
                    AND entity_id = ?
                """,
                Long.class,
                lost.getId()
        );

        assertThat(count).isEqualTo(2L);
    }
}