package com.bulteslim.item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bulteslim.auth.TokenService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

@AutoConfigureMockMvc
@DisplayName("FR-22 Fotoğraf yükleme REST API entegrasyon testleri")
class ItemPhotoControllerIT extends ItemPhotoFixture {

    private static final String URL =
            "/api/items/{id}/photo";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions uploadRequest(
            AppUser user,
            Long itemId,
            MockMultipartFile file
    ) throws Exception {

        return mockMvc.perform(
                multipart(URL, itemId)
                        .file(file)
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
                        .with(csrf())
        );
    }

    private void assertNoPhoto(Item item)
            throws IOException {

        assertThat(
                photoRepository.countByItemId(item.getId())
        ).isZero();

        assertThat(
                physicalPhotoCount(item.getId())
        ).isZero();
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("FR-22 Öğrenci kendi ilanına fotoğraf yükleyebilmeli")
    void shouldUploadPhotoSuccessfully(ItemType type)
            throws Exception {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        MockMultipartFile file = validPhoto();

        uploadRequest(student, item.getId(), file)
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.itemId")
                        .value(item.getId()))
                .andExpect(jsonPath("$.photoSlot")
                        .value(1))
                .andExpect(jsonPath("$.contentType")
                        .value("image/jpeg"))
                .andExpect(jsonPath("$.fileSize")
                        .value(file.getSize()))
                .andExpect(jsonPath("$.uploadedAt")
                        .isNotEmpty());

        assertThat(
                photoRepository.countByItemId(item.getId())
        ).isEqualTo(1);

        assertThat(
                physicalPhotoCount(item.getId())
        ).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/jpeg",
        "jpeg, image/jpeg",
        "png, image/png",
        "webp, image/webp"
    })
    @DisplayName("BR-32 Desteklenen formatlar API üzerinden yüklenebilmeli")
    void shouldAcceptSupportedFormats(
            String extension,
            String contentType
    ) throws Exception {

        MockMultipartFile file = createPhoto(
                extension,
                contentType
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType")
                        .value(contentType))
                .andExpect(jsonPath("$.fileSize")
                        .value(file.getSize()));

        List<ItemPhoto> photos = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId());

        assertThat(photos).hasSize(1);

        Path path = storageRoot.resolve(
                photos.get(0).getFilePath()
        );

        assertThat(path).isRegularFile();

        assertThat(Files.readAllBytes(path))
                .isEqualTo(file.getBytes());
    }

    @Test
    @DisplayName("API yanıtında fiziksel dosya bilgileri bulunmamalı")
    void shouldHideStorageDetails() throws Exception {

        uploadRequest(student, lost.getId(), validPhoto())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filePath")
                        .doesNotExist())
                .andExpect(jsonPath("$.fileName")
                        .doesNotExist())
                .andExpect(jsonPath("$.content")
                        .doesNotExist())
                .andExpect(jsonPath("$.storageRoot")
                        .doesNotExist());
    }

    @Test
    @DisplayName("API yanıtında hassas kullanıcı bilgileri bulunmamalı")
    void shouldHideSensitiveInformation() throws Exception {

        uploadRequest(student, lost.getId(), validPhoto())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password")
                        .doesNotExist())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$.email")
                        .doesNotExist())
                .andExpect(jsonPath("$.accessToken")
                        .doesNotExist());
    }

    @Test
    @DisplayName("Token olmadan fotoğraf yüklenememeli")
    void shouldRejectMissingToken() throws Exception {

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .file(validPhoto())
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "invalid-token",
        "abc.def.ghi",
        "123456",
        "fake.jwt.token"
    })
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken(String invalidToken)
            throws Exception {

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .file(validPhoto())
                        .header(
                                "Authorization",
                                "Bearer " + invalidToken
                        )
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("BR-33 Görevli ve yönetici API üzerinden yükleyememeli")
    void shouldRejectNonStudentRoles(Role role)
            throws Exception {

        AppUser actor = role == Role.ADMIN
                ? admin
                : staff;

        uploadRequest(actor, lost.getId(), validPhoto())
                .andExpect(status().isForbidden());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("BR-33 Başka öğrencinin ilanına yükleme engellenmeli")
    void shouldRejectOtherStudents(ItemType type)
            throws Exception {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        uploadRequest(
                otherStudent,
                item.getId(),
                validPhoto()
        ).andExpect(status().isForbidden());

        assertNoPhoto(item);
    }

    @Test
    @DisplayName("Pasif hale getirilen öğrencinin tokenı reddedilmeli")
    void shouldRejectDeactivatedStudent() throws Exception {

        String accessToken = token(student);

        student.deactivate();

        userRepository.saveAndFlush(student);

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .file(validPhoto())
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Olmayan ilan için 404 dönmeli")
    void shouldReturnNotFoundForMissingItem()
            throws Exception {

        uploadRequest(
                student,
                Long.MAX_VALUE,
                validPhoto()
        )
                .andExpect(status().isNotFound());

        assertThat(physicalPhotoCount(Long.MAX_VALUE))
                .isZero();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimlikleri reddedilmeli")
    void shouldRejectInvalidItemIds(Long itemId)
            throws Exception {

        uploadRequest(student, itemId, validPhoto())
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "9999999999999999999999999"
    })
    @DisplayName("Sayısal olmayan ilan kimlikleri reddedilmeli")
    void shouldRejectMalformedItemIds(String itemId)
            throws Exception {

        mockMvc.perform(
                multipart(URL, itemId)
                        .file(validPhoto())
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Dosya alanı gönderilmediğinde 400 dönmeli")
    void shouldRejectMissingFile() throws Exception {

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "photo",
        "image",
        "files",
        "document"
    })
    @DisplayName("Yanlış multipart alanı reddedilmeli")
    void shouldRejectIncorrectMultipartField(String field)
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                field,
                "photo.jpg",
                "image/jpeg",
                validPhoto().getBytes()
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Aynı istekte iki fotoğraf reddedilmeli")
    void shouldRejectMultipleFiles() throws Exception {

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .file(validPhoto())
                        .file(validPhoto())
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Farklı alanlarda birden fazla dosya reddedilmeli")
    void shouldRejectAdditionalFileFields()
            throws Exception {

        MockMultipartFile additional =
                new MockMultipartFile(
                        "extra",
                        "other.jpg",
                        "image/jpeg",
                        validPhoto().getBytes()
                );

        mockMvc.perform(
                multipart(URL, lost.getId())
                        .file(validPhoto())
                        .file(additional)
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("JSON formatında fotoğraf isteği reddedilmeli")
    void shouldRejectJsonRequest() throws Exception {

        mockMvc.perform(
                post(URL, lost.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
                        .with(csrf())
        ).andExpect(status().isUnsupportedMediaType());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("BR-31 Boş fotoğraf reddedilmeli")
    void shouldRejectEmptyPhoto() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[0]
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("BR-31 Uygulama seviyesinde boyut sınırı uygulanmalı")
    void shouldRejectOversizedPhoto() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[5242881]
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @CsvSource({
        "photo.gif, image/gif",
        "photo.bmp, image/bmp",
        "photo.pdf, application/pdf",
        "photo.svg, image/svg+xml",
        "photo.exe, application/octet-stream",
        "photo.txt, text/plain",
        "photo.jpg, image/png",
        "photo.png, image/jpeg",
        "photo.webp, image/png"
    })
    @DisplayName("BR-32 Geçersiz fotoğraf formatları reddedilmeli")
    void shouldRejectUnsupportedFormats(
            String fileName,
            String contentType
    ) throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                fileName,
                contentType,
                validPhoto().getBytes()
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @CsvSource({
        "photo.jpg, image/jpeg",
        "photo.png, image/png",
        "photo.webp, image/webp"
    })
    @DisplayName("NFR-12 Sahte fotoğraf içerikleri reddedilmeli")
    void shouldRejectFakeImageContent(
            String fileName,
            String contentType
    ) throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                fileName,
                contentType,
                new byte[] {1, 2, 3, 4, 5}
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "../photo.jpg",
        "../../photo.jpg",
        "folder/photo.jpg",
        "folder\\photo.jpg",
        "photo..jpg",
        "photo.jpg.exe"
    })
    @DisplayName("NFR-12 Geçersiz dosya isimleri reddedilmeli")
    void shouldRejectUnsafeFileNames(String name)
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                name,
                "image/jpeg",
                validPhoto().getBytes()
        );

        uploadRequest(student, lost.getId(), file)
                .andExpect(status().isBadRequest());

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("BR-30 Üç fotoğraf sırasıyla yüklenebilmeli")
    void shouldAcceptThreePhotos() throws Exception {

        for (int slot = 1; slot <= 3; slot++) {

            uploadRequest(
                    student,
                    lost.getId(),
                    validPhoto()
            )
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.photoSlot")
                            .value(slot));
        }

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(3);

        assertThat(physicalPhotoCount(lost.getId()))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("BR-30 Dördüncü fotoğraf için 409 dönmeli")
    void shouldRejectFourthPhoto() throws Exception {

        upload(lost);
        upload(lost);
        upload(lost);

        uploadRequest(student, lost.getId(), validPhoto())
                .andExpect(status().isConflict());

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(3);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(3);
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {"CLOSED", "REMOVED"}
    )
    @DisplayName("BR-35 Kapalı veya kaldırılmış kayıp ilan reddedilmeli")
    void shouldRejectInactiveLostItems(ItemStatus itemStatus)
            throws Exception {

        changeStatus(lost, itemStatus);

        uploadRequest(student, lost.getId(), validPhoto())
                .andExpect(status().isConflict());

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                "RECEIVED",
                "RESERVED",
                "DELIVERED",
                "REMOVED"
            }
    )
    @DisplayName("BR-35 Aktif olmayan bulunan ilanlar reddedilmeli")
    void shouldRejectInactiveFoundItems(ItemStatus itemStatus)
            throws Exception {

        changeStatus(found, itemStatus);

        uploadRequest(student, found.getId(), validPhoto())
                .andExpect(status().isConflict());

        assertNoPhoto(found);
    }

    @Test
    @DisplayName("Başarısız istekten sonra geçerli yükleme yapılabilmeli")
    void shouldUploadAfterRejectedRequest() throws Exception {

        MockMultipartFile invalid = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[0]
        );

        uploadRequest(student, lost.getId(), invalid)
                .andExpect(status().isBadRequest());

        uploadRequest(student, lost.getId(), validPhoto())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.photoSlot")
                        .value(1));

        assertThat(physicalPhotoCount(lost.getId()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Yetkisiz istek mevcut fotoğrafları etkilememeli")
    void shouldPreserveExistingPhotosAfterForbiddenRequest()
            throws Exception {

        ItemPhotoResponse first = upload(lost);

        uploadRequest(
                otherStudent,
                lost.getId(),
                validPhoto()
        ).andExpect(status().isForbidden());

        assertThat(
                photoRepository.findById(first.id())
        ).isPresent();

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(1);

        assertThat(physicalPhotoCount(lost.getId()))
                .isEqualTo(1);
    }
}