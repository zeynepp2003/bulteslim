package com.bulteslim.audit;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

@RestController
@RequestMapping("/api/admin/audit-logs")
public class AuditLogController {

    private final AuditLogQueryService queryService;

    public AuditLogController(
            AuditLogQueryService queryService
    ) {

        this.queryService = queryService;
    }

    @GetMapping
    public ResponseEntity<AuditLogPageResponse> listLogs(
            @AuthenticationPrincipal UserResponse currentUser,

            @RequestParam(
                    name = "actorId",
                    required = false
            ) Long actorId,

            @RequestParam(
                    name = "action",
                    required = false
            ) AuditAction action,

            @RequestParam(
                    name = "entityType",
                    required = false
            ) String entityType,

            @RequestParam(
                    name = "entityId",
                    required = false
            ) Long entityId,

            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,

            @RequestParam(
                    name = "size",
                    defaultValue = ""
                            + AuditLogQueryService.DEFAULT_PAGE_SIZE
            ) int size
    ) {

        AuditLogPageResponse response =
                queryService.listLogs(
                        currentUser.id(),
                        actorId,
                        action,
                        entityType,
                        entityId,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }
}