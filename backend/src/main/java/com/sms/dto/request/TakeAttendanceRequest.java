package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record TakeAttendanceRequest(
        @JsonProperty("subject_id")
        @NotNull(message = "Subject ID is required")
        Long subjectId,

        @JsonProperty("session_year_id")
        @NotNull(message = "Session year ID is required")
        Long sessionYearId,

        @JsonProperty("attendance_date")
        @NotNull(message = "Attendance date is required")
        LocalDate attendanceDate,

        @JsonProperty("records")
        @NotEmpty(message = "Attendance records are required")
        @Valid
        List<AttendanceRecordInput> records
) {
}
