package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record SaveResultRequest(
        @JsonProperty("student_admin_id")
        @NotNull(message = "Student admin ID is required")
        Long studentAdminId,

        @JsonProperty("subject_id")
        @NotNull(message = "Subject ID is required")
        Long subjectId,

        @JsonProperty("assignment_marks")
        @NotNull(message = "Assignment marks are required")
        Double assignmentMarks,

        @JsonProperty("exam_marks")
        @NotNull(message = "Exam marks are required")
        Double examMarks
) {
}
