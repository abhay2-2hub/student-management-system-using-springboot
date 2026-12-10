package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubjectRequest(
        @JsonProperty("subject_name")
        @NotBlank(message = "Subject name is required")
        String subjectName,

        @JsonProperty("course_id")
        @NotNull(message = "Course ID is required")
        Long courseId,

        @JsonProperty("staff_id")
        @NotNull(message = "Staff ID is required")
        Long staffId
) {
}
