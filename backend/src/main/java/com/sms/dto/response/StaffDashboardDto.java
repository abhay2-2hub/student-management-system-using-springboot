package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record StaffDashboardDto(
        @JsonProperty("counts") Counts counts,
        @JsonProperty("subject_stats") List<SubjectStat> subjectStats,
        @JsonProperty("student_stats") List<StudentStat> studentStats
) {
    public record Counts(
            @JsonProperty("students") long students,
            @JsonProperty("attendance_taken") long attendanceTaken,
            @JsonProperty("approved_leaves") long approvedLeaves,
            @JsonProperty("subjects") long subjects
    ) {
    }

    public record SubjectStat(
            @JsonProperty("name") String name,
            @JsonProperty("sessions") long sessions
    ) {
    }

    public record StudentStat(
            @JsonProperty("name") String name,
            @JsonProperty("present") long present,
            @JsonProperty("absent") long absent
    ) {
    }
}
