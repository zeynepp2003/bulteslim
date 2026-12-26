package com.bulteslim.item;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.exception.ItemPhotoNotFoundException;
import com.bulteslim.storage.FileStorageException;
import com.bulteslim.storage.FileStorageService;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
@Transactional(readOnly = true)
public class ItemPhotoQueryService {

    private final ItemQueryService itemQueryService;

    private final ItemPhotoRepository photoRepository;

    private final FileStorageService storageService;

    public ItemPhotoQueryService(
            ItemQueryService itemQueryService,
            ItemPhotoRepository photoRepository,
            FileStorageService storageService
    ) {
        this.itemQueryService = itemQueryService;
        this.photoRepository = photoRepository;
        this.storageService = storageService;
    }

    public List<ItemPhotoResponse> listPhotos(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId
    ) {

        itemQueryService.getItem(userId, itemId);

        return photoRepository
                .findByItemIdOrderByPhotoSlotAsc(itemId)
                .stream()
                .map(ItemPhotoResponse::from)
                .toList();
    }

    public ItemPhotoContent getPhoto(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId,
            @NotNull @Positive Long photoId
    ) {

        itemQueryService.getItem(userId, itemId);

        ItemPhoto photo = photoRepository
                .findByIdAndItemId(photoId, itemId)
                .orElseThrow(ItemPhotoNotFoundException::new);

        byte[] content = storageService.read(
                itemId,
                photo.getFileName()
        );

        if (content.length != photo.getFileSize()) {

            throw new FileStorageException(
                    "Fotoğraf dosya boyutu kayıtla uyuşmuyor."
            );
        }

        return new ItemPhotoContent(
                photo.getContentType(),
                content
        );
    }
}