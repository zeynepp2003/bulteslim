package com.bulteslim.item;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Generated
    @Column(name = "item_number", nullable = false,
            insertable = false, updatable = false,
            length = 30)
    private String itemNumber;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Column(name = "description", nullable = false,
            columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false,
            updatable = false, length = 20)
    private ItemType itemType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "location_id", nullable = false)
    private Long locationId;

    @Column(name = "owner_id", nullable = false,
            updatable = false)
    private Long ownerId;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "removal_reason", length = 500)
    private String removalReason;

    @Column(name = "removed_by")
    private Long removedBy;

    @Column(name = "removed_at")
    private Instant removedAt;

    @Generated
    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected Item() {
        // JPA tarafından kullanılır.
    }

    public Item(
            String title,
            String description,
            ItemType itemType,
            Long categoryId,
            Long locationId,
            Long ownerId,
            LocalDate eventDate
    ) {
        this.title = title.strip();
        this.description = description.strip();
        this.itemType = itemType;
        this.categoryId = categoryId;
        this.locationId = locationId;
        this.ownerId = ownerId;
        this.eventDate = eventDate;
    }

    public Long getId() {
        return id;
    }

    public String getItemNumber() {
        return itemNumber;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ItemType getItemType() {
        return itemType;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public Long getLocationId() {
        return locationId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public String getRemovalReason() {
        return removalReason;
    }

    public Long getRemovedBy() {
        return removedBy;
    }

    public Instant getRemovedAt() {
        return removedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}