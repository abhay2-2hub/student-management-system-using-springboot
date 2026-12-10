package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record StudentAttendanceRowDto(
        @JsonProperty("id") Long id,
        @JsonProperty("subject_name") String subjectName,
        @JsonProperty("attendance_date") LocalDate attendanceDate,
        @JsonProperty("status") boolean status
) {
}
