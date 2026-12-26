package com.bulteslim.audit;

import java.time.Instant;
import java.util.Map;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_id", updatable = false)
    private Long actorId;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "action",
            nullable = false,
            updatable = false,
            length = 100
    )
    private AuditAction action;

    @Column(
            name = "entity_type",
            nullable = false,
            updatable = false,
            length = 50
    )
    private String entityType;

    @Column(
            name = "entity_id",
            nullable = false,
            updatable = false
    )
    private Long entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "old_value",
            columnDefinition = "jsonb",
            updatable = false
    )
    private Map<String, Object> oldValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "new_value",
            columnDefinition = "jsonb",
            updatable = false
    )
    private Map<String, Object> newValue;

    @Column(
            name = "description",
            length = 500,
            updatable = false
    )
    private String description;

    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected AuditLog() {
        // JPA tarafından kullanılır.
    }

    AuditLog(
            Long actorId,
            AuditAction action,
            String entityType,
            Long entityId,
            Map<String, Object> oldValue,
            Map<String, Object> newValue,
            String description
    ) {

        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;

        this.oldValue = oldValue == null
                ? null
                : Map.copyOf(oldValue);

        this.newValue = newValue == null
                ? null
                : Map.copyOf(newValue);

        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public Long getActorId() {
        return actorId;
    }

    public AuditAction getAction() {
        return action;
    }

    public String getEntityType() {
        return entityType;
    }

    public Long getEntityId() {
        return entityId;
    }

    public Map<String, Object> getOldValue() {

        return oldValue == null
                ? null
                : Map.copyOf(oldValue);
    }

    public Map<String, Object> getNewValue() {

        return newValue == null
                ? null
                : Map.copyOf(newValue);
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}