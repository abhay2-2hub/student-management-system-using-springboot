package com.sms.controller;

import com.sms.audit.AuditService;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import com.sms.dto.response.AuditLogDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.exception.BadRequestException;
import com.sms.mapper.EntityMapper;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for querying security and domain audit logs under {@code /api/hod/audit-logs}.
 */
@RestController
@RequestMapping("/api/hod/audit-logs")
@PreAuthorize("hasRole('HOD') and hasAuthority('PERM_AUDIT_READ')")
public class AuditController {

    private final AuditService auditService;
    private final EntityMapper entityMapper;

    public AuditController(AuditService auditService, EntityMapper entityMapper) {
        this.auditService = auditService;
        this.entityMapper = entityMapper;
    }

    @GetMapping
    public ItemsResponse<AuditLogDto> listAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "100") int limit) {
        AuditAction parsedAction = parseEnum(action, AuditAction.class, "action");
        AuditStatus parsedStatus = parseEnum(status, AuditStatus.class, "status");
        List<AuditLogDto> items = auditService.findRecent(parsedAction, parsedStatus, search, limit)
                .stream()
                .map(entityMapper::toAuditLogDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    private static <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid " + fieldName + ": " + raw);
        }
    }
}
