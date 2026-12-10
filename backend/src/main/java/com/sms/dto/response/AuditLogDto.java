package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record AuditLogDto(
        @JsonProperty("id") Long id,
        @JsonProperty("actor_id") Long actorId,
        @JsonProperty("actor_email") String actorEmail,
        @JsonProperty("actor_role") String actorRole,
        @JsonProperty("action") String action,
        @JsonProperty("resource_type") String resourceType,
        @JsonProperty("resource_id") String resourceId,
        @JsonProperty("status") String status,
        @JsonProperty("details") String details,
        @JsonProperty("ip_address") String ipAddress,
        @JsonProperty("request_id") String requestId,
        @JsonProperty("created_at") LocalDateTime createdAt
) {
}
