package com.bulteslim.admin;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminUserService adminUserService;

    private final AdminUserManagementService managementService;

    public AdminController(
            AdminUserService adminUserService,
            AdminUserManagementService managementService
    ) {
        this.adminUserService = adminUserService;
        this.managementService = managementService;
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

    @PatchMapping(
            value = "/users/{id}/role",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AdminUserResponse> changeRole(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long userId,
            @RequestParam("version") Long version,
            @Valid @RequestBody ChangeRoleRequest request
    ) {

        AdminUserResponse response =
                managementService.changeRole(
                        currentUser.id(),
                        userId,
                        version,
                        request
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping(
            value = "/users/{id}/status",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AdminUserResponse> changeStatus(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long userId,
            @RequestParam("version") Long version,
            @Valid @RequestBody ChangeStatusRequest request
    ) {

        AdminUserResponse response =
                managementService.changeStatus(
                        currentUser.id(),
                        userId,
                        version,
                        request
                );

        return ResponseEntity.ok(response);
    }
}