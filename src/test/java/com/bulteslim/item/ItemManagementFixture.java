package com.bulteslim.item;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditLogService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
abstract class ItemManagementFixture {

    protected static final String REASON =
            "İlan bilgileri kurallara uygun değildir.";

    protected static final String ORIGINAL_TITLE =
            "Siyah cüzdan";

    protected static final String UPDATED_TITLE =
            "Kırmızı çanta";

    @Autowired
    protected ItemService itemService;

    @Autowired
    protected ItemRepository itemRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @MockitoBean
    protected AuditLogService auditLogService;

    protected Long studentId;
    protected Long staffId;
    protected Long categoryId;
    protected Long locationId;
    protected Long itemId;

    protected long version;

    protected UpdateItemRequest updateRequest;

    protected enum Operation {
        UPDATE,
        CLOSE,
        OWNER_REMOVE,
        STAFF_REMOVE
    }

    @BeforeEach
    void prepareData() {

        studentId = createUser(Role.STUDENT);
        staffId = createUser(Role.STAFF);

        categoryId = jdbcTemplate.queryForObject(
                """
                INSERT INTO categories (name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                "Kategori-" + UUID.randomUUID()
        );

        locationId = jdbcTemplate.queryForObject(
                """
                INSERT INTO locations (name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                "Konum-" + UUID.randomUUID()
        );

        LocalDate today = LocalDate.now(
                ZoneId.of("Europe/Istanbul")
        );

        Item item = new Item(
                ORIGINAL_TITLE,
                "Kütüphane girişinde kayboldu.",
                ItemType.LOST,
                categoryId,
                locationId,
                studentId,
                today
        );

        Item saved = itemRepository.saveAndFlush(item);

        itemId = saved.getId();
        version = saved.getVersion();

        updateRequest = new UpdateItemRequest(
                UPDATED_TITLE,
                "Yemekhane girişinde kayboldu.",
                categoryId,
                locationId,
                today.minusDays(1)
        );
    }

    private Long createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user)
                .getId();
    }

    protected Item reloadItem() {

        return itemRepository.findById(itemId)
                .orElseThrow();
    }

    protected void executeOperation(Operation operation) {

        switch (operation) {

            case UPDATE -> itemService.updateItem(
                    studentId,
                    itemId,
                    version,
                    updateRequest
            );

            case CLOSE -> itemService.closeItem(
                    studentId,
                    itemId,
                    version
            );

            case OWNER_REMOVE -> itemService.removeOwnItem(
                    studentId,
                    itemId,
                    version
            );

            case STAFF_REMOVE -> itemService.removeItemByStaff(
                    staffId,
                    itemId,
                    version,
                    new RemoveItemRequest(REASON)
            );
        }
    }

    @AfterEach
    void cleanUp() {

        jdbcTemplate.update(
                "DELETE FROM items WHERE id = ?",
                itemId
        );

        jdbcTemplate.update(
                "DELETE FROM users WHERE id IN (?, ?)",
                studentId,
                staffId
        );

        jdbcTemplate.update(
                "DELETE FROM categories WHERE id = ?",
                categoryId
        );

        jdbcTemplate.update(
                "DELETE FROM locations WHERE id = ?",
                locationId
        );
    }
}