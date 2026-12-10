package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record FeedbackRequest(
        @JsonProperty("feedback")
        @NotBlank(message = "Feedback is required")
        String feedback
) {
}
