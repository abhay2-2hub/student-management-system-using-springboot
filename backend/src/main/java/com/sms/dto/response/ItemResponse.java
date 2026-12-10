package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ItemResponse<T>(
        @JsonProperty("item") T item
) {
}
