package com.bulteslim.delivery;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemType;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class ItemReceiptFixture {

    @Autowired
    protected ItemReceiptService receiptService;

    @Autowired
    protected ItemReceiptRepository receiptRepository;

    @Autowired
    protected ItemRepository itemRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JdbcTemplate jdbc;

    protected AppUser student;

    protected AppUser otherStudent;

    protected AppUser staff;

    protected AppUser otherStaff;

    protected AppUser admin;

    protected Long categoryId;

    protected Long locationId;

    protected Item found;

    protected Item lost;

    protected ItemReceiptRequest request;

    @BeforeEach
    protected void prepareReceiptData() {

        student = createUser(Role.STUDENT);

        otherStudent = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

        otherStaff = createUser(Role.STAFF);

        admin = createUser(Role.ADMIN);

        categoryId = jdbc.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                "Kategori-" + UUID.randomUUID()
        );

        locationId = jdbc.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                "Konum-" + UUID.randomUUID()
        );

        found = createItem(ItemType.FOUND);

        lost = createItem(ItemType.LOST);

        request = new ItemReceiptRequest(
                "Eşya birime teslim alındı."
        );
    }

    protected AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    protected Item createItem(ItemType type) {

        return itemRepository.saveAndFlush(
                new Item(
                        "Siyah cüzdan",
                        "Kütüphane girişinde siyah cüzdan.",
                        type,
                        categoryId,
                        locationId,
                        student.getId(),
                        LocalDate.now(
                                ZoneId.of("Europe/Istanbul")
                        )
                )
        );
    }

    protected ItemReceiptResponse receive() {

        return receiptService.receiveItem(
                staff.getId(),
                found.getId(),
                request
        );
    }

    protected long receiptAuditCount(Long itemId) {

        Long count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE action = 'ITEM_RECEIVED'
                    AND entity_type = 'ITEM'
                    AND entity_id = ?
                """,
                Long.class,
                itemId
        );

        return count == null ? 0L : count;
    }
        protected void cleanReceiptData() {

        jdbc.update(
                """
                DELETE FROM item_receipts
                WHERE item_id IN (?, ?)
                """,
                found.getId(),
                lost.getId()
        );

        jdbc.update(
                """
                DELETE FROM items
                WHERE id IN (?, ?)
                """,
                found.getId(),
                lost.getId()
        );

        jdbc.update(
                """
                DELETE FROM users
                WHERE id IN (?, ?, ?, ?, ?)
                """,
                student.getId(),
                otherStudent.getId(),
                staff.getId(),
                otherStaff.getId(),
                admin.getId()
        );

        jdbc.update(
                "DELETE FROM categories WHERE id = ?",
                categoryId
        );

        jdbc.update(
                "DELETE FROM locations WHERE id = ?",
                locationId
        );
    }
}