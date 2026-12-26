package com.bulteslim.storage;

public record ValidatedPhoto(

        String extension,
        String contentType,
        byte[] content

) {

    public ValidatedPhoto {
        content = content.clone();
    }

    @Override
    public byte[] content() {
        return content.clone();
    }

    public long size() {
        return content.length;
    }
}