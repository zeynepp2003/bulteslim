package com.bulteslim.item;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("FR-22 İlan fotoğrafı veritabanı entegrasyon testleri")
class ItemPhotoRepositoryIT {

    @Autowired
    private ItemPhotoRepository photos;

    @Autowired
    private ItemRepository items;

    @Autowired
    private UserRepository users;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager manager;

    private Long ownerId;

    private Long categoryId;

    private Long locationId;

    private Long itemId;

    @BeforeEach
    void setUp() {

        String key = UUID.randomUUID().toString();

        ownerId = users.saveAndFlush(
                new AppUser(
                        "Zeynep",
                        "Demir",
                        key + "@example.com",
                        "test-password-hash"
                )
        ).getId();

        categoryId = jdbc.queryForObject(
                """
                INSERT INTO categories(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        locationId = jdbc.queryForObject(
                """
                INSERT INTO locations(name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                key
        );

        itemId = createItem(ItemType.LOST);
    }

    private Long createItem(ItemType type) {

        Item item = new Item(
                "Siyah cüzdan",
                "Kütüphane girişinde bulunan siyah cüzdan.",
                type,
                categoryId,
                locationId,
                ownerId,
                LocalDate.now(
                        ZoneId.of("Europe/Istanbul")
                )
        );

        return items.saveAndFlush(item).getId();
    }

    private String generateFileName(String extension) {

        return UUID.randomUUID() + "." + extension;
    }

    private String createPath(
            Long id,
            String fileName
    ) {

        return "items/" + id + "/" + fileName;
    }

    private ItemPhoto savePhoto(
            Long id,
            int slot,
            String extension,
            String contentType,
            long size
    ) {

        return photos.saveAndFlush(
                new ItemPhoto(
                        id,
                        slot,
                        generateFileName(extension),
                        contentType,
                        size
                )
        );
    }

    private ItemPhoto saveValidPhoto(int slot) {

        return savePhoto(
                itemId,
                slot,
                "jpg",
                "image/jpeg",
                1024L
        );
    }

    private void insertPhoto(
            Long id,
            Integer slot,
            String fileName,
            String filePath,
            String contentType,
            Long fileSize
    ) {

        jdbc.update(
                """
                INSERT INTO item_photos
                (
                    item_id,
                    photo_slot,
                    file_name,
                    file_path,
                    content_type,
                    file_size
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                id,
                slot,
                fileName,
                filePath,
                contentType,
                fileSize
        );
    }

    private void assertDatabaseError(
            Runnable operation,
            String expectedSqlState
    ) {

        DataIntegrityViolationException exception =
                assertThrows(
                        DataIntegrityViolationException.class,
                        operation::run
                );

        assertThat(exception.getMostSpecificCause())
                .isInstanceOf(SQLException.class);

        SQLException sqlException =
                (SQLException) exception.getMostSpecificCause();

        assertThat(sqlException.getSQLState())
                .isEqualTo(expectedSqlState);
    }

    @Test
    @DisplayName("Fotoğraf tablosu oluşturulmalı")
    void shouldCreatePhotoTable() {

        Boolean exists = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'public'
                    AND table_name = 'item_photos'
                    AND table_type = 'BASE TABLE'
                )
                """,
                Boolean.class
        );

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("BR-29 Fotoğrafsız ilan oluşturulabilmeli")
    void shouldAllowItemWithoutPhotos() {

        assertThat(photos.countByItemId(itemId))
                .isZero();

        assertThat(
                photos.findByItemIdOrderByPhotoSlotAsc(itemId)
        ).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/jpeg",
        "png, image/png",
        "webp, image/webp"
    })
    @DisplayName("BR-32 Desteklenen fotoğraf türleri kaydedilmeli")
    void shouldSaveSupportedPhotoFormats(
            String extension,
            String contentType
    ) {

        ItemPhoto saved = savePhoto(
                itemId,
                1,
                extension,
                contentType,
                2048L
        );

        manager.clear();

        ItemPhoto photo = photos.findById(saved.getId())
                .orElseThrow();

        assertThat(photo.getId()).isPositive();

        assertThat(photo.getItemId())
                .isEqualTo(itemId);

        assertThat(photo.getPhotoSlot()).isEqualTo(1);

        assertThat(photo.getFileName())
                .endsWith("." + extension);

        assertThat(photo.getFilePath())
                .isEqualTo(
                        createPath(itemId, photo.getFileName())
                );

        assertThat(photo.getContentType())
                .isEqualTo(contentType);

        assertThat(photo.getFileSize()).isEqualTo(2048L);

        assertThat(photo.getUploadedAt()).isNotNull();
    }

    @Test
    @DisplayName("Fotoğraf kimliği otomatik oluşturulmalı")
    void shouldGeneratePhotoIdAutomatically() {

        ItemPhoto first = saveValidPhoto(1);

        ItemPhoto second = saveValidPhoto(2);

        assertThat(first.getId()).isPositive();

        assertThat(second.getId()).isPositive();

        assertThat(first.getId())
                .isNotEqualTo(second.getId());
    }

    @Test
    @DisplayName("Yükleme zamanı otomatik oluşturulmalı")
    void shouldGenerateUploadTimeAutomatically() {

        ItemPhoto photo = saveValidPhoto(1);

        assertThat(photo.getUploadedAt()).isNotNull();

        manager.clear();

        ItemPhoto reloaded = photos.findById(photo.getId())
                .orElseThrow();

        assertThat(reloaded.getUploadedAt())
                .isEqualTo(photo.getUploadedAt());
    }

    @Test
    @DisplayName("Dosya yolu ilan kimliğiyle oluşturulmalı")
    void shouldGenerateCorrectFilePath() {

        ItemPhoto photo = saveValidPhoto(1);

        assertThat(photo.getFilePath())
                .isEqualTo(
                        "items/" + itemId
                                + "/" + photo.getFileName()
                );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("BR-30 Geçerli fotoğraf sıraları kabul edilmeli")
    void shouldAcceptValidSlots(int slot) {

        ItemPhoto photo = saveValidPhoto(slot);

        assertThat(photo.getPhotoSlot())
                .isEqualTo(slot);

        assertThat(
                photos.existsByItemIdAndPhotoSlot(
                        itemId,
                        slot
                )
        ).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 4, 5, 100})
    @DisplayName("BR-30 Geçersiz fotoğraf sıraları reddedilmeli")
    void shouldRejectInvalidSlots(int slot) {

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        slot,
                        name,
                        createPath(itemId, name),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    @DisplayName("BR-30 Geçerli fotoğraf sayıları desteklenmeli")
    void shouldAllowValidPhotoCounts(int count) {

        for (int slot = 1; slot <= count; slot++) {
            saveValidPhoto(slot);
        }

        assertThat(photos.countByItemId(itemId))
                .isEqualTo(count);

        assertThat(
                photos.findByItemIdOrderByPhotoSlotAsc(itemId)
        ).hasSize(count);
    }

    @Test
    @DisplayName("BR-30 Dördüncü fotoğraf reddedilmeli")
    void shouldRejectFourthPhoto() {

        saveValidPhoto(1);
        saveValidPhoto(2);
        saveValidPhoto(3);

        assertThat(photos.countByItemId(itemId))
                .isEqualTo(3);

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        4,
                        name,
                        createPath(itemId, name),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("BR-30 Aynı fotoğraf sırası tekrar kullanılamamalı")
    void shouldRejectDuplicateSlot(int slot) {

        saveValidPhoto(slot);

        String name = generateFileName("png");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        slot,
                        name,
                        createPath(itemId, name),
                        "image/png",
                        2048L
                ),
                "23505"
        );
    }

    @Test
    @DisplayName("Farklı ilanlar aynı fotoğraf sırasını kullanabilmeli")
    void shouldAllowSameSlotForDifferentItems() {

        Long otherItemId = createItem(ItemType.FOUND);

        saveValidPhoto(1);

        savePhoto(
                otherItemId,
                1,
                "png",
                "image/png",
                2048L
        );

        assertThat(photos.countByItemId(itemId))
                .isEqualTo(1);

        assertThat(photos.countByItemId(otherItemId))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Farklı ilanlar bağımsız üçer fotoğraf alabilmeli")
    void shouldAllowThreePhotosPerItem() {

        Long otherItemId = createItem(ItemType.FOUND);

        for (int slot = 1; slot <= 3; slot++) {

            saveValidPhoto(slot);

            savePhoto(
                    otherItemId,
                    slot,
                    "webp",
                    "image/webp",
                    4096L
            );
        }

        assertThat(photos.countByItemId(itemId))
                .isEqualTo(3);

        assertThat(photos.countByItemId(otherItemId))
                .isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(longs = {
        1L,
        2L,
        5242879L,
        5242880L
    })
    @DisplayName("BR-31 Geçerli dosya boyutları kabul edilmeli")
    void shouldAcceptValidFileSizes(long size) {

        ItemPhoto saved = savePhoto(
                itemId,
                1,
                "jpg",
                "image/jpeg",
                size
        );

        manager.clear();

        ItemPhoto photo = photos.findById(saved.getId())
                .orElseThrow();

        assertThat(photo.getFileSize())
                .isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(longs = {
        -1L,
        0L,
        5242881L,
        10485760L,
        Long.MAX_VALUE
    })
    @DisplayName("BR-31 Geçersiz dosya boyutları reddedilmeli")
    void shouldRejectInvalidFileSizes(long size) {

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(itemId, name),
                        "image/jpeg",
                        size
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "image/gif",
        "image/bmp",
        "image/svg+xml",
        "application/pdf",
        "text/plain",
        "application/octet-stream",
        "image/jpg",
        "IMAGE/JPEG",
        ""
    })
    @DisplayName("BR-32 Desteklenmeyen MIME türleri reddedilmeli")
    void shouldRejectUnsupportedContentTypes(String contentType) {

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(itemId, name),
                        contentType,
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/png",
        "jpg, image/webp",
        "png, image/jpeg",
        "png, image/webp",
        "webp, image/jpeg",
        "webp, image/png"
    })
    @DisplayName("BR-32 Uzantı ve MIME uyumsuzluğu reddedilmeli")
    void shouldRejectMismatchedExtension(
            String extension,
            String contentType
    ) {

        String name = generateFileName(extension);

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(itemId, name),
                        contentType,
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo.jpg",
        "resim.png",
        "123.jpg",
        "invalid-uuid.jpg",
        "photo.jpg.exe",
        "../photo.jpg",
        "folder/photo.jpg",
        "",
        "   "
    })
    @DisplayName("Sistem formatına uymayan dosya isimleri reddedilmeli")
    void shouldRejectInvalidFileNames(String name) {

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(itemId, name),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "gif",
        "exe",
        "pdf",
        "txt",
        "svg",
        "JPG",
        "jpeg"
    })
    @DisplayName("Standart depolama uzantıları dışındaki adlar reddedilmeli")
    void shouldRejectInvalidStorageExtensions(String extension) {

        String name = generateFileName(extension);

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(itemId, name),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "/tmp/photo.jpg",
        "../photo.jpg",
        "uploads/photo.jpg",
        "items/999/photo.jpg",
        "items/1/../../photo.jpg"
    })
    @DisplayName("Geçersiz dosya yolları reddedilmeli")
    void shouldRejectInvalidFilePaths(String path) {

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        path,
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Başka ilana ait dosya yolu kullanılamamalı")
    void shouldRejectPathBelongingToAnotherItem() {

        Long otherItemId = createItem(ItemType.FOUND);

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        name,
                        createPath(otherItemId, name),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Dosya adı ile dosya yolu uyumlu olmalı")
    void shouldRejectMismatchedFileNameAndPath() {

        String firstName = generateFileName("jpg");

        String secondName = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        1,
                        firstName,
                        createPath(itemId, secondName),
                        "image/jpeg",
                        1024L
                ),
                "23514"
        );
    }

    @Test
    @DisplayName("Mükerrer dosya yolu reddedilmeli")
    void shouldRejectDuplicateFilePath() {

        ItemPhoto first = saveValidPhoto(1);

        assertDatabaseError(
                () -> insertPhoto(
                        itemId,
                        2,
                        first.getFileName(),
                        first.getFilePath(),
                        first.getContentType(),
                        first.getFileSize()
                ),
                "23505"
        );
    }

    @Test
    @DisplayName("BR-89 Olmayan ilana fotoğraf eklenememeli")
    void shouldRejectMissingItem() {

        Long missingId = -1L;

        String name = generateFileName("jpg");

        assertDatabaseError(
                () -> insertPhoto(
                        missingId,
                        1,
                        name,
                        createPath(missingId, name),
                        "image/jpeg",
                        1024L
                ),
                "23503"
        );
    }

    @Test
    @DisplayName("Fotoğrafı bulunan ilan fiziksel olarak silinememeli")
    void shouldProtectReferencedItem() {

        saveValidPhoto(1);

        assertDatabaseError(
                () -> jdbc.update(
                        "DELETE FROM items WHERE id = ?",
                        itemId
                ),
                "23503"
        );
    }

    @Test
    @DisplayName("Fotoğraflar sıra numarasına göre getirilmeli")
    void shouldReturnPhotosOrderedBySlot() {

        saveValidPhoto(3);
        saveValidPhoto(1);
        saveValidPhoto(2);

        manager.clear();

        List<ItemPhoto> result =
                photos.findByItemIdOrderByPhotoSlotAsc(itemId);

        assertThat(result)
                .extracting(ItemPhoto::getPhotoSlot)
                .containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Fotoğraf listesi yalnızca ilgili ilana ait olmalı")
    void shouldReturnOnlyRequestedItemPhotos() {

        Long otherItemId = createItem(ItemType.FOUND);

        saveValidPhoto(1);

        savePhoto(
                otherItemId,
                1,
                "png",
                "image/png",
                1024L
        );

        manager.clear();

        List<ItemPhoto> result =
                photos.findByItemIdOrderByPhotoSlotAsc(itemId);

        assertThat(result).hasSize(1);

        assertThat(result)
                .extracting(ItemPhoto::getItemId)
                .containsOnly(itemId);
    }

    @Test
    @DisplayName("Dosya yoluyla fotoğraf bulunabilmeli")
    void shouldFindPhotoByFilePath() {

        ItemPhoto saved = saveValidPhoto(1);

        manager.clear();

        ItemPhoto found = photos.findByFilePath(
                saved.getFilePath()
        ).orElseThrow();

        assertThat(found.getId())
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("Olmayan dosya yolu boş sonuç dönmeli")
    void shouldReturnEmptyForMissingFilePath() {

        assertThat(
                photos.findByFilePath("items/0/missing.jpg")
        ).isEmpty();
    }

    @Test
    @DisplayName("Olmayan fotoğraf kimliği boş sonuç dönmeli")
    void shouldReturnEmptyForMissingPhotoId() {

        assertThat(photos.findById(-1L)).isEmpty();
    }

    @Test
    @DisplayName("Kullanılmayan fotoğraf sırası boş olmalı")
    void shouldReturnFalseForUnusedSlot() {

        saveValidPhoto(1);

        assertThat(
                photos.existsByItemIdAndPhotoSlot(itemId, 2)
        ).isFalse();

        assertThat(
                photos.existsByItemIdAndPhotoSlot(itemId, 3)
        ).isFalse();
    }
}