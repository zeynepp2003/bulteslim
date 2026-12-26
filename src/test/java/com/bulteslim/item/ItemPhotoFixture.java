package com.bulteslim.item;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
abstract class ItemPhotoFixture {

    @TempDir
    protected static Path storageRoot;

    @DynamicPropertySource
    static void configureStorage(
            DynamicPropertyRegistry registry
    ) {
        registry.add(
                "app.storage.root",
                () -> storageRoot.toString()
        );
    }

    @Autowired
    protected ItemPhotoService photoService;

    @Autowired
    protected ItemPhotoRepository photoRepository;

    @Autowired
    protected ItemRepository itemRepository;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected JdbcTemplate jdbc;

    protected AppUser student;

    protected AppUser otherStudent;

    protected AppUser staff;

    protected AppUser admin;

    protected Long categoryId;

    protected Long locationId;

    protected Item lost;

    protected Item found;

    @BeforeEach
    void preparePhotoData() {

        student = createUser(Role.STUDENT);

        otherStudent = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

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

        lost = createItem(ItemType.LOST);

        found = createItem(ItemType.FOUND);
    }

    protected AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Kaya",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Item createItem(ItemType type) {

        Item item = new Item(
                "Siyah cüzdan",
                "Kütüphane girişinde siyah cüzdan.",
                type,
                categoryId,
                locationId,
                student.getId(),
                LocalDate.now(
                        ZoneId.of("Europe/Istanbul")
                )
        );

        return itemRepository.saveAndFlush(item);
    }

    protected MockMultipartFile createPhoto(
            String extension,
            String contentType
    ) throws IOException {

        byte[] content;

        if ("webp".equals(extension)) {

            content = Base64.getDecoder().decode(
                    "UklGRhwAAABXRUJQVlA4TA8AAAAv"
                            + "AUAAAAcQ/Y/+ByKi/wEA"
            );

        } else {

            BufferedImage image = new BufferedImage(
                    10,
                    10,
                    BufferedImage.TYPE_INT_RGB
            );

            try (ByteArrayOutputStream output =
                         new ByteArrayOutputStream()) {

                String format = "jpeg".equals(extension)
                        ? "jpg"
                        : extension;

                if (!ImageIO.write(image, format, output)) {

                    throw new IOException(
                            "Test görüntüsü oluşturulamadı."
                    );
                }

                content = output.toByteArray();

            } finally {

                image.flush();
            }
        }

        return new MockMultipartFile(
                "file",
                "photo." + extension,
                contentType,
                content
        );
    }

    protected MockMultipartFile validPhoto()
            throws IOException {

        return createPhoto("jpg", "image/jpeg");
    }

    protected ItemPhotoResponse upload(Item item)
            throws IOException {

        return photoService.uploadPhoto(
                student.getId(),
                item.getId(),
                validPhoto()
        );
    }

    protected Path itemDirectory(Long itemId) {

        return storageRoot.resolve("items")
                .resolve(itemId.toString());
    }

    protected long physicalPhotoCount(Long itemId)
            throws IOException {

        Path directory = itemDirectory(itemId);

        if (!Files.exists(directory)) {
            return 0;
        }

        try (var files = Files.list(directory)) {

            return files.filter(Files::isRegularFile)
                    .count();
        }
    }

    protected void changeStatus(
            Item item,
            ItemStatus status
    ) {

        if (status == ItemStatus.REMOVED) {

            jdbc.update(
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

            jdbc.update(
                    """
                    UPDATE items
                    SET status = ?
                    WHERE id = ?
                    """,
                    status.name(),
                    item.getId()
            );
        }
    }

    @AfterEach
    void cleanPhotoData() {

        if (lost != null) {
            cleanItem(lost.getId());
        }

        if (found != null) {
            cleanItem(found.getId());
        }

        deleteUser(student);
        deleteUser(otherStudent);
        deleteUser(staff);
        deleteUser(admin);

        if (categoryId != null) {

            jdbc.update(
                    "DELETE FROM categories WHERE id = ?",
                    categoryId
            );
        }

        if (locationId != null) {

            jdbc.update(
                    "DELETE FROM locations WHERE id = ?",
                    locationId
            );
        }
    }

    private void cleanItem(Long id) {

        jdbc.update(
                "DELETE FROM item_photos WHERE item_id = ?",
                id
        );

        jdbc.update(
                "DELETE FROM items WHERE id = ?",
                id
        );
    }

    private void deleteUser(AppUser user) {

        if (user != null) {

            jdbc.update(
                    "DELETE FROM users WHERE id = ?",
                    user.getId()
            );
        }
    }
}