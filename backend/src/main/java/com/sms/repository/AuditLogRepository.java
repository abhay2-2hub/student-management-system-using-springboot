package com.sms.repository;

import com.sms.domain.entity.AuditLog;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop100ByOrderByCreatedAtDesc();

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:action IS NULL OR a.action = :action)
              AND (:status IS NULL OR a.status = :status)
              AND (:actorEmail IS NULL OR LOWER(a.actorEmail) LIKE LOWER(CONCAT('%', :actorEmail, '%')))
              AND (:search IS NULL
                   OR LOWER(a.actorEmail) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.resourceType) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.resourceId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.requestId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.details) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    Page<AuditLog> searchAuditLogs(
            @Param("action") AuditAction action,
            @Param("status") AuditStatus status,
            @Param("actorEmail") String actorEmail,
            @Param("search") String search,
            Pageable pageable
    );
}
