package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StudentResultRowDto(
        @JsonProperty("id") Long id,
        @JsonProperty("subject_name") String subjectName,
        @JsonProperty("assignment_marks") double assignmentMarks,
        @JsonProperty("exam_marks") double examMarks,
        @JsonProperty("total_marks") double totalMarks,
        @JsonProperty("passed") boolean passed
) {
}
