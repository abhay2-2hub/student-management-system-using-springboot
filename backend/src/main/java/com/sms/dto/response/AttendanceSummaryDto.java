package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record AttendanceSummaryDto(
        @JsonProperty("id") Long id,
        @JsonProperty("attendance_date") LocalDate attendanceDate,
        @JsonProperty("session_year_id") Long sessionYearId
) {
}
