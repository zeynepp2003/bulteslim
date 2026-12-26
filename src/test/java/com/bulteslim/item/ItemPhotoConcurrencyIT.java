package com.bulteslim.item;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;

import com.bulteslim.exception.InvalidItemStateException;

@DisplayName("BR-30 Fotoğraf yükleme eş zamanlılık testleri")
class ItemPhotoConcurrencyIT extends ItemPhotoFixture {

    private boolean uploadConcurrently(
            Long itemId,
            CyclicBarrier barrier
    ) throws Exception {

        MockMultipartFile file = validPhoto();

        barrier.await(15, TimeUnit.SECONDS);

        try {

            photoService.uploadPhoto(
                    student.getId(),
                    itemId,
                    file
            );

            return true;

        } catch (InvalidItemStateException exception) {

            assertThat(exception.getMessage())
                    .contains("3 fotoğraf");

            return false;
        }
    }

    private List<Boolean> executeUploads(
            List<Long> itemIds
    ) throws Exception {

        int count = itemIds.size();

        ExecutorService executor =
                Executors.newFixedThreadPool(count);

        CyclicBarrier barrier = new CyclicBarrier(count);

        List<Future<Boolean>> futures = new ArrayList<>();

        try {

            for (Long itemId : itemIds) {

                futures.add(
                        executor.submit(
                                () -> uploadConcurrently(
                                        itemId,
                                        barrier
                                )
                        )
                );
            }

            List<Boolean> results = new ArrayList<>();

            for (Future<Boolean> future : futures) {

                results.add(
                        future.get(30, TimeUnit.SECONDS)
                );
            }

            return results;

        } finally {

            executor.shutdownNow();

            assertThat(
                    executor.awaitTermination(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();
        }
    }

    private void verifyPhotoConsistency(
            Long itemId,
            int expectedCount
    ) throws IOException {

        List<ItemPhoto> photos = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(itemId);

        assertThat(photos).hasSize(expectedCount);

        assertThat(
                photoRepository.countByItemId(itemId)
        ).isEqualTo(expectedCount);

        assertThat(
                physicalPhotoCount(itemId)
        ).isEqualTo(expectedCount);

        assertThat(photos)
                .extracting(ItemPhoto::getPhotoSlot)
                .doesNotHaveDuplicates();

        assertThat(photos)
                .extracting(ItemPhoto::getFileName)
                .doesNotHaveDuplicates();

        assertThat(photos)
                .extracting(ItemPhoto::getFilePath)
                .doesNotHaveDuplicates();

        for (int index = 0; index < photos.size(); index++) {

            ItemPhoto photo = photos.get(index);

            assertThat(photo.getItemId())
                    .isEqualTo(itemId);

            assertThat(photo.getPhotoSlot())
                    .isEqualTo(index + 1);

            Path path = storageRoot.resolve(
                    photo.getFilePath()
            );

            assertThat(path).isRegularFile();

            assertThat(Files.size(path))
                    .isEqualTo(photo.getFileSize());
        }
    }

    @ParameterizedTest
    @CsvSource({
        "0, 2, 2, 0",
        "0, 3, 3, 0",
        "0, 4, 3, 1",
        "0, 5, 3, 2",
        "0, 8, 3, 5",
        "1, 2, 2, 0",
        "1, 3, 2, 1",
        "1, 5, 2, 3",
        "2, 2, 1, 1",
        "2, 3, 1, 2",
        "2, 5, 1, 4",
        "3, 2, 0, 2",
        "3, 4, 0, 4"
    })
    @DisplayName("Eş zamanlı yüklemelerde üç fotoğraf sınırı korunmalı")
    void shouldEnforcePhotoLimitConcurrently(
            int existingCount,
            int requestCount,
            int expectedSuccess,
            int expectedFailure
    ) throws Exception {

        for (int index = 0; index < existingCount; index++) {
            upload(lost);
        }

        List<Long> itemIds = new ArrayList<>();

        for (int index = 0; index < requestCount; index++) {

            itemIds.add(lost.getId());
        }

        List<Boolean> results = executeUploads(itemIds);

        long successful = results.stream()
                .filter(Boolean.TRUE::equals)
                .count();

        long rejected = results.stream()
                .filter(Boolean.FALSE::equals)
                .count();

        assertThat(successful)
                .isEqualTo(expectedSuccess);

        assertThat(rejected)
                .isEqualTo(expectedFailure);

        assertThat(results).hasSize(requestCount);

        verifyPhotoConsistency(
                lost.getId(),
                existingCount + expectedSuccess
        );
    }

    @Test
    @DisplayName("Farklı ilanlara eş zamanlı fotoğraf yüklenebilmeli")
    void shouldUploadToDifferentItemsConcurrently()
            throws Exception {

        List<Long> itemIds = List.of(
                lost.getId(),
                found.getId(),
                lost.getId(),
                found.getId(),
                lost.getId(),
                found.getId()
        );

        List<Boolean> results = executeUploads(itemIds);

        assertThat(results)
                .hasSize(6)
                .containsOnly(true);

        verifyPhotoConsistency(lost.getId(), 3);

        verifyPhotoConsistency(found.getId(), 3);
    }

    @Test
    @DisplayName("Farklı ilanların fotoğraf sınırları bağımsız olmalı")
    void shouldEnforceIndependentLimits()
            throws Exception {

        upload(lost);
        upload(lost);

        List<Long> itemIds = List.of(
                lost.getId(),
                lost.getId(),
                lost.getId(),
                found.getId(),
                found.getId(),
                found.getId()
        );

        List<Boolean> results = executeUploads(itemIds);

        assertThat(
                results.stream()
                        .filter(Boolean.TRUE::equals)
                        .count()
        ).isEqualTo(4);

        assertThat(
                results.stream()
                        .filter(Boolean.FALSE::equals)
                        .count()
        ).isEqualTo(2);

        verifyPhotoConsistency(lost.getId(), 3);

        verifyPhotoConsistency(found.getId(), 3);
    }

    @Test
    @DisplayName("Dolu ilana eş zamanlı istekler mevcut dosyaları korumalı")
    void shouldPreserveExistingFilesWhenFull()
            throws Exception {

        upload(lost);
        upload(lost);
        upload(lost);

        List<String> before = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        List<Boolean> results = executeUploads(
                List.of(
                        lost.getId(),
                        lost.getId(),
                        lost.getId()
                )
        );

        assertThat(results)
                .hasSize(3)
                .containsOnly(false);

        List<String> after = photoRepository
                .findByItemIdOrderByPhotoSlotAsc(lost.getId())
                .stream()
                .map(ItemPhoto::getFilePath)
                .toList();

        assertThat(after).isEqualTo(before);

        verifyPhotoConsistency(lost.getId(), 3);
    }
}