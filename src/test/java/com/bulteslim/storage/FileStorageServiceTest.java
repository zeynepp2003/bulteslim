package com.bulteslim.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("FR-22 Fotoğraf depolama birim testleri")
class FileStorageServiceTest {

    private static final Long ITEM_ID = 1L;

    private static final String FILE_NAME =
            "550e8400-e29b-41d4-a716-446655440000.jpg";

    @TempDir
    private Path tempDir;

    private Path root;

    private FileStorageProperties properties;

    private FileStorageService service;

    private ValidatedPhoto photo;

    @BeforeEach
    void setUp() {

        root = tempDir.resolve("uploads");

        properties = new FileStorageProperties();

        properties.setRoot(root);

        service = new FileStorageService(properties);

        photo = createPhoto(
                "jpg",
                "image/jpeg",
                1024
        );
    }

    private ValidatedPhoto createPhoto(
            String extension,
            String contentType,
            int size
    ) {

        byte[] content = new byte[size];

        for (int index = 0; index < size; index++) {
            content[index] = (byte) (index % 127);
        }

        return new ValidatedPhoto(
                extension,
                contentType,
                content
        );
    }

    private Path itemDirectory(Long itemId) {

        return root.resolve("items")
                .resolve(itemId.toString());
    }

    private Path storedPath(StoredPhoto stored) {

        return root.resolve(stored.filePath());
    }

    @Test
    @DisplayName("Varsayılan depolama dizini doğru olmalı")
    void shouldHaveDefaultStorageRoot() {

        FileStorageProperties defaults =
                new FileStorageProperties();

        assertThat(defaults.getRoot())
                .isEqualTo(Path.of("./uploads"));
    }

    @Test
    @DisplayName("Özel depolama dizini kullanılabilmeli")
    void shouldAcceptCustomStorageRoot() {

        assertThat(properties.getRoot())
                .isEqualTo(root);
    }

    @Test
    @DisplayName("Null depolama dizini reddedilmeli")
    void shouldRejectNullStorageRoot() {

        assertThatThrownBy(
                () -> properties.setRoot(null)
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Boş depolama dizini reddedilmeli")
    void shouldRejectEmptyStorageRoot() {

        assertThatThrownBy(
                () -> properties.setRoot(Path.of(""))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Fotoğraf fiziksel olarak kaydedilmeli")
    void shouldStorePhoto() throws IOException {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        Path file = storedPath(stored);

        assertThat(file).exists();

        assertThat(file).isRegularFile();

        assertThat(Files.readAllBytes(file))
                .isEqualTo(photo.content());
    }

    @Test
    @DisplayName("Depolama klasörleri otomatik oluşturulmalı")
    void shouldCreateDirectoriesAutomatically() {

        assertThat(root).doesNotExist();

        service.store(ITEM_ID, photo);

        assertThat(root).isDirectory();

        assertThat(root.resolve("items"))
                .isDirectory();

        assertThat(itemDirectory(ITEM_ID))
                .isDirectory();
    }

    @Test
    @DisplayName("Mevcut klasör yeniden kullanılabilmeli")
    void shouldReuseExistingDirectory() throws IOException {

        Files.createDirectories(itemDirectory(ITEM_ID));

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        assertThat(storedPath(stored))
                .isRegularFile();
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/jpeg",
        "png, image/png",
        "webp, image/webp"
    })
    @DisplayName("Desteklenen fotoğraf formatları saklanabilmeli")
    void shouldStoreSupportedFormats(
            String extension,
            String contentType
    ) {

        ValidatedPhoto input = createPhoto(
                extension,
                contentType,
                2048
        );

        StoredPhoto stored = service.store(
                ITEM_ID,
                input
        );

        assertThat(stored.fileName())
                .endsWith("." + extension);

        assertThat(stored.contentType())
                .isEqualTo(contentType);

        assertThat(stored.fileSize())
                .isEqualTo(2048L);

        assertThat(storedPath(stored))
                .isRegularFile();
    }

    @Test
    @DisplayName("Dosya adı UUID formatında oluşturulmalı")
    void shouldGenerateUuidFileName() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        String name = stored.fileName();

        String uuid = name.substring(
                0,
                name.lastIndexOf('.')
        );

        assertThat(UUID.fromString(uuid).toString())
                .isEqualTo(uuid);

        assertThat(name).endsWith(".jpg");
    }

    @Test
    @DisplayName("Dosya yolu veritabanı formatıyla uyumlu olmalı")
    void shouldGenerateCorrectRelativePath() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        assertThat(stored.filePath())
                .isEqualTo(
                        "items/1/" + stored.fileName()
                );
    }

    @Test
    @DisplayName("Aynı içerik farklı dosya isimleriyle saklanmalı")
    void shouldGenerateUniqueFileNames() {

        StoredPhoto first = service.store(
                ITEM_ID,
                photo
        );

        StoredPhoto second = service.store(
                ITEM_ID,
                photo
        );

        assertThat(first.fileName())
                .isNotEqualTo(second.fileName());

        assertThat(first.filePath())
                .isNotEqualTo(second.filePath());

        assertThat(storedPath(first)).exists();

        assertThat(storedPath(second)).exists();
    }

    @Test
    @DisplayName("Yeni dosya önceki dosyanın içeriğini değiştirmemeli")
    void shouldPreserveExistingFileContent() throws IOException {

        StoredPhoto first = service.store(
                ITEM_ID,
                photo
        );

        byte[] original = Files.readAllBytes(
                storedPath(first)
        );

        service.store(
                ITEM_ID,
                createPhoto("jpg", "image/jpeg", 4096)
        );

        assertThat(Files.readAllBytes(storedPath(first)))
                .isEqualTo(original);
    }

    @Test
    @DisplayName("Farklı ilanların klasörleri ayrı olmalı")
    void shouldSeparateItemDirectories() {

        StoredPhoto first = service.store(1L, photo);

        StoredPhoto second = service.store(2L, photo);

        assertThat(storedPath(first).getParent())
                .isEqualTo(itemDirectory(1L));

        assertThat(storedPath(second).getParent())
                .isEqualTo(itemDirectory(2L));

        assertThat(storedPath(first).getParent())
                .isNotEqualTo(storedPath(second).getParent());
    }

    @ParameterizedTest
    @ValueSource(ints = {
        1,
        2,
        5242879,
        5242880
    })
    @DisplayName("BR-31 Geçerli dosya boyutları saklanabilmeli")
    void shouldStoreValidFileSizes(int size)
            throws IOException {

        ValidatedPhoto input = createPhoto(
                "png",
                "image/png",
                size
        );

        StoredPhoto stored = service.store(
                ITEM_ID,
                input
        );

        assertThat(stored.fileSize())
                .isEqualTo(size);

        assertThat(Files.size(storedPath(stored)))
                .isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5242881})
    @DisplayName("BR-31 Geçersiz dosya boyutları saklanmamalı")
    void shouldRejectInvalidFileSizes(int size) {

        ValidatedPhoto input = createPhoto(
                "jpg",
                "image/jpeg",
                size
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, input)
        ).isInstanceOf(FileStorageException.class);

