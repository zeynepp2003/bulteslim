package com.bulteslim.item;

import java.time.Instant;
import java.time.LocalDate;

public record ItemResponse(

        Long id,
        String itemNumber,
        String title,
        String description,
        ItemType itemType,
        ItemStatus status,
        Long categoryId,
        Long locationId,
        LocalDate eventDate,
        Instant createdAt,
        Instant updatedAt,
        long version

) {

    public static ItemResponse from(Item item) {

        return new ItemResponse(
                item.getId(),
                item.getItemNumber(),
                item.getTitle(),
                item.getDescription(),
                item.getItemType(),
                item.getStatus(),
                item.getCategoryId(),
                item.getLocationId(),
                item.getEventDate(),
                item.getCreatedAt(),
                item.getUpdatedAt(),
                item.getVersion()
        );
    }
}