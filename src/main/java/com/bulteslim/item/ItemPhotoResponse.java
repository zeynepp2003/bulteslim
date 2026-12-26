package com.bulteslim.item;

import java.time.Instant;

public record ItemPhotoResponse(

        Long id,
        Long itemId,
        int photoSlot,
        String contentType,
        long fileSize,
        Instant uploadedAt

) {

    public static ItemPhotoResponse from(ItemPhoto photo) {

        return new ItemPhotoResponse(
                photo.getId(),
                photo.getItemId(),
                photo.getPhotoSlot(),
                photo.getContentType(),
                photo.getFileSize(),
                photo.getUploadedAt()
        );
    }
}