        assertThat(root).doesNotExist();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimliğiyle kayıt yapılamamalı")
    void shouldRejectInvalidItemIdOnStore(Long itemId) {

        assertThatThrownBy(
                () -> service.store(itemId, photo)
        ).isInstanceOf(FileStorageException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Geçersiz ilan kimliğiyle okuma yapılamamalı")
    void shouldRejectInvalidItemIdOnRead(Long itemId) {

        assertThatThrownBy(
                () -> service.read(itemId, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Geçersiz ilan kimliğiyle silme yapılamamalı")
    void shouldRejectInvalidItemIdOnDelete(Long itemId) {

        assertThatThrownBy(
                () -> service.delete(itemId, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Null fotoğraf kaydedilememeli")
    void shouldRejectNullPhoto() {

        assertThatThrownBy(
                () -> service.store(ITEM_ID, null)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Null dosya uzantısı reddedilmeli")
    void shouldRejectNullExtension() {

        ValidatedPhoto input = createPhoto(
                null,
                "image/jpeg",
                10
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, input)
        ).isInstanceOf(FileStorageException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "gif",
        "bmp",
        "pdf",
        "svg",
        "exe",
        "txt",
        "jpeg",
        "JPG",
        "",
        "../jpg"
    })
    @DisplayName("Desteklenmeyen depolama uzantıları reddedilmeli")
    void shouldRejectUnsupportedExtensions(String extension) {

        ValidatedPhoto input = createPhoto(
                extension,
                "image/jpeg",
                128
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, input)
        ).isInstanceOf(FileStorageException.class);

        assertThat(root).doesNotExist();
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
    @DisplayName("MIME ve depolama uzantısı uyumsuzluğu reddedilmeli")
    void shouldRejectMismatchedContentType(
            String extension,
            String type
    ) {

        ValidatedPhoto input = createPhoto(
                extension,
                type,
                128
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, input)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Kaydedilen fotoğraf okunabilmeli")
    void shouldReadStoredPhoto() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        byte[] result = service.read(
                ITEM_ID,
                stored.fileName()
        );

        assertThat(result).isEqualTo(photo.content());
    }

    @Test
    @DisplayName("Okunan dizinin değişmesi dosyayı etkilememeli")
    void shouldProtectStoredContent() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        byte[] result = service.read(
                ITEM_ID,
                stored.fileName()
        );

        result[0] = 99;

        assertThat(
                service.read(ITEM_ID, stored.fileName())
        ).isEqualTo(photo.content());
    }

    @Test
    @DisplayName("Olmayan fotoğraf okunamamalı")
    void shouldRejectMissingPhoto() {

        assertThatThrownBy(
                () -> service.read(ITEM_ID, FILE_NAME)
        )
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("bulunamadı");
    }

    @Test
    @DisplayName("Başka ilan klasöründeki fotoğraf okunamamalı")
    void shouldNotReadPhotoFromAnotherItem() {

        StoredPhoto stored = service.store(1L, photo);

        assertThatThrownBy(
                () -> service.read(2L, stored.fileName())
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Boş fiziksel dosya okunamamalı")
    void shouldRejectEmptyStoredFile() throws IOException {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        Files.write(storedPath(stored), new byte[0]);

        assertThatThrownBy(
                () -> service.read(
                        ITEM_ID,
                        stored.fileName()
                )
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Sınırı aşan fiziksel dosya okunamamalı")
    void shouldRejectOversizedStoredFile() throws IOException {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        Files.write(
                storedPath(stored),
                new byte[5242881]
        );

        assertThatThrownBy(
                () -> service.read(
                        ITEM_ID,
                        stored.fileName()
                )
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Kaydedilen fotoğraf silinebilmeli")
    void shouldDeleteStoredPhoto() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        boolean deleted = service.delete(
                ITEM_ID,
                stored.fileName()
        );

        assertThat(deleted).isTrue();

        assertThat(storedPath(stored)).doesNotExist();
    }

    @Test
    @DisplayName("Olmayan dosyanın silinmesi false dönmeli")
    void shouldReturnFalseForMissingPhoto() {

        assertThat(
                service.delete(ITEM_ID, FILE_NAME)
        ).isFalse();
    }

    @Test
    @DisplayName("Fotoğrafın ikinci kez silinmesi hata oluşturmamalı")
    void shouldSupportRepeatedDeletion() {

        StoredPhoto stored = service.store(
                ITEM_ID,
                photo
        );

        assertThat(
                service.delete(ITEM_ID, stored.fileName())
        ).isTrue();

        assertThat(
                service.delete(ITEM_ID, stored.fileName())
        ).isFalse();
    }

    @Test
    @DisplayName("Bir fotoğrafın silinmesi diğerini etkilememeli")
    void shouldPreserveOtherPhotosAfterDeletion() {

        StoredPhoto first = service.store(
                ITEM_ID,
                photo
        );

        StoredPhoto second = service.store(
                ITEM_ID,
                photo
        );

        service.delete(ITEM_ID, first.fileName());

        assertThat(storedPath(first)).doesNotExist();

        assertThat(storedPath(second)).exists();

        assertThat(
                service.read(ITEM_ID, second.fileName())
        ).isEqualTo(photo.content());
    }

    @Test
    @DisplayName("Başka ilanın fotoğrafı silinememeli")
    void shouldNotDeletePhotoFromAnotherItem() {

        StoredPhoto stored = service.store(1L, photo);

        assertThat(
                service.delete(2L, stored.fileName())
        ).isFalse();

        assertThat(storedPath(stored)).exists();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "photo.jpg",
        "../photo.jpg",
        "../../photo.png",
        "/tmp/photo.jpg",
        "folder/photo.jpg",
        "folder\\photo.jpg",
        "photo.exe",
        "photo.jpg.exe",
        "550e8400-e29b-41d4-a716-446655440000.gif",
        "550e8400-e29b-41d4-a716-446655440000.JPG"
    })
    @DisplayName("NFR-12 Geçersiz dosya adlarıyla okuma engellenmeli")
    void shouldRejectUnsafeReadNames(String name) {

        assertThatThrownBy(
                () -> service.read(ITEM_ID, name)
        ).isInstanceOf(FileStorageException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "photo.jpg",
        "../photo.jpg",
        "../../photo.png",
        "/tmp/photo.jpg",
        "folder/photo.jpg",
        "folder\\photo.jpg",
        "photo.exe",
        "photo.jpg.exe"
    })
    @DisplayName("NFR-12 Geçersiz dosya adlarıyla silme engellenmeli")
    void shouldRejectUnsafeDeleteNames(String name) {

        assertThatThrownBy(
                () -> service.delete(ITEM_ID, name)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Depolama yolu dosya olduğunda kayıt reddedilmeli")
    void shouldRejectRootWhenItIsAFile() throws IOException {

        Files.createFile(root);

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        )
                .isInstanceOf(FileStorageException.class)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("Items klasörü yerine dosya bulunması reddedilmeli")
    void shouldRejectItemsDirectoryWhenItIsAFile()
            throws IOException {

        Files.createDirectories(root);

        Files.createFile(root.resolve("items"));

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("İlan klasörü yerine dosya bulunması reddedilmeli")
    void shouldRejectItemDirectoryWhenItIsAFile()
            throws IOException {

        Files.createDirectories(root.resolve("items"));

        Files.createFile(itemDirectory(ITEM_ID));

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Dosya adı taşıyan klasör okunamamalı")
    void shouldNotReadDirectoryAsFile() throws IOException {

        Files.createDirectories(
                itemDirectory(ITEM_ID).resolve(FILE_NAME)
        );

        assertThatThrownBy(
                () -> service.read(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Dosya adı taşıyan klasör silinememeli")
    void shouldNotDeleteDirectoryAsFile() throws IOException {

        Path directory = Files.createDirectories(
                itemDirectory(ITEM_ID).resolve(FILE_NAME)
        );

        assertThatThrownBy(
                () -> service.delete(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);

        assertThat(directory).isDirectory();
    }

    @Test
    @DisplayName("Sembolik bağlantı olan kök dizine yazılmamalı")
    void shouldRejectSymbolicRoot() throws IOException {

        Path outside = Files.createDirectory(
                tempDir.resolve("outside")
        );

        Files.createSymbolicLink(root, outside);

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        ).isInstanceOf(FileStorageException.class);

        assertThat(outside.resolve("items"))
                .doesNotExist();
    }

    @Test
    @DisplayName("Sembolik items dizinine yazılmamalı")
    void shouldRejectSymbolicItemsDirectory()
            throws IOException {

        Files.createDirectories(root);

        Path outside = Files.createDirectory(
                tempDir.resolve("outside")
        );

        Files.createSymbolicLink(
                root.resolve("items"),
                outside
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        ).isInstanceOf(FileStorageException.class);

        assertThat(outside.resolve("1")).doesNotExist();
    }

    @Test
    @DisplayName("Sembolik ilan dizinine yazılmamalı")
    void shouldRejectSymbolicItemDirectory()
            throws IOException {

        Files.createDirectories(root.resolve("items"));

        Path outside = Files.createDirectory(
                tempDir.resolve("outside")
        );

        Files.createSymbolicLink(
                itemDirectory(ITEM_ID),
                outside
        );

        assertThatThrownBy(
                () -> service.store(ITEM_ID, photo)
        ).isInstanceOf(FileStorageException.class);

        assertThat(outside).isEmptyDirectory();
    }

    @Test
    @DisplayName("Sembolik dosya bağlantısı okunamamalı")
    void shouldRejectReadingSymbolicFile()
            throws IOException {

        Files.createDirectories(itemDirectory(ITEM_ID));

        Path outside = tempDir.resolve("outside.jpg");

        Files.write(outside, photo.content());

        Files.createSymbolicLink(
                itemDirectory(ITEM_ID).resolve(FILE_NAME),
                outside
        );

        assertThatThrownBy(
                () -> service.read(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Sembolik dosya bağlantısı silinememeli")
    void shouldRejectDeletingSymbolicFile()
            throws IOException {

        Files.createDirectories(itemDirectory(ITEM_ID));

        Path outside = tempDir.resolve("outside.jpg");

        Files.write(outside, photo.content());

        Files.createSymbolicLink(
                itemDirectory(ITEM_ID).resolve(FILE_NAME),
                outside
        );

        assertThatThrownBy(
                () -> service.delete(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);

        assertThat(outside).exists();

        assertThat(Files.readAllBytes(outside))
                .isEqualTo(photo.content());
    }

    @Test
    @DisplayName("Sembolik ilan dizininden okuma engellenmeli")
    void shouldRejectReadingFromSymbolicDirectory()
            throws IOException {

        Files.createDirectories(root.resolve("items"));

        Path outside = Files.createDirectory(
                tempDir.resolve("outside")
        );

        Files.write(
                outside.resolve(FILE_NAME),
                photo.content()
        );

        Files.createSymbolicLink(
                itemDirectory(ITEM_ID),
                outside
        );

        assertThatThrownBy(
                () -> service.read(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);
    }

    @Test
    @DisplayName("Sembolik ilan dizininden silme engellenmeli")
    void shouldRejectDeletingFromSymbolicDirectory()
            throws IOException {

        Files.createDirectories(root.resolve("items"));

        Path outside = Files.createDirectory(
                tempDir.resolve("outside")
        );

        Path original = outside.resolve(FILE_NAME);

        Files.write(original, photo.content());

        Files.createSymbolicLink(
                itemDirectory(ITEM_ID),
                outside
        );

        assertThatThrownBy(
                () -> service.delete(ITEM_ID, FILE_NAME)
        ).isInstanceOf(FileStorageException.class);

        assertThat(original).exists();
    }
}