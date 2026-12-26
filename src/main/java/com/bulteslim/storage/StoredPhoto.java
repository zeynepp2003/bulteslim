package com.bulteslim.storage;

public record StoredPhoto(

        String fileName,
        String filePath,
        String contentType,
        long fileSize

) {
}