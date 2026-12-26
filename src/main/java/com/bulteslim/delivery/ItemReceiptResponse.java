package com.bulteslim.delivery;

import java.time.Instant;

import com.bulteslim.item.ItemStatus;

public record ItemReceiptResponse(

        Long id,
        Long itemId,
        Long receivedBy,
        Instant receivedAt,
        String notes,
        Instant createdAt,
        ItemStatus status

) {

    public static ItemReceiptResponse from(
            ItemReceipt receipt,
            ItemStatus status
    ) {

        return new ItemReceiptResponse(
                receipt.getId(),
                receipt.getItemId(),
                receipt.getReceivedBy(),
                receipt.getReceivedAt(),
                receipt.getNotes(),
                receipt.getCreatedAt(),
                status
        );
    }
}