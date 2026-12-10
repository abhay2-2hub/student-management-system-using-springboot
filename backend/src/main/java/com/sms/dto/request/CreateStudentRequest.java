package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateStudentRequest(
        @JsonProperty("first_name")
        @NotBlank(message = "First name is required")
        String firstName,

        @JsonProperty("last_name")
        @NotBlank(message = "Last name is required")
        String lastName,

        @JsonProperty("username")
        @NotBlank(message = "Username is required")
        String username,

        @JsonProperty("email")
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @JsonProperty("password")
        @NotBlank(message = "Password is required")
        String password,

        @JsonProperty("course_id")
        @NotNull(message = "Course ID is required")
        Long courseId,

        @JsonProperty("session_year_id")
        @NotNull(message = "Session year ID is required")
        Long sessionYearId,

        @JsonProperty("gender")
        String gender,

        @JsonProperty("address")
        String address
) {
}
