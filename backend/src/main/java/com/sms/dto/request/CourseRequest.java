package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record CourseRequest(
        @JsonProperty("course_name")
        @NotBlank(message = "Course name is required")
        String courseName
) {
}
