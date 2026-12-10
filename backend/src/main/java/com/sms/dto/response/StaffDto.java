package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record StaffDto(
        @JsonProperty("id") Long id,
        @JsonProperty("admin_id") Long adminId,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        @JsonProperty("full_name") String fullName,
        @JsonProperty("username") String username,
        @JsonProperty("email") String email,
        @JsonProperty("address") String address,
        @JsonProperty("last_login") LocalDateTime lastLogin,
        @JsonProperty("date_joined") LocalDateTime dateJoined
) {
}
