package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record LeaveReportDto(
        @JsonProperty("id") Long id,
        @JsonProperty("person_id") Long personId,
        @JsonProperty("person_name") String personName,
        @JsonProperty("leave_date") String leaveDate,
        @JsonProperty("leave_message") String leaveMessage,
        @JsonProperty("leave_status") int leaveStatus,
        @JsonProperty("created_at") LocalDateTime createdAt
) {
}
