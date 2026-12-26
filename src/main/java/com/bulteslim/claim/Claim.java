package com.bulteslim.claim;

import java.time.Instant;

import org.hibernate.annotations.DynamicUpdate;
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
@Table(name = "claims")
@DynamicUpdate
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "item_id",
            nullable = false,
            updatable = false
    )
    private Long itemId;

    @Column(
            name = "claimant_id",
            nullable = false,
            updatable = false
    )
    private Long claimantId;

    @Column(
            name = "ownership_description",
            nullable = false,
            updatable = false,
            columnDefinition = "TEXT"
    )
    private String ownershipDescription;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    private ClaimStatus status = ClaimStatus.PENDING;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    @Generated(event = EventType.INSERT)
@Column(
        name = "updated_at",
        nullable = false,
        insertable = false,
        updatable = false
)
private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected Claim() {
        // JPA tarafından kullanılır.
    }

    public Claim(
            Long itemId,
            Long claimantId,
            String ownershipDescription
    ) {

        this.itemId = itemId;
        this.claimantId = claimantId;
        this.ownershipDescription =
                ownershipDescription.strip();
    }

    public Long getId() {
        return id;
    }

    public Long getItemId() {
        return itemId;
    }

    public Long getClaimantId() {
        return claimantId;
    }

    public String getOwnershipDescription() {
        return ownershipDescription;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Long getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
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

    public void approve(Long staffId) {

        requirePending();

        this.status = ClaimStatus.APPROVED;
        this.reviewedBy = staffId;
        this.reviewedAt = Instant.now();
    }

    public void reject(
            Long staffId,
            String reason
    ) {

        requirePending();

        String normalizedReason = reason.strip();

        this.status = ClaimStatus.REJECTED;
        this.reviewedBy = staffId;
        this.reviewedAt = Instant.now();
        this.rejectionReason = normalizedReason;
    }

    public void cancel() {

        requirePending();

        this.status = ClaimStatus.CANCELLED;
        this.cancelledAt = Instant.now();
    }

    public void complete() {

        if (status != ClaimStatus.APPROVED) {

            throw new IllegalStateException(
                    "Yalnızca onaylanmış talepler "
                            + "tamamlanabilir."
            );
        }

        this.status = ClaimStatus.COMPLETED;
    }

    private void requirePending() {

        if (status != ClaimStatus.PENDING) {

            throw new IllegalStateException(
                    "Talep beklemede olmalıdır."
            );
        }
    }
}