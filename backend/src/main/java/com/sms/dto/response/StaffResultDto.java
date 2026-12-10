package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StaffResultDto(
        @JsonProperty("id") Long id,
        @JsonProperty("student_admin_id") Long studentAdminId,
        @JsonProperty("student_name") String studentName,
        @JsonProperty("subject_id") Long subjectId,
        @JsonProperty("subject_name") String subjectName,
        @JsonProperty("assignment_marks") double assignmentMarks,
        @JsonProperty("exam_marks") double examMarks
) {
}
