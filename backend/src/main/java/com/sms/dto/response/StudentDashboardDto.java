package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StudentDashboardDto(
        @JsonProperty("counts") Counts counts,
        @JsonProperty("course_name") String courseName,
        @JsonProperty("session_label") String sessionLabel,
        @JsonProperty("subject_attendance") List<SubjectAttendance> subjectAttendance
) {
    public record Counts(
            @JsonProperty("total_attendance") long totalAttendance,
            @JsonProperty("present") long present,
            @JsonProperty("absent") long absent,
            @JsonProperty("subjects") long subjects
    ) {
    }

    public record SubjectAttendance(
            @JsonProperty("subject_name") String subjectName,
            @JsonProperty("present") long present,
            @JsonProperty("absent") long absent
    ) {
    }
}
