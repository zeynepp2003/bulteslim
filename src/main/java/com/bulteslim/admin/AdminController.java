package com.bulteslim.admin;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminUserService adminUserService;

    public AdminController(
            AdminUserService adminUserService
    ) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/users")
    public ResponseEntity<UserPageResponse> listUsers(
            @AuthenticationPrincipal UserResponse currentUser,
            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = ""
                            + AdminUserService.DEFAULT_PAGE_SIZE
            ) int size
    ) {

        UserPageResponse response =
                adminUserService.listUsers(
                        currentUser.id(),
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }
}