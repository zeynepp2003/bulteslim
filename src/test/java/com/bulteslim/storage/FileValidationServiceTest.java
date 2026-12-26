package com.bulteslim.storage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.imageio.ImageIO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

@DisplayName("FR-22 Fotoğraf doğrulama birim testleri")
class FileValidationServiceTest {

    private static final String WEBP_BASE64 =
            "UklGRhwAAABXRUJQVlA4TA8AAAAvAUAAAAcQ/Y/+ByKi/wEA";

    private FileValidationService service;

    private byte[] jpeg;

    private byte[] png;

    private byte[] webp;

    @BeforeEach
    void setUp() throws IOException {

        service = new FileValidationService();

        jpeg = createImage("jpg");

        png = createImage("png");

        webp = Base64.getDecoder().decode(WEBP_BASE64);
    }

    private byte[] createImage(String format)
            throws IOException {

        BufferedImage image = new BufferedImage(
                10,
                10,
                BufferedImage.TYPE_INT_RGB
        );

        try (ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            boolean written = ImageIO.write(
                    image,
                    format,
                    output
            );

            assertThat(written).isTrue();

            return output.toByteArray();

        } finally {

            image.flush();
        }
    }

    private MockMultipartFile createFile(
            String name,
            String contentType,
            byte[] content
    ) {

        return new MockMultipartFile(
                "file",
                name,
                contentType,
                content
        );
    }

    private void assertInvalid(MultipartFile file) {

        assertThatThrownBy(
                () -> service.validate(file)
        ).isInstanceOf(InvalidPhotoException.class);
    }

    @Test
    @DisplayName("BR-32 Gerçek JPEG dosyası kabul edilmeli")
    void shouldAcceptValidJpeg() {

        ValidatedPhoto result = service.validate(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        jpeg
                )
        );

        assertThat(result.extension()).isEqualTo("jpg");

        assertThat(result.contentType())
                .isEqualTo("image/jpeg");

        assertThat(result.size()).isEqualTo(jpeg.length);

