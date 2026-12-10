package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DeletedResponse(
        @JsonProperty("deleted") boolean deleted
) {
}
