package com.bulteslim.admin;

import java.util.List;

import org.springframework.data.domain.Page;


public record UserPageResponse(

        List<AdminUserResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last

) {

    public UserPageResponse {
        content = List.copyOf(content);
    }

    public static UserPageResponse from(
            Page<AdminUserResponse> users
    ) {

        return new UserPageResponse(
                users.getContent(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages(),
                users.isFirst(),
                users.isLast()
        );
    }
}