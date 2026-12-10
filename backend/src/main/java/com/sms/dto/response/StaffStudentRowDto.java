package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StaffStudentRowDto(
        @JsonProperty("student_id") Long studentId,
        @JsonProperty("admin_id") Long adminId,
        @JsonProperty("name") String name,
        @JsonProperty("email") String email,
        @JsonProperty("existing_result") ExistingResult existingResult
) {
    public record ExistingResult(
            @JsonProperty("id") Long id,
            @JsonProperty("assignment_marks") double assignmentMarks,
            @JsonProperty("exam_marks") double examMarks
    ) {
    }
}
