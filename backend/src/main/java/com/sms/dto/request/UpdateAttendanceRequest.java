package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record UpdateAttendanceRequest(
        @JsonProperty("records")
        @NotEmpty(message = "Attendance records are required")
        @Valid
        List<AttendanceRecordInput> records
) {
}
