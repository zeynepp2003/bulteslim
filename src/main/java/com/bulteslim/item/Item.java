package com.bulteslim.item;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.Generated;

import com.bulteslim.exception.InvalidItemStateException;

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

    @Generated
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
        public void update(
            String title,
            String description,
            Long categoryId,
            Long locationId,
            LocalDate eventDate
    ) {

        requireActive();

        this.title = title.strip();
        this.description = description.strip();
        this.categoryId = categoryId;
        this.locationId = locationId;
        this.eventDate = eventDate;
    }

    public void close() {

        requireActive();

        if (itemType != ItemType.LOST) {

            throw new InvalidItemStateException(
                    "Yalnızca kayıp eşya ilanları kapatılabilir."
            );
        }

        this.status = ItemStatus.CLOSED;
    }

    public void removeByOwner() {

        requireActive();

        this.status = ItemStatus.REMOVED;
        this.removedBy = ownerId;
        this.removedAt = Instant.now();
        this.removalReason = null;
    }

    public void removeByStaff(
            Long staffId,
            String reason
    ) {

        if (status != ItemStatus.ACTIVE
                && status != ItemStatus.RECEIVED) {

            throw new InvalidItemStateException(
                    "Bu durumdaki ilan görevli tarafından kaldırılamaz."
            );
        }

        if (staffId == null || staffId <= 0) {

            throw new IllegalArgumentException(
                    "Geçerli bir görevli kimliği gereklidir."
            );
        }

        if (reason == null
                || reason.strip().length() < 10
                || reason.strip().length() > 500) {

            throw new IllegalArgumentException(
                    "Geçerli bir kaldırma gerekçesi gereklidir."
            );
        }

        this.status = ItemStatus.REMOVED;
        this.removedBy = staffId;
        this.removedAt = Instant.now();
        this.removalReason = reason.strip();
    }
        public void receive() {

        requireActive();

        if (itemType != ItemType.FOUND) {

            throw new InvalidItemStateException(
                    "Yalnızca bulunan eşyalar "
                            + "teslim alınabilir."
            );
        }

        this.status = ItemStatus.RECEIVED;
    }
        public void reserve() {

        if (itemType != ItemType.FOUND) {

            throw new InvalidItemStateException(
                    "Yalnızca bulunan eşyalar "
                            + "rezerve edilebilir."
            );
        }

        if (status != ItemStatus.RECEIVED) {

            throw new InvalidItemStateException(
                    "Yalnızca teslim alınmış eşyalar "
                            + "rezerve edilebilir."
            );
        }

        this.status = ItemStatus.RESERVED;
    }
        public void deliver() {

        if (itemType != ItemType.FOUND) {

            throw new InvalidItemStateException(
                    "Yalnızca bulunan eşyalar "
                            + "teslim edilebilir."
            );
        }

        if (status != ItemStatus.RESERVED) {

            throw new InvalidItemStateException(
                    "Yalnızca rezerve edilmiş eşyalar "
                            + "teslim edilebilir."
            );
        }

        this.status = ItemStatus.DELIVERED;
    }

    private void requireActive() {

        if (status != ItemStatus.ACTIVE) {

            throw new InvalidItemStateException(
                    "Yalnızca aktif ilanlar üzerinde "
                            + "bu işlem gerçekleştirilebilir."
            );
        }
    }
}