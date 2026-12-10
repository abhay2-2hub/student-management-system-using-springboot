package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record SubjectDto(
        @JsonProperty("id") Long id,
        @JsonProperty("subject_name") String subjectName,
        @JsonProperty("course_id") Long courseId,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("staff_id") Long staffId,
        @JsonProperty("staff_name") String staffName,
        @JsonProperty("created_at") LocalDateTime createdAt
) {
}
