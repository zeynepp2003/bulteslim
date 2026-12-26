package com.bulteslim.audit;

import java.util.List;

import org.springframework.data.domain.Page;

public record AuditLogPageResponse(

        List<AuditLogResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last

) {

    public AuditLogPageResponse {

        content = List.copyOf(content);
    }

    public static AuditLogPageResponse from(
            Page<AuditLogResponse> logs
    ) {

        return new AuditLogPageResponse(
                logs.getContent(),
                logs.getNumber(),
                logs.getSize(),
                logs.getTotalElements(),
                logs.getTotalPages(),
                logs.isFirst(),
                logs.isLast()
        );
    }
}