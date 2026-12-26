package com.bulteslim.exception;

public class ItemNotFoundException extends RuntimeException {

    public ItemNotFoundException() {
        super("İlan bulunamadı.");
    }
}