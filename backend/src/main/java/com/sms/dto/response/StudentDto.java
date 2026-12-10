package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record StudentDto(
        @JsonProperty("id") Long id,
        @JsonProperty("admin_id") Long adminId,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        @JsonProperty("full_name") String fullName,
        @JsonProperty("username") String username,
        @JsonProperty("email") String email,
        @JsonProperty("address") String address,
        @JsonProperty("gender") String gender,
        @JsonProperty("profile_pic") String profilePic,
        @JsonProperty("course_id") Long courseId,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("session_year_id") Long sessionYearId,
        @JsonProperty("session_label") String sessionLabel,
        @JsonProperty("last_login") LocalDateTime lastLogin,
        @JsonProperty("date_joined") LocalDateTime dateJoined
) {
}
