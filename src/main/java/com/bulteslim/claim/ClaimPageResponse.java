package com.bulteslim.claim;

import java.util.List;

import org.springframework.data.domain.Page;

public record ClaimPageResponse(

        List<ClaimResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last

) {

    public ClaimPageResponse {

        content = List.copyOf(content);
    }

    public static ClaimPageResponse from(
            Page<ClaimResponse> claims
    ) {

        return new ClaimPageResponse(
                claims.getContent(),
                claims.getNumber(),
                claims.getSize(),
                claims.getTotalElements(),
                claims.getTotalPages(),
                claims.isFirst(),
                claims.isLast()
        );
    }
}