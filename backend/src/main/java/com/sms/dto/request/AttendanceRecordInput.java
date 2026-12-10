package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record AttendanceRecordInput(
        @JsonProperty("admin_id")
        @NotNull(message = "Student admin ID is required")
        Long adminId,

        @JsonProperty("status")
        @NotNull(message = "Attendance status is required")
        Boolean status
) {
}
