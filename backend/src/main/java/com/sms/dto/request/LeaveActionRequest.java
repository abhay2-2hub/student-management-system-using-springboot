package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record LeaveActionRequest(
        @JsonProperty("action")
        @NotBlank(message = "Action is required")
        String action
) {
}
