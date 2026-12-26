package com.bulteslim.delivery;

import java.time.Instant;

public record DeliveryResponse(

        Long id,
        Long itemId,
        Long claimId,
        Long recipientId,
        Long deliveredBy,
        Instant deliveredAt,
        String notes,
        Instant createdAt

) {

    public static DeliveryResponse from(
            Delivery delivery
    ) {

        return new DeliveryResponse(
                delivery.getId(),
                delivery.getItemId(),
                delivery.getClaimId(),
                delivery.getRecipientId(),
                delivery.getDeliveredBy(),
                delivery.getDeliveredAt(),
                delivery.getNotes(),
                delivery.getCreatedAt()
        );
    }
}