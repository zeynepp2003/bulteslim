package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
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

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("İlan sorgulama REST API entegrasyon testleri")
class ItemQueryControllerIT {

    private static final String URL = "/api/items";

    private static final String MY_URL = "/api/items/my";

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

    private Long otherCategoryId;

    private Long otherLocationId;

    private LocalDate today;

    private Item lost;

    private Item found;

    @BeforeEach
    void setUp() {

        student = createUser(Role.STUDENT);

        otherStudent = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

        admin = createUser(Role.ADMIN);

        categoryId = createCategory();

        otherCategoryId = createCategory();

        locationId = createLocation();

        otherLocationId = createLocation();

        today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );

        lost = itemRepository.saveAndFlush(
                new Item(
                        "Siyah cüzdan",
                        "Kütüphane girişinde kaybettim.",
                        ItemType.LOST,
                        categoryId,
                        locationId,
                        student.getId(),
                        today
                )
        );

        found = itemRepository.saveAndFlush(
                new Item(
                        "Mavi kalem",
                        "Yemekhane yakınında bulundu.",
                        ItemType.FOUND,
                        otherCategoryId,
                        otherLocationId,
                        otherStudent.getId(),
                        today.minusDays(1)
                )
        );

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

    private Long createCategory() {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );
    }

    private Long createLocation() {

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                UUID.randomUUID().toString()
        );
    }

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions request(
            AppUser user,
            String url
    ) throws Exception {

        return mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
        );
    }

    private ResultActions filter(
            String parameter,
            String value
    ) throws Exception {

        return mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param(parameter, value)
        );
    }

    private void changeStatus(Item item, ItemStatus newStatus) {

        if (newStatus == ItemStatus.REMOVED) {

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
                    newStatus.name(),
                    item.getId()
            );
        }

        entityManager.clear();
    }

    @Test
    @DisplayName("FR-25 İlanlar başarıyla listelenmeli")
    void shouldListItems() throws Exception {

        request(student, URL)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @DisplayName("BR-45 Varsayılan sayfalama doğru olmalı")
    void shouldReturnDefaultPagination() throws Exception {

        request(student, URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("BR-46 Eşit tarihte büyük ID önce gelmeli")
    void shouldReturnCorrectDefaultOrder() throws Exception {

        request(student, URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id")
                        .value(found.getId().intValue()))
                .andExpect(jsonPath("$.content[1].id")
                        .value(lost.getId().intValue()));
    }

    @Test
    @DisplayName("FR-26 İlan detayları görüntülenebilmeli")
    void shouldReturnItemDetails() throws Exception {

        request(student, URL + "/" + lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(lost.getId().intValue()))
                .andExpect(jsonPath("$.title")
                        .value("Siyah cüzdan"))
                .andExpect(jsonPath("$.itemType")
                        .value("LOST"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.itemNumber").isString())
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    @DisplayName("Başka öğrencinin aktif ilanı görüntülenebilmeli")
    void shouldViewOtherStudentsActiveItem() throws Exception {

        request(student, URL + "/" + found.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Mavi kalem"));
    }

    @Test
    @DisplayName("İlan detayında hassas bilgiler dönmemeli")
    void shouldNotExposeSensitiveInformation() throws Exception {

        request(student, URL + "/" + found.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.removedBy").doesNotExist())
                .andExpect(jsonPath("$.removalReason").doesNotExist());
    }

    @Test
    @DisplayName("Olmayan ilan 404 dönmeli")
    void shouldReturnNotFoundForMissingItem() throws Exception {

        request(student, URL + "/" + Long.MAX_VALUE)
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-100", "abc"})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(String id) throws Exception {

        request(student, URL + "/" + id)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-27 Kişisel ilanlar doğru dönmeli")
    void shouldReturnPersonalItems() throws Exception {

        request(student, MY_URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @Test
    @DisplayName("Kişisel listeler kullanıcılar arasında ayrılmalı")
    void shouldIsolatePersonalItems() throws Exception {

        request(otherStudent, MY_URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(found.getId().intValue()));
    }

    @Test
    @DisplayName("İlanı olmayan öğrenci boş liste almalı")
    void shouldReturnEmptyPersonalItems() throws Exception {

        AppUser newStudent = createUser(Role.STUDENT);

        request(newStudent, MY_URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci olmayan kişisel ilanlara erişememeli")
    void shouldRejectNonStudentPersonalList(Role role)
            throws Exception {

        AppUser actor = role == Role.ADMIN ? admin : staff;

        request(actor, MY_URL)
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "cüzdan",
            "CÜZDAN",
            "Cüzdan",
            "üzda",
            "  cüzdan  "
    })
    @DisplayName("FR-36 Başlık üzerinden arama yapılmalı")
    void shouldSearchByTitle(String keyword) throws Exception {

        filter("keyword", keyword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "kütüphane",
            "KÜTÜPHANE",
            "girişinde",
            "GİRİŞİNDE"
    })
    @DisplayName("FR-36 Açıklama üzerinden arama yapılmalı")
    void shouldSearchByDescription(String keyword)
            throws Exception {

        filter("keyword", keyword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "!"})
    @DisplayName("Özel karakterler bütün kayıtları döndürmemeli")
    void shouldTreatSpecialCharactersLiterally(String keyword)
            throws Exception {

        filter("keyword", keyword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    @DisplayName("Boş arama bütün erişilebilir ilanları döndürmeli")
    void shouldIgnoreBlankSearch(String keyword)
            throws Exception {

        filter("keyword", keyword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    @DisplayName("FR-37 Kategori filtresi çalışmalı")
    void shouldFilterByCategory() throws Exception {

        filter("categoryId", categoryId.toString())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @Test
    @DisplayName("FR-38 Konum filtresi çalışmalı")
    void shouldFilterByLocation() throws Exception {

        filter("locationId", otherLocationId.toString())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(found.getId().intValue()));
    }

    @Test
    @DisplayName("FR-39 Tarih aralığının iki sınırı dahil edilmeli")
    void shouldFilterByDateRange() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("startDate", today.minusDays(1).toString())
                        .param("endDate", today.toString())
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    @DisplayName("Eşit tarihler yalnızca ilgili günü döndürmeli")
    void shouldFilterBySingleDay() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("startDate", today.toString())
                        .param("endDate", today.toString())
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @Test
    @DisplayName("BR-43 Ters tarih aralığı 400 dönmeli")
    void shouldRejectReversedDateRange() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("startDate", today.toString())
                        .param("endDate", today.minusDays(1).toString())
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc",
            "2026-13-10",
            "26/12/2026"
    })
    @DisplayName("Geçersiz tarih formatı reddedilmeli")
    void shouldRejectInvalidDateFormat(String date)
            throws Exception {

        filter("startDate", date)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-40 İlan türü filtresi çalışmalı")
    void shouldFilterByType(ItemType type) throws Exception {

        filter("itemType", type.name())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].itemType")
                        .value(type.name()));
    }

    @Test
    @DisplayName("FR-41 İlan durumu filtresi çalışmalı")
    void shouldFilterByStatus() throws Exception {

        changeStatus(found, ItemStatus.RECEIVED);

        filter("status", "RECEIVED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(found.getId().intValue()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "INVALID", "OTHER"})
    @DisplayName("Geçersiz ilan türü reddedilmeli")
    void shouldRejectInvalidType(String type) throws Exception {

        filter("itemType", type)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "INVALID", "OTHER"})
    @DisplayName("Geçersiz ilan durumu reddedilmeli")
    void shouldRejectInvalidStatus(String itemStatus)
            throws Exception {

        filter("status", itemStatus)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-42 Çoklu filtreler birlikte çalışmalı")
    void shouldApplyMultipleFilters() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("keyword", "CÜZDAN")
                        .param("categoryId", categoryId.toString())
                        .param("locationId", locationId.toString())
                        .param("startDate", today.toString())
                        .param("endDate", today.toString())
                        .param("itemType", "LOST")
                        .param("status", "ACTIVE")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @Test
    @DisplayName("Uyuşmayan filtreler boş sonuç döndürmeli")
    void shouldReturnEmptyForConflictingFilters()
            throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("categoryId", categoryId.toString())
                        .param("locationId", otherLocationId.toString())
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("FR-43 Filtreler temizlendiğinde tüm ilanlar dönmeli")
    void shouldClearFilters() throws Exception {

        filter("keyword", "cüzdan")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        request(student, URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    @DisplayName("FR-44 Sonuç bulunamadığında boş sayfa dönmeli")
    void shouldReturnEmptySearchResult() throws Exception {

        filter("keyword", "televizyon")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "2", "20", "99", "100"})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptValidPageSizes(String size)
            throws Exception {

        filter("size", size)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size")
                        .value(Integer.parseInt(size)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "101", "1000", "abc"})
    @DisplayName("Geçersiz sayfa boyutları reddedilmeli")
    void shouldRejectInvalidPageSizes(String size)
            throws Exception {

        filter("size", size)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-100", "abc"})
    @DisplayName("Geçersiz sayfa numarası reddedilmeli")
    void shouldRejectInvalidPageNumbers(String page)
            throws Exception {

        filter("page", page)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("İkinci sayfa doğru ilanı döndürmeli")
    void shouldReturnSecondPage() throws Exception {

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("page", "1")
                        .param("size", "1")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("Son sayfa aşıldığında boş liste dönmeli")
    void shouldReturnEmptyPageBeyondLimit() throws Exception {

        filter("page", "100")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    @DisplayName("Geçersiz kategori kimliği reddedilmeli")
    void shouldRejectInvalidCategoryId(String id)
            throws Exception {

        filter("categoryId", id)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    @DisplayName("Geçersiz konum kimliği reddedilmeli")
    void shouldRejectInvalidLocationId(String id)
            throws Exception {

        filter("locationId", id)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/items",
            "/api/items/my",
            "/api/items/1"
    })
    @DisplayName("JWT olmadan ilanlara erişilememeli")
    void shouldRejectAnonymousRequests(String url)
            throws Exception {

        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/items",
            "/api/items/my",
            "/api/items/1"
    })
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

    @Test
    @DisplayName("Pasifleştirilmiş hesap ilanlara erişememeli")
    void shouldRejectDeactivatedStudent() throws Exception {

        String accessToken = token(student);

        student.deactivate();

        userRepository.saveAndFlush(student);

        entityManager.clear();

        mockMvc.perform(
                get(URL)
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {"RESERVED", "DELIVERED", "REMOVED"}
    )
    @DisplayName("BR-47 Gizli ilanlar genel listede bulunmamalı")
    void shouldHidePrivateItems(ItemStatus itemStatus)
            throws Exception {

        changeStatus(found, itemStatus);

        request(student, URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(lost.getId().intValue()));
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {"RESERVED", "DELIVERED", "REMOVED"}
    )
    @DisplayName("Başkasının gizli ilan detayına erişilememeli")
    void shouldRejectPrivateItemDetails(ItemStatus itemStatus)
            throws Exception {

        changeStatus(found, itemStatus);

        request(student, URL + "/" + found.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Filtreleme görünürlük kuralını aşamamalı")
    void shouldPreventVisibilityBypass() throws Exception {

        changeStatus(found, ItemStatus.RESERVED);

        filter("status", "RESERVED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @DisplayName("Arama gizli ilanı açığa çıkarmamalı")
    void shouldHideRemovedItemsDuringSearch() throws Exception {

        changeStatus(found, ItemStatus.REMOVED);

        filter("keyword", "kalem")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @DisplayName("İlan sahibi kapatılmış ilanını görebilmeli")
    void shouldAllowOwnerToViewClosedItem() throws Exception {

        changeStatus(lost, ItemStatus.CLOSED);

        request(student, URL + "/" + lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("Kapatılmış ilan diğer öğrenciden gizlenmeli")
    void shouldHideClosedItemFromOthers() throws Exception {

        changeStatus(lost, ItemStatus.CLOSED);

        request(otherStudent, URL + "/" + lost.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Kişisel listede kaldırılmış ilan gösterilmeli")
    void shouldReturnRemovedPersonalItem() throws Exception {

        changeStatus(lost, ItemStatus.REMOVED);

        request(student, MY_URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status")
                        .value("REMOVED"));
    }

    @Test
    @DisplayName("Görevli kaldırılmış ilanı inceleyebilmeli")
    void shouldAllowStaffToViewRemovedItem() throws Exception {

        changeStatus(found, ItemStatus.REMOVED);

        request(staff, URL + "/" + found.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMOVED"));
    }

    @Test
    @DisplayName("Yönetici gizli ilan detayına erişememeli")
    void shouldRestrictAdminPrivateAccess() throws Exception {

        changeStatus(found, ItemStatus.REMOVED);

        request(admin, URL + "/" + found.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Kişisel ilanlarda filtreleme çalışmalı")
    void shouldFilterPersonalItems() throws Exception {

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .param("keyword", "kalem")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }
}