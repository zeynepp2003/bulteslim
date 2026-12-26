package com.bulteslim.audit;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository
        extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog auditLog);

    Optional<AuditLog> findById(Long id);

    Page<AuditLog> findAll(Pageable pageable);

    Page<AuditLog> findByActorId(
            Long actorId,
            Pageable pageable
    );

    Page<AuditLog> findByAction(
            AuditAction action,
            Pageable pageable
    );

    Page<AuditLog> findByEntityTypeAndEntityId(
            String entityType,
            Long entityId,
            Pageable pageable
    );

    long count();

    long countByAction(AuditAction action);

    long countByActorId(Long actorId);

    long countByEntityTypeAndEntityId(
            String entityType,
            Long entityId
    );
        @Query("""
            SELECT a
            FROM AuditLog a
            WHERE (:actorId IS NULL OR a.actorId = :actorId)
            AND (:action IS NULL OR a.action = :action)
            AND (
                :entityType IS NULL
                OR a.entityType = :entityType
            )
            AND (
                :entityId IS NULL
                OR a.entityId = :entityId
            )
            """)
    Page<AuditLog> search(
            @Param("actorId") Long actorId,
            @Param("action") AuditAction action,
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId,
            Pageable pageable
    );
}