package com.sms.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record HodDashboardDto(
        @JsonProperty("counts") Counts counts,
        @JsonProperty("course_breakdown") List<CourseBreakdown> courseBreakdown,
        @JsonProperty("subject_breakdown") List<SubjectBreakdown> subjectBreakdown,
        @JsonProperty("staff_activity") List<StaffActivity> staffActivity,
        @JsonProperty("student_activity") List<StudentActivity> studentActivity
) {
    public record Counts(
            @JsonProperty("students") long students,
            @JsonProperty("staff") long staff,
            @JsonProperty("courses") long courses,
            @JsonProperty("subjects") long subjects,
            @JsonProperty("pending_student_leaves") long pendingStudentLeaves,
            @JsonProperty("pending_staff_leaves") long pendingStaffLeaves,
            @JsonProperty("unreplied_student_feedback") long unrepliedStudentFeedback,
            @JsonProperty("unreplied_staff_feedback") long unrepliedStaffFeedback
    ) {
    }

    public record CourseBreakdown(
            @JsonProperty("name") String name,
            @JsonProperty("students") long students,
            @JsonProperty("subjects") long subjects
    ) {
    }

    public record SubjectBreakdown(
            @JsonProperty("name") String name,
            @JsonProperty("course_name") String courseName,
            @JsonProperty("attendance_sessions") long attendanceSessions
    ) {
    }

    public record StaffActivity(
            @JsonProperty("name") String name,
            @JsonProperty("attendance_sessions") long attendanceSessions,
            @JsonProperty("approved_leaves") long approvedLeaves
    ) {
    }

    public record StudentActivity(
            @JsonProperty("name") String name,
            @JsonProperty("present") long present,
            @JsonProperty("absent_or_leave") long absentOrLeave
    ) {
    }
}
