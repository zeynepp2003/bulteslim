package com.bulteslim.user;

public record UserResponse(

        Long id,
        String firstName,
        String lastName,
        String email,
        Role role,
        boolean active

) {

    public static UserResponse from(AppUser user) {

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.isActive()
        );
    }
}