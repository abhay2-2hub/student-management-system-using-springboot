package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record CourseDto(
        @JsonProperty("id") Long id,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("created_at") LocalDateTime createdAt
) {
}
