package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;

public record AttendanceDetailDto(
        @JsonProperty("id") Long id,
        @JsonProperty("attendance_date") LocalDate attendanceDate,
        @JsonProperty("items") List<Item> items
) {
    public record Item(
            @JsonProperty("student_admin_id") Long studentAdminId,
            @JsonProperty("admin_id") Long adminId,
            @JsonProperty("name") String name,
            @JsonProperty("status") boolean status
    ) {
    }
}
