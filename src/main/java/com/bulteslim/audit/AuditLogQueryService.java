package com.bulteslim.audit;

import java.util.Locale;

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

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Service
@Validated
@Transactional(readOnly = true)
public class AuditLogQueryService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;

    private final UserRepository userRepository;

    public AuditLogQueryService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository
    ) {

        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    public AuditLogPageResponse listLogs(
            @NotNull @Positive Long adminId,
            @Positive Long actorId,
            AuditAction action,
            @Pattern(
                    regexp = "(?i)(USER|ITEM|CLAIM|DELIVERY)",
                    message = "Geçersiz kayıt türü."
            )
            String entityType,
            @Positive Long entityId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyAdministrator(adminId);

        String normalizedType = entityType == null
                ? null
                : entityType.toUpperCase(Locale.ROOT);

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<AuditLog> logs = auditLogRepository.search(
                actorId,
                action,
                normalizedType,
                entityId,
                pageable
        );

        return AuditLogPageResponse.from(
                logs.map(AuditLogResponse::from)
        );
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
                "Denetim kayıtlarını görüntülemek için "
                        + "aktif yönetici yetkisi gereklidir."
        );
    }
}