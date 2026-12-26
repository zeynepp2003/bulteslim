package com.bulteslim.audit;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public record AuditLogResponse(

        Long id,
        Long actorId,
        AuditAction action,
        String entityType,
        Long entityId,
        Map<String, Object> oldValue,
        Map<String, Object> newValue,
        String description,
        Instant createdAt

) {

    private static final Set<String> ALLOWED_FIELDS =
            Set.of(
                    "role",
                    "active",
                    "status",
                    "itemType",
                    "version",
                    "automatic",
                    "itemId",
                    "claimId",
                    "recipientId"
            );

    public AuditLogResponse {

        oldValue = filterValues(oldValue);

        newValue = filterValues(newValue);
    }

    private static Map<String, Object> filterValues(
            Map<String, Object> values
    ) {

        if (values == null) {
            return null;
        }

        Map<String, Object> filtered = new HashMap<>();

        values.forEach((key, value) -> {

            if (ALLOWED_FIELDS.contains(key)
                    && isSupportedValue(value)) {

                filtered.put(key, value);
            }
        });

        return Map.copyOf(filtered);
    }

    private static boolean isSupportedValue(Object value) {

        return value instanceof String
                || value instanceof Number
                || value instanceof Boolean;
    }

    public static AuditLogResponse from(AuditLog log) {

        return new AuditLogResponse(
                log.getId(),
                log.getActorId(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getOldValue(),
                log.getNewValue(),
                log.getDescription(),
                log.getCreatedAt()
        );
    }
}