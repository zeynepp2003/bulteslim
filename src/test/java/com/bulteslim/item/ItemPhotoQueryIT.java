package com.bulteslim.item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bulteslim.auth.TokenService;
import com.bulteslim.user.AppUser;

import jakarta.validation.ConstraintViolationException;

@AutoConfigureMockMvc
@DisplayName("İlan fotoğrafı görüntüleme entegrasyon testleri")
class ItemPhotoQueryIT extends ItemPhotoFixture {

    private static final String LIST_URL =
            "/api/items/{id}/photos";

    private static final String PHOTO_URL =
            "/api/items/{id}/photos/{photoId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ItemPhotoQueryService queryService;

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions listPhotos(
            AppUser user,
            Long itemId
    ) throws Exception {

        return mockMvc.perform(
                get(LIST_URL, itemId)
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
        );
    }

    private ResultActions getPhoto(
            AppUser user,
            Long itemId,
            Long photoId
    ) throws Exception {

        return mockMvc.perform(
                get(PHOTO_URL, itemId, photoId)
                        .header(
                                "Authorization",
                                "Bearer " + token(user)
                        )
        );
    }

    private Path photoPath(Long photoId) {

        ItemPhoto photo = photoRepository
                .findById(photoId)
                .orElseThrow();

        return storageRoot.resolve(photo.getFilePath());
    }

    private AppUser resolveUser(String actor) {

        return switch (actor) {

            case "OWNER" -> student;

            case "OTHER" -> otherStudent;

            case "STAFF" -> staff;

            case "ADMIN" -> admin;

            default -> throw new IllegalArgumentException(actor);
        };
    }

