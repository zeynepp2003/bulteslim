package com.bulteslim.audit;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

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
}