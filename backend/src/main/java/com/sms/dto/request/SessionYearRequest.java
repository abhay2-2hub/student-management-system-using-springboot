package com.sms.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record SessionYearRequest(
        @JsonProperty("session_start_year")
        @NotNull(message = "Session start year is required")
        LocalDate sessionStartYear,

        @JsonProperty("session_end_year")
        @NotNull(message = "Session end year is required")
        LocalDate sessionEndYear
) {
}
