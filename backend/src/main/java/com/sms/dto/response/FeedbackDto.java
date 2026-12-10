package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record FeedbackDto(
        @JsonProperty("id") Long id,
        @JsonProperty("person_id") Long personId,
        @JsonProperty("person_name") String personName,
        @JsonProperty("session_label") String sessionLabel,
        @JsonProperty("feedback") String feedback,
        @JsonProperty("feedback_reply") String feedbackReply,
        @JsonProperty("created_at") LocalDateTime createdAt
) {
}
