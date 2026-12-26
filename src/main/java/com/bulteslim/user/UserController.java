package com.bulteslim.user;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @AuthenticationPrincipal UserResponse currentUser
    ) {

        return ResponseEntity.ok(currentUser);
    }

    @PutMapping(
            value = "/me",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal UserResponse currentUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {

        UserResponse response = userService.updateProfile(
                currentUser.id(),
                request
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping(
            value = "/me/password",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal UserResponse currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {

        userService.changePassword(
                currentUser.id(),
                request
        );

        return ResponseEntity.noContent().build();
    }
}