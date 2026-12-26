package com.bulteslim.claim;

import java.time.Instant;

public record ClaimResponse(

        Long id,
        Long itemId,
        Long claimantId,
        String ownershipDescription,
        ClaimStatus status,
        String rejectionReason,
        Long reviewedBy,
        Instant reviewedAt,
        Instant cancelledAt,
        Instant createdAt,
        Instant updatedAt,
        long version

) {

    public static ClaimResponse from(Claim claim) {

        return new ClaimResponse(
                claim.getId(),
                claim.getItemId(),
                claim.getClaimantId(),
                claim.getOwnershipDescription(),
                claim.getStatus(),
                claim.getRejectionReason(),
                claim.getReviewedBy(),
                claim.getReviewedAt(),
                claim.getCancelledAt(),
                claim.getCreatedAt(),
                claim.getUpdatedAt(),
                claim.getVersion()
        );
    }
}