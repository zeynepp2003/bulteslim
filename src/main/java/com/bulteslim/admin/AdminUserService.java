package com.bulteslim.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
public class AdminUserService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;

    public AdminUserService(
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserPageResponse listUsers(
            @NotNull @Positive Long adminId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyAdministrator(adminId);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Direction.ASC,
                        "id"
                )
        );

        Page<AppUser> users = userRepository.findAll(
                pageRequest
        );

        Page<UserResponse> responses = users.map(
                UserResponse::from
        );

        return UserPageResponse.from(responses);
    }

    private void verifyAdministrator(Long adminId) {

        AppUser administrator = userRepository
                .findById(adminId)
                .orElseThrow(this::accessDenied);

        if (!administrator.isActive()
                || administrator.getRole() != Role.ADMIN) {
            throw accessDenied();
        }
    }

    private AccessDeniedException accessDenied() {

        return new AccessDeniedException(
                "Bu işlem için yönetici yetkisi gereklidir."
        );
    }
}