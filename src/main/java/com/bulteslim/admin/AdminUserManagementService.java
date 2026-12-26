package com.bulteslim.admin;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.StaleUserVersionException;
import com.bulteslim.exception.UserNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Service
@Validated
public class AdminUserManagementService {

    private final UserRepository userRepository;

    private final AuditLogService auditLogService;

    public AdminUserManagementService(
            UserRepository userRepository,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AdminUserResponse changeRole(
            @NotNull @Positive Long adminId,
            @NotNull @Positive Long userId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid ChangeRoleRequest request
    ) {

        verifyAdministrator(adminId);

        if (adminId.equals(userId)) {
            throw new AccessDeniedException(
                    "Kendi rolünüzü değiştiremezsiniz."
            );
        }

        AppUser user = findUser(userId);

        if (user.getRole() == Role.ADMIN) {
            throw new AccessDeniedException(
                    "Yönetici rolü değiştirilemez."
            );
        }

        if (request.role() != Role.STUDENT
                && request.role() != Role.STAFF) {

            throw new AccessDeniedException(
                    "Bu rol atanamaz."
            );
        }

        verifyVersion(user, expectedVersion);

        Role previousRole = user.getRole();

        if (previousRole == request.role()) {
            return AdminUserResponse.from(user);
        }

        user.changeRole(request.role());

        AppUser updatedUser =
                userRepository.saveAndFlush(user);

        auditLogService.logRoleChange(
                adminId,
                userId,
                previousRole,
                updatedUser.getRole()
        );

        return AdminUserResponse.from(updatedUser);
    }

    @Transactional
    public AdminUserResponse changeStatus(
            @NotNull @Positive Long adminId,
            @NotNull @Positive Long userId,
            @NotNull @PositiveOrZero Long expectedVersion,
            @NotNull @Valid ChangeStatusRequest request
    ) {

        verifyAdministrator(adminId);

        if (adminId.equals(userId) && !request.active()) {
            throw new AccessDeniedException(
                    "Kendi hesabınızı pasifleştiremezsiniz."
            );
        }

        AppUser user = findUser(userId);

        verifyVersion(user, expectedVersion);

        boolean previousStatus = user.isActive();

        if (previousStatus == request.active()) {
            return AdminUserResponse.from(user);
        }

        if (request.active()) {
            user.activate();
        } else {
            user.deactivate();
        }

        AppUser updatedUser =
                userRepository.saveAndFlush(user);

        auditLogService.logAccountStatusChange(
                adminId,
                userId,
                previousStatus,
                updatedUser.isActive()
        );

        return AdminUserResponse.from(updatedUser);
    }

    private AppUser findUser(Long userId) {

        return userRepository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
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

    private void verifyVersion(
            AppUser user,
            Long expectedVersion
    ) {

        if (user.getVersion() != expectedVersion) {
            throw new StaleUserVersionException();
        }
    }

    private AccessDeniedException accessDenied() {

        return new AccessDeniedException(
                "Bu işlem için yönetici yetkisi gereklidir."
        );
    }
}