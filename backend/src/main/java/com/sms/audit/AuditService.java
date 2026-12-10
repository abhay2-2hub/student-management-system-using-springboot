package com.sms.audit;

import com.sms.domain.entity.AuditLog;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import java.util.List;

public interface AuditService {

    void record(AuditAction action, AuditStatus status, String resourceType, String resourceId, String details);

    void recordSecurityEvent(
            Long actorId,
            String actorEmail,
            String actorRole,
            AuditAction action,
            AuditStatus status,
            String resourceType,
            String resourceId,
            String details,
            String ipAddress
    );

    List<AuditLog> findRecent(AuditAction action, AuditStatus status, String search, int limit);
}
