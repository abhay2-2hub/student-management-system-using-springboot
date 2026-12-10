package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record SessionYearDto(
        @JsonProperty("id") Long id,
        @JsonProperty("session_start_year") LocalDate sessionStartYear,
        @JsonProperty("session_end_year") LocalDate sessionEndYear,
        @JsonProperty("label") String label
) {
}
