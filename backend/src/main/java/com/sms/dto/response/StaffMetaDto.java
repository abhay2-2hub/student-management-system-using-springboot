package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StaffMetaDto(
        @JsonProperty("subjects") List<SubjectDto> subjects,
        @JsonProperty("sessions") List<SessionYearDto> sessions
) {
}