        assertThat(result.content()).isEqualTo(jpeg);
    }

    @Test
    @DisplayName("BR-32 Gerçek PNG dosyası kabul edilmeli")
    void shouldAcceptValidPng() {

        ValidatedPhoto result = service.validate(
                createFile(
                        "photo.png",
                        "image/png",
                        png
                )
        );

        assertThat(result.extension()).isEqualTo("png");

        assertThat(result.contentType())
                .isEqualTo("image/png");

        assertThat(result.size()).isEqualTo(png.length);

        assertThat(result.content()).isEqualTo(png);
    }

    @Test
    @DisplayName("BR-32 Gerçek WEBP dosyası kabul edilmeli")
    void shouldAcceptValidWebp() {

        ValidatedPhoto result = service.validate(
                createFile(
                        "photo.webp",
                        "image/webp",
                        webp
                )
        );

        assertThat(result.extension()).isEqualTo("webp");

        assertThat(result.contentType())
                .isEqualTo("image/webp");

        assertThat(result.size()).isEqualTo(webp.length);

        assertThat(result.content()).isEqualTo(webp);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo.jpg",
        "photo.jpeg",
        "photo.JPG",
        "photo.JPEG",
        "photo.JpG",
        "photo.JpEg"
    })
    @DisplayName("JPEG uzantıları jpg olarak standartlaştırılmalı")
    void shouldNormalizeJpegExtensions(String fileName) {

        ValidatedPhoto result = service.validate(
                createFile(
                        fileName,
                        "image/jpeg",
                        jpeg
                )
        );

        assertThat(result.extension()).isEqualTo("jpg");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo.png",
        "photo.PNG",
        "photo.PnG"
    })
    @DisplayName("PNG uzantısında harf farklılıkları kabul edilmeli")
    void shouldNormalizePngExtensions(String fileName) {

        ValidatedPhoto result = service.validate(
                createFile(
                        fileName,
                        "image/png",
                        png
                )
        );

        assertThat(result.extension()).isEqualTo("png");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo.webp",
        "photo.WEBP",
        "photo.WebP"
    })
    @DisplayName("WEBP uzantısında harf farklılıkları kabul edilmeli")
    void shouldNormalizeWebpExtensions(String fileName) {

        ValidatedPhoto result = service.validate(
                createFile(
                        fileName,
                        "image/webp",
                        webp
                )
        );

        assertThat(result.extension()).isEqualTo("webp");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "IMAGE/JPEG",
        "Image/Jpeg",
        "image/JPEG"
    })
    @DisplayName("MIME türü harf farklılıklarını desteklemeli")
    void shouldAcceptContentTypeIgnoringCase(String type) {

        ValidatedPhoto result = service.validate(
                createFile(
                        "photo.jpg",
                        type,
                        jpeg
                )
        );

        assertThat(result.contentType())
                .isEqualTo("image/jpeg");
    }

    @Test
    @DisplayName("Null dosya reddedilmeli")
    void shouldRejectNullFile() {

        assertInvalid(null);
    }

    @Test
    @DisplayName("BR-31 Boş dosya reddedilmeli")
    void shouldRejectEmptyFile() {

        assertInvalid(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        new byte[0]
                )
        );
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

        service.validateSize(size);
    }

    @ParameterizedTest
    @ValueSource(longs = {
        Long.MIN_VALUE,
        -1L,
        0L,
        5242881L,
        10485760L,
        Long.MAX_VALUE
    })
    @DisplayName("BR-31 Geçersiz dosya boyutları reddedilmeli")
    void shouldRejectInvalidFileSizes(long size) {

        assertThatThrownBy(
                () -> service.validateSize(size)
        ).isInstanceOf(InvalidPhotoException.class);
    }

    @Test
    @DisplayName("5 MB sınırını aşan dosya reddedilmeli")
    void shouldRejectOversizedMultipartFile() {

        byte[] oversized = new byte[5242881];

        assertThatThrownBy(
                () -> service.validate(
                        createFile(
                                "photo.jpg",
                                "image/jpeg",
                                oversized
                        )
                )
        )
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("5 MB");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        " ",
        "   ",
        "\t",
        "\n"
    })
    @DisplayName("Dosya adı eksik veya boş olamamalı")
    void shouldRejectMissingFileName(String name) {

        assertInvalid(
                createFile(
                        name,
                        "image/jpeg",
                        jpeg
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo",
        "photo.",
        ".jpg",
        ".png",
        ".webp",
        "photo.jpg.",
        "photo.jpg "
    })
    @DisplayName("Geçersiz uzantı biçimleri reddedilmeli")
    void shouldRejectMalformedExtensions(String name) {

        assertInvalid(
                createFile(
                        name,
                        "image/jpeg",
                        jpeg
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo.gif",
        "photo.bmp",
        "photo.svg",
        "photo.pdf",
        "photo.exe",
        "photo.txt",
        "photo.zip",
        "photo.html",
        "photo.js",
        "photo.tiff",
        "photo.jpg.exe"
    })
    @DisplayName("BR-32 Desteklenmeyen uzantılar reddedilmeli")
    void shouldRejectUnsupportedExtensions(String name) {

        assertInvalid(
                createFile(
                        name,
                        "image/jpeg",
                        jpeg
                )
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "../photo.jpg",
        "../../photo.jpg",
        "folder/photo.jpg",
        "folder\\photo.jpg",
        "/tmp/photo.jpg",
        "C:\\photos\\photo.jpg",
        "photo..jpg",
        "photo\n.jpg",
        "photo\r.jpg",
        "photo\t.jpg"
    })
    @DisplayName("NFR-12 Geçersiz dosya yolları reddedilmeli")
    void shouldRejectUnsafeFileNames(String name) {

        assertInvalid(
                createFile(
                        name,
                        "image/jpeg",
                        jpeg
                )
        );
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        " ",
        "image/gif",
        "image/bmp",
        "image/svg+xml",
        "image/jpg",
        "text/plain",
        "application/pdf",
        "application/octet-stream"
    })
    @DisplayName("Desteklenmeyen MIME türleri reddedilmeli")
    void shouldRejectUnsupportedMimeTypes(String type) {

        assertInvalid(
                createFile(
                        "photo.jpg",
                        type,
                        jpeg
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
        "photo.jpg, image/png",
        "photo.jpg, image/webp",
        "photo.png, image/jpeg",
        "photo.png, image/webp",
        "photo.webp, image/jpeg",
        "photo.webp, image/png"
    })
    @DisplayName("BR-32 Uzantı ve MIME uyuşmazlığı reddedilmeli")
    void shouldRejectMismatchedMimeTypes(
            String name,
            String type
    ) {

        assertThatThrownBy(
                () -> service.validate(
                        createFile(name, type, jpeg)
                )
        )
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("MIME");
    }

    @Test
    @DisplayName("JPEG olarak sunulan PNG içeriği reddedilmeli")
    void shouldRejectPngDisguisedAsJpeg() {

        assertInvalid(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        png
                )
        );
    }

    @Test
    @DisplayName("PNG olarak sunulan JPEG içeriği reddedilmeli")
    void shouldRejectJpegDisguisedAsPng() {

        assertInvalid(
                createFile(
                        "photo.png",
                        "image/png",
                        jpeg
                )
        );
    }

    @Test
    @DisplayName("JPEG olarak sunulan WEBP içeriği reddedilmeli")
    void shouldRejectWebpDisguisedAsJpeg() {

        assertInvalid(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        webp
                )
        );
    }

    @Test
    @DisplayName("WEBP olarak sunulan PNG içeriği reddedilmeli")
    void shouldRejectPngDisguisedAsWebp() {

        assertInvalid(
                createFile(
                        "photo.webp",
                        "image/webp",
                        png
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
        "photo.jpg, image/jpeg",
        "photo.png, image/png",
        "photo.webp, image/webp"
    })
    @DisplayName("NFR-12 Metin içeren sahte fotoğraflar reddedilmeli")
    void shouldRejectTextDisguisedAsImage(
            String name,
            String type
    ) {

        byte[] content = "Bu bir fotoğraf değildir."
                .getBytes(StandardCharsets.UTF_8);

        assertInvalid(
                createFile(name, type, content)
        );
    }

    @Test
    @DisplayName("Geçerli GIF görüntüsü JPEG olarak kabul edilmemeli")
    void shouldRejectActualGifContent() throws IOException {

        byte[] gif = createImage("gif");

        assertInvalid(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        gif
                )
        );
    }

    @Test
    @DisplayName("Bozuk JPEG başlığı reddedilmeli")
    void shouldRejectCorruptedJpeg() {

        byte[] corrupted = {
            (byte) 0xFF,
            (byte) 0xD8,
            (byte) 0xFF,
            (byte) 0xE0
        };

        assertInvalid(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        corrupted
                )
        );
    }

    @Test
    @DisplayName("Bozuk PNG başlığı reddedilmeli")
    void shouldRejectCorruptedPng() {

        byte[] corrupted = {
            (byte) 0x89,
            0x50,
            0x4E,
            0x47,
            0x0D,
            0x0A,
            0x1A,
            0x0A
        };

        assertInvalid(
                createFile(
                        "photo.png",
                        "image/png",
                        corrupted
                )
        );
    }

    @Test
    @DisplayName("Eksik WEBP içeriği reddedilmeli")
    void shouldRejectCorruptedWebp() {

        byte[] corrupted = {
            0x52, 0x49, 0x46, 0x46,
            0x20, 0x00, 0x00, 0x00,
            0x57, 0x45, 0x42, 0x50
        };

        assertInvalid(
                createFile(
                        "photo.webp",
                        "image/webp",
                        corrupted
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
        "1, 1",
        "10, 10",
        "1920, 1080",
        "3840, 2160",
        "4999, 5000",
        "5000, 5000"
    })
    @DisplayName("Geçerli görüntü çözünürlükleri kabul edilmeli")
    void shouldAcceptValidDimensions(
            int width,
            int height
    ) {

        service.validateDimensions(width, height);
    }

    @ParameterizedTest
    @CsvSource({
        "0, 1",
        "1, 0",
        "0, 0",
        "-1, 10",
        "10, -1",
        "5001, 5000",
        "5000, 5001",
        "25000001, 1",
        "2147483647, 2147483647"
    })
    @DisplayName("Geçersiz görüntü çözünürlükleri reddedilmeli")
    void shouldRejectInvalidDimensions(
            int width,
            int height
    ) {

        assertThatThrownBy(
                () -> service.validateDimensions(
                        width,
                        height
                )
        ).isInstanceOf(InvalidPhotoException.class);
    }

    @Test
    @DisplayName("Dosya okuma hatası yönetilmeli")
    void shouldHandleFileReadFailure() throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.getSize()).thenReturn(100L);

        when(file.getOriginalFilename())
                .thenReturn("photo.jpg");

        when(file.getContentType())
                .thenReturn("image/jpeg");

        when(file.getInputStream())
                .thenThrow(new IOException("Read error"));

        assertThatThrownBy(
                () -> service.validate(file)
        )
                .isInstanceOf(InvalidPhotoException.class)
                .hasCauseInstanceOf(IOException.class)
                .hasMessageContaining("okunamadı");
    }

    @Test
    @DisplayName("Bildirilen dosya boyutu içerikle eşleşmeli")
    void shouldRejectIncorrectReportedSize()
            throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.getSize())
                .thenReturn((long) jpeg.length + 1);

        when(file.getOriginalFilename())
                .thenReturn("photo.jpg");

        when(file.getContentType())
                .thenReturn("image/jpeg");

        when(file.getInputStream())
                .thenReturn(new ByteArrayInputStream(jpeg));

        assertThatThrownBy(
                () -> service.validate(file)
        )
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("içerikle uyuşmuyor");
    }

    @Test
    @DisplayName("Gerçek içerik boyutu ayrıca kontrol edilmeli")
    void shouldRejectOversizedActualContent()
            throws IOException {

        MultipartFile file = mock(MultipartFile.class);

        when(file.getSize()).thenReturn(1024L);

        when(file.getOriginalFilename())
                .thenReturn("photo.jpg");

        when(file.getContentType())
                .thenReturn("image/jpeg");

        when(file.getInputStream()).thenReturn(
                new ByteArrayInputStream(
                        new byte[5242881]
                )
        );

        assertThatThrownBy(
                () -> service.validate(file)
        )
                .isInstanceOf(InvalidPhotoException.class)
                .hasMessageContaining("5 MB");
    }

    @Test
    @DisplayName("Doğrulanan içerik dışarıdan değiştirilememeli")
    void shouldProtectValidatedContent() {

        ValidatedPhoto photo = service.validate(
                createFile(
                        "photo.jpg",
                        "image/jpeg",
                        jpeg
                )
        );

        byte[] copy = photo.content();

        copy[0] = 0;

        assertThat(photo.content()).isEqualTo(jpeg);
    }

    @Test
    @DisplayName("Constructor orijinal dizinin kopyasını saklamalı")
    void shouldCopyOriginalByteArray() {

        byte[] original = {1, 2, 3};

        ValidatedPhoto photo = new ValidatedPhoto(
                "jpg",
                "image/jpeg",
                original
        );

        original[0] = 9;

        assertThat(photo.content())
                .containsExactly(1, 2, 3);
    }

    @Test
    @DisplayName("Dosya boyutu içerik uzunluğundan hesaplanmalı")
    void shouldReturnActualContentLength() {

        ValidatedPhoto photo = new ValidatedPhoto(
                "png",
                "image/png",
                png
        );

        assertThat(photo.size()).isEqualTo(png.length);
    }
}