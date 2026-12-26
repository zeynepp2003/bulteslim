package com.bulteslim.admin;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

public record AdminUserResponse(

        Long id,
        String firstName,
        String lastName,
        String email,
        Role role,
        boolean active,
        long version

) {

    public static AdminUserResponse from(AppUser user) {

        return new AdminUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getVersion()
        );
    }
}