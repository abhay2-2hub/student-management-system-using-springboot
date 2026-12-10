package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

public record UserDto(
        @JsonProperty("id") Long id,
        @JsonProperty("username") String username,
        @JsonProperty("email") String email,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        @JsonProperty("full_name") String fullName,
        @JsonProperty("user_type") String userType,
        @JsonProperty("role") String role,
        @JsonProperty("permissions") List<String> permissions,
        @JsonProperty("last_login") LocalDateTime lastLogin,
        @JsonProperty("date_joined") LocalDateTime dateJoined
) {
}
