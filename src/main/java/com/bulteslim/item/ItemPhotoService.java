package com.bulteslim.item;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.storage.FileStorageException;
import com.bulteslim.storage.FileStorageService;
import com.bulteslim.storage.FileValidationService;
import com.bulteslim.storage.StoredPhoto;
import com.bulteslim.storage.ValidatedPhoto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
public class ItemPhotoService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ItemPhotoService.class);

    public static final int MAX_PHOTO_COUNT = 3;

    private final ItemRepository itemRepository;

    private final ItemPhotoRepository photoRepository;

    private final FileValidationService validationService;

    private final FileStorageService storageService;

    private final JdbcTemplate jdbcTemplate;

    public ItemPhotoService(
            ItemRepository itemRepository,
            ItemPhotoRepository photoRepository,
            FileValidationService validationService,
            FileStorageService storageService,
            JdbcTemplate jdbcTemplate
    ) {
        this.itemRepository = itemRepository;
        this.photoRepository = photoRepository;
        this.validationService = validationService;
        this.storageService = storageService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public ItemPhotoResponse uploadPhoto(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId,
            MultipartFile file
    ) {

        verifyStudent(userId);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        verifyOwnership(item, userId);

        verifyEditable(item);

        int slot = findAvailableSlot(itemId);

        ValidatedPhoto validated =
                validationService.validate(file);

        StoredPhoto stored = storageService.store(
                itemId,
                validated
        );

        registerRollbackCleanup(itemId, stored);

        ItemPhoto photo = new ItemPhoto(
                itemId,
                slot,
                stored.fileName(),
                stored.contentType(),
                stored.fileSize()
        );

        ItemPhoto saved = photoRepository.saveAndFlush(photo);

        return ItemPhotoResponse.from(saved);
    }

    private void verifyStudent(Long userId) {

        boolean authorized = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STUDENT'
                FOR SHARE
                """,
                Long.class,
                userId
        ).isEmpty();

        if (!authorized) {

            throw new AccessDeniedException(
                    "Fotoğraf yüklemek için aktif öğrenci "
                            + "yetkisi gereklidir."
            );
        }
    }

    private void verifyOwnership(
            Item item,
            Long userId
    ) {

        if (!item.getOwnerId().equals(userId)) {

            throw new AccessDeniedException(
                    "Yalnızca kendi ilanlarınıza "
                            + "fotoğraf yükleyebilirsiniz."
            );
        }
    }

    private void verifyEditable(Item item) {

        if (item.getStatus() != ItemStatus.ACTIVE) {

            throw new InvalidItemStateException(
                    "Yalnızca aktif ilanlara "
                            + "fotoğraf yüklenebilir."
            );
        }
    }

    private int findAvailableSlot(Long itemId) {

        List<ItemPhoto> photos =
                photoRepository.findByItemIdOrderByPhotoSlotAsc(
                        itemId
                );

        Set<Integer> occupiedSlots = photos.stream()
                .map(ItemPhoto::getPhotoSlot)
                .collect(Collectors.toSet());

        for (int slot = 1; slot <= MAX_PHOTO_COUNT; slot++) {

            if (!occupiedSlots.contains(slot)) {
                return slot;
            }
        }

        throw new InvalidItemStateException(
                "Bir ilana en fazla 3 fotoğraf yüklenebilir."
        );
    }

    private void registerRollbackCleanup(
            Long itemId,
            StoredPhoto stored
    ) {

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCompletion(int status) {

                                if (status == STATUS_ROLLED_BACK) {

                                    deleteAfterRollback(
                                            itemId,
                                            stored
                                    );
                                }
                            }
                        }
                );
    }

    private void deleteAfterRollback(
            Long itemId,
            StoredPhoto stored
    ) {

        try {

            storageService.delete(
                    itemId,
                    stored.fileName()
            );

        } catch (FileStorageException exception) {

            LOGGER.error(
                    "Rollback sonrasında fotoğraf "
                            + "temizlenemedi. İlan kimliği: {}",
                    itemId,
                    exception
            );
        }
    }
}