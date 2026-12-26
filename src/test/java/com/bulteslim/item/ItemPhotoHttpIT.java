package com.bulteslim.item;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;
import java.util.zip.CRC32;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import com.bulteslim.auth.TokenService;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@DisplayName("FR-22 Gerçek HTTP fotoğraf yükleme testleri")
class ItemPhotoHttpIT extends ItemPhotoFixture {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private TokenService tokenService;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private URI uploadUri() {

        return URI.create(
                "http://localhost:" + port
                        + "/api/items/"
                        + lost.getId()
                        + "/photo"
        );
    }

    private byte[] multipartBody(
            String boundary,
            byte[] content
    ) throws IOException {

        String header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; "
                + "name=\"file\"; filename=\"photo.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n";

        String footer = "\r\n--" + boundary + "--\r\n";

        try (ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            output.write(
                    header.getBytes(StandardCharsets.UTF_8)
            );

            output.write(content);

            output.write(
                    footer.getBytes(StandardCharsets.UTF_8)
            );

            return output.toByteArray();
        }
    }

    private HttpResponse<String> sendPhoto(
            byte[] content
    ) throws IOException, InterruptedException {

        String boundary = "Boundary" + UUID.randomUUID();

        String token = tokenService.generateToken(student)
                .accessToken();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uploadUri())
                .timeout(Duration.ofSeconds(30))
                .header(
                        "Authorization",
                        "Bearer " + token
                )
                .header(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                )
                .POST(
                        HttpRequest.BodyPublishers.ofByteArray(
                                multipartBody(boundary, content)
                        )
                )
                .build();

        return client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private byte[] createPngOfSize(int targetSize)
            throws IOException {

        byte[] original = createPhoto(
                "png",
                "image/png"
        ).getBytes();

        int dataLength = targetSize - original.length - 12;

        if (dataLength < 8) {

            throw new IllegalArgumentException(
                    "Hedef boyut gerçek PNG için çok küçük."
            );
        }

        byte[] type = "tEXt".getBytes(
                StandardCharsets.US_ASCII
        );

        byte[] data = new byte[dataLength];

        Arrays.fill(data, (byte) 'A');

        byte[] keyword = "Comment".getBytes(
                StandardCharsets.US_ASCII
        );

        System.arraycopy(
                keyword,
                0,
                data,
                0,
                keyword.length
        );

        data[keyword.length] = 0;

        CRC32 crc = new CRC32();

        crc.update(type);
        crc.update(data);

        try (
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream();

                DataOutputStream stream =
                        new DataOutputStream(output)
        ) {

            stream.write(
                    original,
                    0,
                    original.length - 12
            );

            stream.writeInt(dataLength);

            stream.write(type);

            stream.write(data);

            stream.writeInt((int) crc.getValue());

            stream.write(
                    original,
                    original.length - 12,
                    12
            );

            stream.flush();

            return output.toByteArray();
        }
    }

    private void assertNoPhoto() throws IOException {

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isZero();

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isZero();
    }

    @Test
    @DisplayName("Gerçek HTTP üzerinden PNG yüklenebilmeli")
    void shouldUploadRealPhotoOverHttp() throws Exception {

        byte[] content = createPhoto(
                "png",
                "image/png"
        ).getBytes();

        HttpResponse<String> response = sendPhoto(content);

        assertThat(response.statusCode())
                .as("HTTP yanıtı: %s", response.body())
                .isEqualTo(201);

        assertThat(response.body())
                .contains("image/png");

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(1);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {
        5242879,
        5242880
    })
    @DisplayName("BR-31 Sınırdaki geçerli PNG kabul edilmeli")
    void shouldAcceptValidBoundarySizes(int size)
            throws Exception {

        byte[] content = createPngOfSize(size);

        assertThat(content).hasSize(size);

        HttpResponse<String> response = sendPhoto(content);

        assertThat(response.statusCode())
                .as("HTTP yanıtı: %s", response.body())
                .isEqualTo(201);

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(1);

        ItemPhoto saved = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .get(0);

        assertThat(saved.getFileSize()).isEqualTo(size);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {
        5242881,
        5500000,
        6000000
    })
    @DisplayName("BR-31 Dosya sınırı aşılınca HTTP 413 dönmeli")
    void shouldRejectOversizedPhoto(int size)
            throws Exception {

        byte[] content = createPngOfSize(size);

        HttpResponse<String> response = sendPhoto(content);

        assertThat(response.statusCode())
                .as("HTTP yanıtı: %s", response.body())
                .isEqualTo(413);

        assertNoPhoto();
    }

    @Test
    @DisplayName("Boş fotoğraf HTTP 400 dönmeli")
    void shouldRejectEmptyPhoto() throws Exception {

        HttpResponse<String> response = sendPhoto(
                new byte[0]
        );

        assertThat(response.statusCode())
                .as("HTTP yanıtı: %s", response.body())
                .isEqualTo(400);

        assertNoPhoto();
    }

    @Test
    @DisplayName("Sahte PNG içeriği HTTP 400 dönmeli")
    void shouldRejectFakePng() throws Exception {

        HttpResponse<String> response = sendPhoto(
                new byte[] {1, 2, 3, 4, 5}
        );

        assertThat(response.statusCode())
                .as("HTTP yanıtı: %s", response.body())
                .isEqualTo(400);

        assertNoPhoto();
    }
}