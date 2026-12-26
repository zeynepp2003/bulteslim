package com.bulteslim.audit;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.user.Role;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
@Transactional(propagation = Propagation.MANDATORY)
public class AuditLogService {

    private static final String USER_ENTITY = "USER";

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(
            AuditLogRepository auditLogRepository
    ) {
        this.auditLogRepository = auditLogRepository;
    }

    public void logUserRegistration(
            @NotNull @Positive Long userId
    ) {

        AuditLog log = new AuditLog(
                userId,
                AuditAction.USER_REGISTERED,
                USER_ENTITY,
                userId,
                null,
                Map.of(
                        "role", Role.STUDENT.name(),
                        "active", true
                ),
                "Kullanıcı kaydı oluşturuldu."
        );

        auditLogRepository.save(log);
    }

    public void logRoleChange(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long userId,
            @NotNull Role previousRole,
            @NotNull Role newRole
    ) {

        if (previousRole == newRole) {
            return;
        }

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.USER_ROLE_CHANGED,
                USER_ENTITY,
                userId,
                Map.of("role", previousRole.name()),
                Map.of("role", newRole.name()),
                "Kullanıcı rolü değiştirildi."
        );

        auditLogRepository.save(log);
    }

    public void logAccountStatusChange(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long userId,
            boolean previousStatus,
            boolean newStatus
    ) {

        if (previousStatus == newStatus) {
            return;
        }

        AuditAction action = newStatus
                ? AuditAction.USER_ACTIVATED
                : AuditAction.USER_DEACTIVATED;

        String description = newStatus
                ? "Kullanıcı hesabı aktifleştirildi."
                : "Kullanıcı hesabı pasifleştirildi.";

        AuditLog log = new AuditLog(
                actorId,
                action,
                USER_ENTITY,
                userId,
                Map.of("active", previousStatus),
                Map.of("active", newStatus),
                description
        );

        auditLogRepository.save(log);
    }
        public void logItemCreation(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId,
            @NotNull String itemType
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_CREATED,
                "ITEM",
                itemId,
                null,
                Map.of(
                        "itemType", itemType,
                        "status", "ACTIVE"
                ),
                "Eşya ilanı oluşturuldu."
        );

        auditLogRepository.save(log);
    }
}