    @Test
    @DisplayName("BR-29 Fotoğrafsız ilan boş liste dönmeli")
    void shouldReturnEmptyPhotoList() throws Exception {

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("Kayıp ve bulunan ilan fotoğrafları listelenebilmeli")
    void shouldListBothItemTypes(ItemType type)
            throws Exception {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        ItemPhotoResponse photo = upload(item);

        listPhotos(student, item.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(photo.id()))
                .andExpect(jsonPath("$[0].itemId")
                        .value(item.getId()))
                .andExpect(jsonPath("$[0].photoSlot")
                        .value(1))
                .andExpect(jsonPath("$[0].contentType")
                        .value("image/jpeg"))
                .andExpect(jsonPath("$[0].fileSize")
                        .value(photo.fileSize()))
                .andExpect(jsonPath("$[0].uploadedAt")
                        .isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("Fotoğraf listesi doğru sayıda kayıt dönmeli")
    void shouldReturnCorrectPhotoCount(int count)
            throws Exception {

        for (int index = 0; index < count; index++) {
            upload(lost);
        }

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(count));
    }

    @Test
    @DisplayName("Fotoğraflar sıra numarasına göre listelenmeli")
    void shouldReturnOrderedPhotos() throws Exception {

        ItemPhotoResponse first = upload(lost);
        ItemPhotoResponse second = upload(lost);
        ItemPhotoResponse third = upload(lost);

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].photoSlot").value(1))
                .andExpect(jsonPath("$[1].photoSlot").value(2))
                .andExpect(jsonPath("$[2].photoSlot").value(3))
                .andExpect(jsonPath("$[0].id").value(first.id()))
                .andExpect(jsonPath("$[1].id").value(second.id()))
                .andExpect(jsonPath("$[2].id").value(third.id()));
    }

    @Test
    @DisplayName("Yalnızca ilgili ilana ait fotoğraflar listelenmeli")
    void shouldIsolatePhotoLists() throws Exception {

        ItemPhotoResponse first = upload(lost);

        upload(found);
        upload(found);

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(first.id()))
                .andExpect(jsonPath("$[0].itemId")
                        .value(lost.getId()));

        listPhotos(student, found.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("Liste yanıtında fiziksel dosya bilgileri bulunmamalı")
    void shouldHideFileStorageInformation() throws Exception {

        upload(lost);

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].filePath")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].content")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].storageRoot")
                        .doesNotExist());
    }

    @Test
    @DisplayName("Liste yanıtında hassas bilgiler bulunmamalı")
    void shouldHideSensitiveInformation() throws Exception {

        upload(lost);

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].password")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$[0].accessToken")
                        .doesNotExist());
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/jpeg",
        "jpeg, image/jpeg",
        "png, image/png",
        "webp, image/webp"
    })
    @DisplayName("Gerçek fotoğraf içeriği doğru formatta dönmeli")
    void shouldReturnOriginalPhotoContent(
            String extension,
            String contentType
    ) throws Exception {

        MockMultipartFile file = createPhoto(
                extension,
                contentType
        );

        ItemPhotoResponse response =
                photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                );

        getPhoto(
                student,
                lost.getId(),
                response.id()
        )
                .andExpect(status().isOk())
                .andExpect(content().contentType(contentType))
                .andExpect(content().bytes(file.getBytes()))
                .andExpect(header().longValue(
                        "Content-Length",
                        file.getSize()
                ));
    }

    @Test
    @DisplayName("Fotoğraf güvenlik başlıkları doğru dönmeli")
    void shouldReturnSecurityHeaders() throws Exception {

        ItemPhotoResponse response = upload(lost);

        getPhoto(
                student,
                lost.getId(),
                response.id()
        )
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Cache-Control",
                        "no-store"
                ))
                .andExpect(header().string(
                        "Content-Disposition",
                        "inline"
                ))
                .andExpect(header().string(
                        "X-Content-Type-Options",
                        "nosniff"
                ));
    }

    @Test
    @DisplayName("Fotoğraf listesi önbelleğe alınmamalı")
    void shouldDisablePhotoListCaching() throws Exception {

        listPhotos(student, lost.getId())
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Cache-Control",
                        "no-store"
                ));
    }

    @ParameterizedTest
    @CsvSource({
        "OWNER, ACTIVE, 200",
        "OTHER, ACTIVE, 200",
        "STAFF, ACTIVE, 200",
        "ADMIN, ACTIVE, 200",

        "OWNER, RECEIVED, 200",
        "OTHER, RECEIVED, 200",
        "STAFF, RECEIVED, 200",
        "ADMIN, RECEIVED, 200",

        "OWNER, CLOSED, 200",
        "OTHER, CLOSED, 404",
        "STAFF, CLOSED, 200",
        "ADMIN, CLOSED, 404",

        "OWNER, REMOVED, 200",
        "OTHER, REMOVED, 404",
        "STAFF, REMOVED, 200",
        "ADMIN, REMOVED, 404",

        "OWNER, RESERVED, 200",
        "OTHER, RESERVED, 404",
        "STAFF, RESERVED, 200",
        "ADMIN, RESERVED, 404",

        "OWNER, DELIVERED, 200",
        "OTHER, DELIVERED, 404",
        "STAFF, DELIVERED, 200",
        "ADMIN, DELIVERED, 404"
    })
    @DisplayName("BR-47 Fotoğraf görünürlüğü rol ve duruma bağlı olmalı")
    void shouldEnforcePhotoVisibility(
            String actor,
            ItemStatus itemStatus,
            int expectedStatus
    ) throws Exception {

        AppUser user = resolveUser(actor);

        Item item = itemStatus == ItemStatus.CLOSED
                ? lost
                : found;

        ItemPhotoResponse photo = upload(item);

        if (itemStatus != ItemStatus.ACTIVE) {

            changeStatus(item, itemStatus);
        }

        listPhotos(user, item.getId())
                .andExpect(status().is(expectedStatus));

        getPhoto(
                user,
                item.getId(),
                photo.id()
        ).andExpect(status().is(expectedStatus));
    }

    @Test
    @DisplayName("Başka ilana ait fotoğraf kimliği reddedilmeli")
    void shouldRejectPhotoBelongingToDifferentItem()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        getPhoto(
                student,
                found.getId(),
                photo.id()
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Görevli de yanlış ilan fotoğraf eşleşmesini kullanamamalı")
    void shouldRejectWrongItemEvenForStaff()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        getPhoto(
                staff,
                found.getId(),
                photo.id()
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Olmayan ilana ait fotoğraf listesi 404 dönmeli")
    void shouldRejectMissingItemList() throws Exception {

        listPhotos(student, Long.MAX_VALUE)
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Olmayan ilanın fotoğrafı görüntülenememeli")
    void shouldRejectMissingItemPhoto() throws Exception {

        ItemPhotoResponse photo = upload(lost);

        getPhoto(
                student,
                Long.MAX_VALUE,
                photo.id()
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Olmayan fotoğraf kimliği 404 dönmeli")
    void shouldRejectMissingPhoto() throws Exception {

        getPhoto(
                student,
                lost.getId(),
                Long.MAX_VALUE
        ).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Tokensız fotoğraf listesi görüntülenememeli")
    void shouldRejectAnonymousListRequest()
            throws Exception {

        mockMvc.perform(
                get(LIST_URL, lost.getId())
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Tokensız fotoğraf içeriği görüntülenememeli")
    void shouldRejectAnonymousPhotoRequest()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        mockMvc.perform(
                get(
                        PHOTO_URL,
                        lost.getId(),
                        photo.id()
                )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "invalid-token",
        "abc.def.ghi",
        "fake.jwt.token"
    })
    @DisplayName("Geçersiz token ile fotoğraf listelenememeli")
    void shouldRejectInvalidTokenForListing(
            String invalidToken
    ) throws Exception {

        mockMvc.perform(
                get(LIST_URL, lost.getId())
                        .header(
                                "Authorization",
                                "Bearer " + invalidToken
                        )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "invalid-token",
        "abc.def.ghi",
        "fake.jwt.token"
    })
    @DisplayName("Geçersiz token ile fotoğraf okunamamalı")
    void shouldRejectInvalidTokenForReading(
            String invalidToken
    ) throws Exception {

        ItemPhotoResponse photo = upload(lost);

        mockMvc.perform(
                get(
                        PHOTO_URL,
                        lost.getId(),
                        photo.id()
                )
                        .header(
                                "Authorization",
                                "Bearer " + invalidToken
                        )
        ).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Pasif hesabın mevcut tokenı fotoğrafa erişememeli")
    void shouldRejectInactiveAccount() throws Exception {

        ItemPhotoResponse photo = upload(lost);

        String accessToken = token(student);

        student.deactivate();

        userRepository.saveAndFlush(student);

        mockMvc.perform(
                get(
                        PHOTO_URL,
                        lost.getId(),
                        photo.id()
                )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimliği listede reddedilmeli")
    void shouldRejectInvalidListItemId(Long itemId)
            throws Exception {

        listPhotos(student, itemId)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz fotoğraf kimliği reddedilmeli")
    void shouldRejectInvalidPhotoId(Long photoId)
            throws Exception {

        getPhoto(
                student,
                lost.getId(),
                photoId
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "999999999999999999999999"
    })
    @DisplayName("Sayısal olmayan fotoğraf kimliği reddedilmeli")
    void shouldRejectMalformedPhotoId(String photoId)
            throws Exception {

        mockMvc.perform(
                get(
                        PHOTO_URL,
                        lost.getId(),
                        photoId
                )
                        .header(
                                "Authorization",
                                "Bearer " + token(student)
                        )
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Fiziksel dosya kayıpsa kontrollü hata dönmeli")
    void shouldHandleMissingPhysicalFile()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        Path path = photoPath(photo.id());

        Files.delete(path);

        getPhoto(
                student,
                lost.getId(),
                photo.id()
        )
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ));

        assertThat(
                photoRepository.findById(photo.id())
        ).isPresent();
    }

    @Test
    @DisplayName("Dosya boyutu kayıtla uyuşmuyorsa hata dönmeli")
    void shouldRejectInconsistentFileSize()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        Path path = photoPath(photo.id());

        Files.write(
                path,
                new byte[] {1, 2, 3}
        );

        getPhoto(
                student,
                lost.getId(),
                photo.id()
        ).andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("Boş fiziksel dosya kontrollü hata dönmeli")
    void shouldRejectEmptyPhysicalFile()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        Files.write(
                photoPath(photo.id()),
                new byte[0]
        );

        getPhoto(
                student,
                lost.getId(),
                photo.id()
        ).andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("Görüntüleme fotoğraf kaydını değiştirmemeli")
    void shouldPreservePhotoAfterReading()
            throws Exception {

        ItemPhotoResponse photo = upload(lost);

        Path path = photoPath(photo.id());

        byte[] before = Files.readAllBytes(path);

        getPhoto(
                student,
                lost.getId(),
                photo.id()
        ).andExpect(status().isOk());

        assertThat(Files.readAllBytes(path))
                .isEqualTo(before);

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("İçerik dizisi dışarıdan değiştirilememeli")
    void shouldProtectPhotoContent() throws IOException {

        ItemPhotoResponse photo = upload(lost);

        ItemPhotoContent result = queryService.getPhoto(
                student.getId(),
                lost.getId(),
                photo.id()
        );

        byte[] original = result.content();

        byte[] copy = result.content();

        copy[0] = 0;

        assertThat(result.content()).isEqualTo(original);

        assertThat(result.size()).isEqualTo(original.length);
    }

    @Test
    @DisplayName("İçerik constructor orijinal diziyi kopyalamalı")
    void shouldCopyOriginalPhotoContent() {

        byte[] original = {1, 2, 3};

        ItemPhotoContent content = new ItemPhotoContent(
                "image/jpeg",
                original
        );

        original[0] = 9;

        assertThat(content.content())
                .containsExactly(1, 2, 3);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Listeleme servisinde kullanıcı kimliği doğrulanmalı")
    void shouldValidateListUserId(Long userId) {

        assertThatThrownBy(
                () -> queryService.listPhotos(
                        userId,
                        lost.getId()
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Listeleme servisinde ilan kimliği doğrulanmalı")
    void shouldValidateListItemId(Long itemId) {

        assertThatThrownBy(
                () -> queryService.listPhotos(
                        student.getId(),
                        itemId
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Görüntüleme servisinde fotoğraf kimliği doğrulanmalı")
    void shouldValidateServicePhotoId(Long photoId) {

        assertThatThrownBy(
                () -> queryService.getPhoto(
                        student.getId(),
                        lost.getId(),
                        photoId
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }
}