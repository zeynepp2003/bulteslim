package com.bulteslim.delivery;

import java.time.Instant;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Immutable;
import org.hibernate.generator.EventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "deliveries")
public class Delivery {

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
            name = "claim_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private Long claimId;

    @Column(
            name = "recipient_id",
            nullable = false,
            updatable = false
    )
    private Long recipientId;

    @Column(
            name = "delivered_by",
            nullable = false,
            updatable = false
    )
    private Long deliveredBy;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "delivered_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant deliveredAt;

    @Column(
            name = "notes",
            length = 500,
            updatable = false
    )
    private String notes;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected Delivery() {
        // JPA tarafından kullanılır.
    }

    public Delivery(
            Long itemId,
            Long claimId,
            Long recipientId,
            Long deliveredBy,
            String notes
    ) {

        this.itemId = itemId;
        this.claimId = claimId;
        this.recipientId = recipientId;
        this.deliveredBy = deliveredBy;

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

    public Long getClaimId() {
        return claimId;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public Long getDeliveredBy() {
        return deliveredBy;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}