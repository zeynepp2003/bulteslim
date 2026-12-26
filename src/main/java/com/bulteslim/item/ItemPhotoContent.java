package com.bulteslim.item;

public record ItemPhotoContent(

        String contentType,
        byte[] content

) {

    public ItemPhotoContent {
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