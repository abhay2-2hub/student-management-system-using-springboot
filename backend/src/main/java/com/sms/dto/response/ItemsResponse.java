package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record ItemsResponse<T>(
        @JsonProperty("items") List<T> items
) {
}
