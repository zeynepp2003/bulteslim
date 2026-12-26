package com.bulteslim.item;

import java.util.List;

import org.springframework.data.domain.Page;

public record ItemPageResponse(

        List<ItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last

) {

    public ItemPageResponse {

        content = List.copyOf(content);
    }

    public static ItemPageResponse from(
            Page<ItemResponse> items
    ) {

        return new ItemPageResponse(
                items.getContent(),
                items.getNumber(),
                items.getSize(),
                items.getTotalElements(),
                items.getTotalPages(),
                items.isFirst(),
                items.isLast()
        );
    }
}