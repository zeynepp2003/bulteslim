package com.bulteslim.item;

import java.time.Instant;

import org.hibernate.annotations.Generated;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "item_photos")
public class ItemPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "item_id", nullable = false,
            updatable = false)
    private Long itemId;

    @Column(name = "photo_slot", nullable = false,
            updatable = false)
    private int photoSlot;

    @Column(name = "file_name", nullable = false,
            updatable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false,
            updatable = false, unique = true, length = 500)
    private String filePath;

    @Column(name = "content_type", nullable = false,
            updatable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false,
            updatable = false)
    private long fileSize;

    @Generated
    @Column(name = "uploaded_at", nullable = false,
            insertable = false, updatable = false)
    private Instant uploadedAt;

    protected ItemPhoto() {
        // JPA tarafından kullanılır.
    }

    public ItemPhoto(
            Long itemId,
            int photoSlot,
            String fileName,
            String contentType,
            long fileSize
    ) {
        this.itemId = itemId;
        this.photoSlot = photoSlot;
        this.fileName = fileName;
        this.filePath = "items/" + itemId + "/" + fileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
    }

    public Long getId() {
        return id;
    }

    public Long getItemId() {
        return itemId;
    }

    public int getPhotoSlot() {
        return photoSlot;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}