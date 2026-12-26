package com.bulteslim.delivery;

import java.time.Instant;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "item_receipts")
public class ItemReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "item_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private Long itemId;

    @Column(
            name = "received_by",
            nullable = false,
            updatable = false
    )
    private Long receivedBy;

    @Generated
    @Column(
            name = "received_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant receivedAt;

    @Column(
            name = "notes",
            length = 500,
            updatable = false
    )
    private String notes;

    @Generated
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected ItemReceipt() {
        // JPA tarafından kullanılır.
    }

    public ItemReceipt(
            Long itemId,
            Long receivedBy,
            String notes
    ) {

        this.itemId = itemId;
        this.receivedBy = receivedBy;

        this.notes = notes == null || notes.isBlank()
                ? null
                : notes.strip();
    }

    public Long getId() {
        return id;
    }

    public Long getItemId() {
        return itemId;
    }

    public Long getReceivedBy() {
        return receivedBy;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}