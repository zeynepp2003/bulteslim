package com.bulteslim.delivery;

import java.util.List;

import org.springframework.data.domain.Page;

public record DeliveryPageResponse(

        List<DeliveryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last

) {

    public DeliveryPageResponse {

        content = List.copyOf(content);
    }

    public static DeliveryPageResponse from(
            Page<DeliveryResponse> deliveries
    ) {

        return new DeliveryPageResponse(
                deliveries.getContent(),
                deliveries.getNumber(),
                deliveries.getSize(),
                deliveries.getTotalElements(),
                deliveries.getTotalPages(),
                deliveries.isFirst(),
                deliveries.isLast()
        );
    }
}