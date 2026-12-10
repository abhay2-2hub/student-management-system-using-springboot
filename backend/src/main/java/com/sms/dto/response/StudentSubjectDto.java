package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record StudentSubjectDto(
        @JsonProperty("id") Long id,
        @JsonProperty("subject_name") String subjectName,
        @JsonProperty("staff_name") String staffName
) {
}
