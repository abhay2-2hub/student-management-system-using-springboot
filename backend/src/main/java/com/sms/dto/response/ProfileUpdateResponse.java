package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ProfileUpdateResponse(
        @JsonProperty("message") String message,
        @JsonProperty("token") String token,
        @JsonProperty("user") UserDto user
) {
}
