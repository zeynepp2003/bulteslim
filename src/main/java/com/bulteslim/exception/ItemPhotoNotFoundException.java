package com.bulteslim.exception;

public class ItemPhotoNotFoundException extends RuntimeException {

    public ItemPhotoNotFoundException() {
        super("İlan fotoğrafı bulunamadı.");
    }
}