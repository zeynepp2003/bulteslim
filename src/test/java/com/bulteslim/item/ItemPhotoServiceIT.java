package com.bulteslim.item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.storage.InvalidPhotoException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.validation.ConstraintViolationException;

@DisplayName("FR-22 Fotoğraf yükleme servisi entegrasyon testleri")
class ItemPhotoServiceIT extends ItemPhotoFixture {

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
    @DisplayName("FR-22 Kayıp ve bulunan ilana fotoğraf eklenebilmeli")
    void shouldUploadPhotoToBothItemTypes(ItemType type)
            throws IOException {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        ItemPhotoResponse result = upload(item);

        assertThat(result.id()).isPositive();

        assertThat(result.itemId())
                .isEqualTo(item.getId());

        assertThat(result.photoSlot()).isEqualTo(1);

        assertThat(result.contentType())
                .isEqualTo("image/jpeg");

        assertThat(result.fileSize()).isPositive();

        assertThat(result.uploadedAt()).isNotNull();

        assertThat(
                photoRepository.countByItemId(item.getId())
        ).isEqualTo(1);

        assertThat(
                physicalPhotoCount(item.getId())
        ).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
        "jpg, image/jpeg, jpg",
        "jpeg, image/jpeg, jpg",
        "png, image/png, png",
        "webp, image/webp, webp"
    })
    @DisplayName("BR-32 Geçerli fotoğraf formatları yüklenebilmeli")
    void shouldUploadSupportedFormats(
            String extension,
            String contentType,
            String storedExtension
    ) throws IOException {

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

        ItemPhoto saved = photoRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getFileName())
                .endsWith("." + storedExtension);

        assertThat(saved.getContentType())
                .isEqualTo(contentType);

        assertThat(saved.getFileSize())
                .isEqualTo(file.getSize());

        Path path = storageRoot.resolve(
                saved.getFilePath()
        );

        assertThat(path).isRegularFile();

        assertThat(Files.readAllBytes(path))
                .isEqualTo(file.getBytes());
    }

    @Test
    @DisplayName("Fotoğraf yanıtı veritabanıyla uyumlu olmalı")
    void shouldReturnCorrectPhotoResponse()
            throws IOException {

        ItemPhotoResponse response = upload(lost);

        ItemPhoto saved = photoRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(response.itemId())
                .isEqualTo(saved.getItemId());

        assertThat(response.photoSlot())
                .isEqualTo(saved.getPhotoSlot());

        assertThat(response.fileSize())
                .isEqualTo(saved.getFileSize());

        assertThat(response.contentType())
                .isEqualTo(saved.getContentType());

        assertThat(response.uploadedAt())
                .isEqualTo(saved.getUploadedAt());
    }

    @Test
    @DisplayName("Fiziksel dosya veritabanındaki yolda bulunmalı")
    void shouldPersistPhysicalFileAtCorrectPath()
            throws IOException {

        ItemPhotoResponse response = upload(lost);

        ItemPhoto saved = photoRepository
                .findById(response.id())
                .orElseThrow();

        Path path = storageRoot.resolve(
                saved.getFilePath()
        );

        assertThat(path).exists();

        assertThat(path.getParent())
                .isEqualTo(itemDirectory(lost.getId()));

        assertThat(Files.size(path))
                .isEqualTo(saved.getFileSize());
    }

    @Test
    @DisplayName("Kullanıcının dosya adı depolamada kullanılmamalı")
    void shouldNotUseOriginalFileName()
            throws IOException {

        ItemPhotoResponse response = upload(lost);

        ItemPhoto saved = photoRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(saved.getFileName())
                .isNotEqualTo("photo.jpg");

        assertThat(saved.getFileName())
                .matches(
                        "[0-9a-f]{8}-[0-9a-f]{4}-"
                                + "[0-9a-f]{4}-[0-9a-f]{4}-"
                                + "[0-9a-f]{12}\\.jpg"
                );
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    @DisplayName("BR-29 ve BR-30 Fotoğraf sayısı doğru olmalı")
    void shouldSupportValidPhotoCounts(int count)
            throws IOException {

        for (int index = 0; index < count; index++) {
            upload(lost);
        }

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(count);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(count);
    }

    @Test
    @DisplayName("BR-30 Fotoğraf sıraları otomatik atanmalı")
    void shouldAssignSlotsSequentially()
            throws IOException {

        ItemPhotoResponse first = upload(lost);

        ItemPhotoResponse second = upload(lost);

        ItemPhotoResponse third = upload(lost);

        assertThat(first.photoSlot()).isEqualTo(1);

        assertThat(second.photoSlot()).isEqualTo(2);

        assertThat(third.photoSlot()).isEqualTo(3);
    }

    @Test
    @DisplayName("BR-30 Dördüncü yükleme reddedilmeli")
    void shouldRejectFourthPhoto() throws IOException {

        upload(lost);
        upload(lost);
        upload(lost);

        assertThatThrownBy(
                () -> upload(lost)
        )
                .isInstanceOf(InvalidItemStateException.class)
                .hasMessageContaining("3 fotoğraf");

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(3);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(3);
    }

    @Test
    @DisplayName("Dördüncü yükleme mevcut fotoğrafları değiştirmemeli")
    void shouldPreservePhotosAfterRejectedUpload()
            throws IOException {

        upload(lost);
        upload(lost);
        upload(lost);

        List<String> before = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        assertThatThrownBy(
                () -> upload(lost)
        ).isInstanceOf(InvalidItemStateException.class);

        List<String> after = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        assertThat(after).isEqualTo(before);

        for (String path : before) {

            assertThat(storageRoot.resolve(path))
                    .isRegularFile();
        }
    }

    @Test
    @DisplayName("Boşalan fotoğraf sırası yeniden kullanılmalı")
    void shouldReuseAvailableSlot() throws IOException {

        upload(lost);

        ItemPhotoResponse second = upload(lost);

        upload(lost);

        ItemPhoto removed = photoRepository
                .findById(second.id())
                .orElseThrow();

        jdbc.update(
                "DELETE FROM item_photos WHERE id = ?",
                second.id()
        );

        Files.delete(
                storageRoot.resolve(removed.getFilePath())
        );

        ItemPhotoResponse next = upload(lost);

        assertThat(next.photoSlot()).isEqualTo(2);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(3);
    }

    @Test
    @DisplayName("Her ilan bağımsız üç fotoğraf alabilmeli")
    void shouldApplyLimitPerItem() throws IOException {

        for (int index = 0; index < 3; index++) {

            upload(lost);
            upload(found);
        }

        assertThat(
                photoRepository.countByItemId(lost.getId())
        ).isEqualTo(3);

        assertThat(
                photoRepository.countByItemId(found.getId())
        ).isEqualTo(3);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(3);

        assertThat(
                physicalPhotoCount(found.getId())
        ).isEqualTo(3);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("BR-33 Başka öğrencinin ilanına yükleme engellenmeli")
    void shouldRejectAnotherStudent(ItemType type)
            throws IOException {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        otherStudent.getId(),
                        item.getId(),
                        validPhoto()
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNoPhoto(item);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("BR-33 Görevli ve yönetici yükleme yapamamalı")
    void shouldRejectNonStudentRoles(Role role)
            throws IOException {

        AppUser actor = role == Role.ADMIN
                ? admin
                : staff;

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        actor.getId(),
                        lost.getId(),
                        validPhoto()
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Pasif öğrenci fotoğraf yükleyememeli")
    void shouldRejectInactiveStudent() throws IOException {

        student.deactivate();

        userRepository.saveAndFlush(student);

        assertThatThrownBy(
                () -> upload(lost)
        ).isInstanceOf(AccessDeniedException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Rolü değişen ilan sahibi fotoğraf yükleyememeli")
    void shouldRejectOwnerAfterRoleChange()
            throws IOException {

        student.changeRole(Role.STAFF);

        userRepository.saveAndFlush(student);

        assertThatThrownBy(
                () -> upload(lost)
        ).isInstanceOf(AccessDeniedException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Olmayan kullanıcı yükleme yapamamalı")
    void shouldRejectMissingUser() throws IOException {

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        Long.MAX_VALUE,
                        lost.getId(),
                        validPhoto()
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Olmayan ilana fotoğraf yüklenememeli")
    void shouldRejectMissingItem() throws IOException {

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        Long.MAX_VALUE,
                        validPhoto()
                )
        ).isInstanceOf(ItemNotFoundException.class);

        assertThat(physicalPhotoCount(Long.MAX_VALUE))
                .isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {"CLOSED", "REMOVED"}
    )
    @DisplayName("BR-35 Düzenlenemeyen kayıp ilana yükleme engellenmeli")
    void shouldRejectInactiveLostItem(ItemStatus status)
            throws IOException {

        changeStatus(lost, status);

        assertThatThrownBy(
                () -> upload(lost)
        ).isInstanceOf(InvalidItemStateException.class);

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
    @DisplayName("BR-35 Düzenlenemeyen bulunan ilana yükleme engellenmeli")
    void shouldRejectInactiveFoundItem(ItemStatus status)
            throws IOException {

        changeStatus(found, status);

        assertThatThrownBy(
                () -> upload(found)
        ).isInstanceOf(InvalidItemStateException.class);

        assertNoPhoto(found);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidUserId(Long userId)
            throws IOException {

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        userId,
                        lost.getId(),
                        validPhoto()
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimliği reddedilmeli")
    void shouldRejectInvalidItemId(Long id)
            throws IOException {

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        id,
                        validPhoto()
                )
        ).isInstanceOf(ConstraintViolationException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Null fotoğraf reddedilmeli")
    void shouldRejectNullPhoto() throws IOException {

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        null
                )
        ).isInstanceOf(InvalidPhotoException.class);

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5242881})
    @DisplayName("BR-31 Geçersiz boyutta dosya saklanmamalı")
    void shouldRejectInvalidFileSize(int size)
            throws IOException {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[size]
        );

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                )
        ).isInstanceOf(InvalidPhotoException.class);

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @CsvSource({
        "photo.gif, image/gif",
        "photo.pdf, application/pdf",
        "photo.exe, application/octet-stream",
        "photo.svg, image/svg+xml",
        "photo.jpg, image/png",
        "photo.png, image/jpeg"
    })
    @DisplayName("BR-32 Geçersiz formatlı dosya saklanmamalı")
    void shouldRejectInvalidFormats(
            String name,
            String contentType
    ) throws IOException {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                name,
                contentType,
                validPhoto().getBytes()
        );

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                )
        ).isInstanceOf(InvalidPhotoException.class);

        assertNoPhoto(lost);
    }

    @ParameterizedTest
    @CsvSource({
        "photo.jpg, image/jpeg",
        "photo.png, image/png",
        "photo.webp, image/webp"
    })
    @DisplayName("NFR-12 Sahte görüntü içeriği saklanmamalı")
    void shouldRejectFakeImageContent(
            String name,
            String contentType
    ) throws IOException {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                name,
                contentType,
                new byte[] {1, 2, 3, 4, 5}
        );

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                )
        ).isInstanceOf(InvalidPhotoException.class);

        assertNoPhoto(lost);
    }

    @Test
    @DisplayName("Başarısız yükleme fotoğraf sırasını tüketmemeli")
    void shouldNotConsumeSlotAfterInvalidUpload()
            throws IOException {

        MockMultipartFile invalid = new MockMultipartFile(
                "file",
                "photo.jpg",
                "image/jpeg",
                new byte[] {1, 2, 3}
        );

        assertThatThrownBy(
                () -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        invalid
                )
        ).isInstanceOf(InvalidPhotoException.class);

        ItemPhotoResponse result = upload(lost);

        assertThat(result.photoSlot()).isEqualTo(1);

        assertThat(physicalPhotoCount(lost.getId()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("Fotoğraf yükleme ilan bilgilerini değiştirmemeli")
    void shouldPreserveItemInformation()
            throws IOException {

        upload(lost);

        Item reloaded = itemRepository
                .findById(lost.getId())
                .orElseThrow();

        assertThat(reloaded.getTitle())
                .isEqualTo(lost.getTitle());

        assertThat(reloaded.getDescription())
                .isEqualTo(lost.getDescription());

        assertThat(reloaded.getOwnerId())
                .isEqualTo(lost.getOwnerId());

        assertThat(reloaded.getStatus())
                .isEqualTo(ItemStatus.ACTIVE);

        assertThat(reloaded.getItemNumber())
                .isEqualTo(lost.getItemNumber());

        assertThat(reloaded.getVersion())
                .isEqualTo(lost.getVersion());
    }
}