package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record LeaveApplyRequest(
        @JsonProperty("leave_date")
        @NotBlank(message = "Leave date is required")
        String leaveDate,

        @JsonProperty("leave_message")
        @NotBlank(message = "Leave message is required")
        String leaveMessage
) {
}
