package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MeResponse(
        @JsonProperty("user") UserDto user,
        @JsonProperty("address") String address,
        @JsonProperty("gender") String gender,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("session_label") String sessionLabel
) {
}
