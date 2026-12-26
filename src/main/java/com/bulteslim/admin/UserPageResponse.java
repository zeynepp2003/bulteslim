package com.bulteslim.admin;

import java.util.List;

import org.springframework.data.domain.Page;

import com.bulteslim.user.UserResponse;

public record UserPageResponse(

        List<UserResponse> content,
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
            Page<UserResponse> users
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