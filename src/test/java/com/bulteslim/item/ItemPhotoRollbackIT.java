package com.bulteslim.item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@DisplayName("Fotoğraf yükleme transaction geri alma testleri")
class ItemPhotoRollbackIT extends ItemPhotoFixture {

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transaction() {

        return new TransactionTemplate(transactionManager);
    }

    private void assertEmpty(Item item) throws IOException {

        assertThat(
                photoRepository.countByItemId(item.getId())
        ).isZero();

        assertThat(
                physicalPhotoCount(item.getId())
        ).isZero();
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("Rollback durumunda fotoğraf kaydı ve dosya silinmeli")
    void shouldRemovePhotoAfterRollback(ItemType type)
            throws IOException {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        MockMultipartFile file = validPhoto();

        AtomicReference<Path> storedPath =
                new AtomicReference<>();

        AtomicReference<Long> photoId =
                new AtomicReference<>();

        transaction().executeWithoutResult(status -> {

            ItemPhotoResponse response =
                    photoService.uploadPhoto(
                            student.getId(),
                            item.getId(),
                            file
                    );

            ItemPhoto saved = photoRepository
                    .findById(response.id())
                    .orElseThrow();

            photoId.set(saved.getId());

            storedPath.set(
                    storageRoot.resolve(saved.getFilePath())
            );

            assertThat(storedPath.get()).isRegularFile();

            assertThat(
                    photoRepository.countByItemId(item.getId())
            ).isEqualTo(1);

            status.setRollbackOnly();
        });

        assertThat(photoId.get()).isNotNull();

        assertThat(storedPath.get()).doesNotExist();

        assertThat(
                photoRepository.findById(photoId.get())
        ).isEmpty();

        assertEmpty(item);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("Runtime hatasında fiziksel fotoğraf temizlenmeli")
    void shouldRollbackAfterRuntimeFailure(ItemType type)
            throws IOException {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        MockMultipartFile file = validPhoto();

        AtomicReference<Path> storedPath =
                new AtomicReference<>();

        assertThatThrownBy(
                () -> transaction().executeWithoutResult(status -> {

                    ItemPhotoResponse response =
                            photoService.uploadPhoto(
                                    student.getId(),
                                    item.getId(),
                                    file
                            );

                    ItemPhoto saved = photoRepository
                            .findById(response.id())
                            .orElseThrow();

                    storedPath.set(
                            storageRoot.resolve(
                                    saved.getFilePath()
                            )
                    );

                    assertThat(storedPath.get())
                            .isRegularFile();

                    throw new IllegalStateException(
                            "Test transaction hatası"
                    );
                })
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Test transaction hatası");

        assertThat(storedPath.get()).isNotNull();

        assertThat(storedPath.get()).doesNotExist();

        assertEmpty(item);
    }

    @ParameterizedTest
    @EnumSource(ItemType.class)
    @DisplayName("Veritabanı kısıtlaması ihlalinde dosya temizlenmeli")
    void shouldRollbackAfterDatabaseFailure(ItemType type)
            throws IOException {

        Item item = type == ItemType.LOST
                ? lost
                : found;

        MockMultipartFile file = validPhoto();

        AtomicReference<Path> storedPath =
                new AtomicReference<>();

        assertThatThrownBy(
                () -> transaction().executeWithoutResult(status -> {

                    ItemPhotoResponse response =
                            photoService.uploadPhoto(
                                    student.getId(),
                                    item.getId(),
                                    file
                            );

                    ItemPhoto saved = photoRepository
                            .findById(response.id())
                            .orElseThrow();

                    storedPath.set(
                            storageRoot.resolve(
                                    saved.getFilePath()
                            )
                    );

                    assertThat(storedPath.get())
                            .isRegularFile();

                    jdbc.update(
                            """
                            UPDATE item_photos
                            SET file_size = 0
                            WHERE id = ?
                            """,
                            response.id()
                    );
                })
        ).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(storedPath.get()).isNotNull();

        assertThat(storedPath.get()).doesNotExist();

        assertEmpty(item);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("Aynı transaction içindeki tüm fotoğraflar geri alınmalı")
    void shouldRollbackMultiplePhotos(int count)
            throws IOException {

        MockMultipartFile file = validPhoto();

        transaction().executeWithoutResult(status -> {

            for (int index = 0; index < count; index++) {

                photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                );
            }

            assertThat(
                    photoRepository.countByItemId(lost.getId())
            ).isEqualTo(count);

            status.setRollbackOnly();
        });

        assertEmpty(lost);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    @DisplayName("Rollback önceden kaydedilmiş fotoğrafları etkilememeli")
    void shouldPreservePreviouslyCommittedPhotos(int count)
            throws IOException {

        for (int index = 0; index < count; index++) {
            upload(lost);
        }

        var before = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        MockMultipartFile file = validPhoto();

        transaction().executeWithoutResult(status -> {

            photoService.uploadPhoto(
                    student.getId(),
                    lost.getId(),
                    file
            );

            assertThat(
                    photoRepository.countByItemId(lost.getId())
            ).isEqualTo(count + 1);

            status.setRollbackOnly();
        });

        var after = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        assertThat(after).isEqualTo(before);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(count);

        for (String path : before) {

            assertThat(storageRoot.resolve(path))
                    .isRegularFile();
        }
    }

    @Test
    @DisplayName("Rollback sonrasında fotoğraf sırası yeniden kullanılmalı")
    void shouldReuseSlotAfterRollback() throws IOException {

        MockMultipartFile file = validPhoto();

        transaction().executeWithoutResult(status -> {

            ItemPhotoResponse response =
                    photoService.uploadPhoto(
                            student.getId(),
                            lost.getId(),
                            file
                    );

            assertThat(response.photoSlot()).isEqualTo(1);

            status.setRollbackOnly();
        });

        assertEmpty(lost);

        ItemPhotoResponse next = upload(lost);

        assertThat(next.photoSlot()).isEqualTo(1);

        assertThat(
                physicalPhotoCount(lost.getId())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("Rollback diğer ilanın fotoğraflarını etkilememeli")
    void shouldPreserveOtherItemPhotos() throws IOException {

        ItemPhotoResponse existing = upload(found);

        MockMultipartFile file = validPhoto();

        transaction().executeWithoutResult(status -> {

            photoService.uploadPhoto(
                    student.getId(),
                    lost.getId(),
                    file
            );

            status.setRollbackOnly();
        });

        assertEmpty(lost);

        assertThat(
                photoRepository.findById(existing.id())
        ).isPresent();

        assertThat(
                physicalPhotoCount(found.getId())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("Başarılı commit sonrasında fiziksel dosya korunmalı")
    void shouldKeepFileAfterSuccessfulCommit()
            throws IOException {

        MockMultipartFile file = validPhoto();

        ItemPhotoResponse response = transaction().execute(
                status -> photoService.uploadPhoto(
                        student.getId(),
                        lost.getId(),
                        file
                )
        );

        assertThat(response).isNotNull();

        ItemPhoto saved = photoRepository
                .findById(response.id())
                .orElseThrow();

        Path path = storageRoot.resolve(
                saved.getFilePath()
        );

        assertThat(path).isRegularFile();

        assertThat(Files.readAllBytes(path))
                .isEqualTo(file.getBytes());
    }
}