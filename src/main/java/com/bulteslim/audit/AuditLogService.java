package com.bulteslim.audit;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.item.ItemStatus;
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
        public void logItemUpdate(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId,
            long previousVersion,
            long newVersion
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_UPDATED,
                "ITEM",
                itemId,
                Map.of("version", previousVersion),
                Map.of("version", newVersion),
                "İlan bilgileri güncellendi."
        );

        auditLogRepository.save(log);
    }

    public void logItemClosure(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_CLOSED,
                "ITEM",
                itemId,
                Map.of("status", ItemStatus.ACTIVE.name()),
                Map.of("status", ItemStatus.CLOSED.name()),
                "Kayıp eşya ilanı kapatıldı."
        );

        auditLogRepository.save(log);
    }

    public void logItemRemoval(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId,
            @NotNull ItemStatus previousStatus,
            String reason
    ) {

        Map<String, Object> newValue;

        if (reason == null) {

            newValue = Map.of(
                    "status", ItemStatus.REMOVED.name()
            );

        } else {

            newValue = Map.of(
                    "status", ItemStatus.REMOVED.name(),
                    "reason", reason
            );
        }

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_REMOVED,
                "ITEM",
                itemId,
                Map.of("status", previousStatus.name()),
                newValue,
                "İlan yayından kaldırıldı."
        );

        auditLogRepository.save(log);
    }
        public void logItemReceipt(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_RECEIVED,
                "ITEM",
                itemId,
                Map.of(
                        "status", "ACTIVE"
                ),
                Map.of(
                        "status", "RECEIVED"
                ),
                "Bulunan eşya görevli tarafından teslim alındı."
        );

        auditLogRepository.save(log);
    }
        public void logClaimCreation(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long claimId,
            @NotNull @Positive Long itemId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.CLAIM_CREATED,
                "CLAIM",
                claimId,
                null,
                Map.of(
                        "itemId", itemId,
                        "status", "PENDING"
                ),
                "Teslim talebi oluşturuldu."
        );

        auditLogRepository.save(log);
    }

    public void logClaimCancellation(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long claimId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.CLAIM_CANCELLED,
                "CLAIM",
                claimId,
                Map.of(
                        "status", "PENDING"
                ),
                Map.of(
                        "status", "CANCELLED"
                ),
                "Teslim talebi öğrenci tarafından iptal edildi."
        );

        auditLogRepository.save(log);
    }
        public void logClaimApproval(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long claimId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.CLAIM_APPROVED,
                "CLAIM",
                claimId,
                Map.of("status", "PENDING"),
                Map.of("status", "APPROVED"),
                "Teslim talebi görevli tarafından onaylandı."
        );

        auditLogRepository.save(log);
    }

    public void logClaimRejection(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long claimId,
            boolean automatic
    ) {

        String description = automatic
                ? "Teslim talebi otomatik olarak reddedildi."
                : "Teslim talebi görevli tarafından reddedildi.";

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.CLAIM_REJECTED,
                "CLAIM",
                claimId,
                Map.of("status", "PENDING"),
                Map.of(
                        "status", "REJECTED",
                        "automatic", automatic
                ),
                description
        );

        auditLogRepository.save(log);
    }

    public void logItemReservation(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_STATUS_CHANGED,
                "ITEM",
                itemId,
                Map.of("status", "RECEIVED"),
                Map.of("status", "RESERVED"),
                "Eşya onaylanan teslim talebi için rezerve edildi."
        );

        auditLogRepository.save(log);
    }
        public void logDeliveryCompletion(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long deliveryId,
            @NotNull @Positive Long itemId,
            @NotNull @Positive Long claimId,
            @NotNull @Positive Long recipientId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.DELIVERY_COMPLETED,
                "DELIVERY",
                deliveryId,
                null,
                Map.of(
                        "itemId", itemId,
                        "claimId", claimId,
                        "recipientId", recipientId
                ),
                "Eşya hak sahibi öğrenciye teslim edildi."
        );

        auditLogRepository.save(log);
    }

    public void logClaimCompletion(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long claimId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.CLAIM_COMPLETED,
                "CLAIM",
                claimId,
                Map.of("status", "APPROVED"),
                Map.of("status", "COMPLETED"),
                "Fiziksel teslim sonrasında talep tamamlandı."
        );

        auditLogRepository.save(log);
    }

    public void logItemDelivery(
            @NotNull @Positive Long actorId,
            @NotNull @Positive Long itemId
    ) {

        AuditLog log = new AuditLog(
                actorId,
                AuditAction.ITEM_STATUS_CHANGED,
                "ITEM",
                itemId,
                Map.of("status", "RESERVED"),
                Map.of("status", "DELIVERED"),
                "Eşyanın fiziksel teslim işlemi tamamlandı."
        );

        auditLogRepository.save(log);
    }
}