package com.sms.controller;

import com.sms.dto.request.FeedbackRequest;
import com.sms.dto.request.LeaveApplyRequest;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.StudentAttendanceRowDto;
import com.sms.dto.response.StudentDashboardDto;
import com.sms.dto.response.StudentResultRowDto;
import com.sms.dto.response.StudentSubjectDto;
import com.sms.exception.UnauthorizedException;
import com.sms.security.CustomUserDetails;
import com.sms.service.StudentService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for student portal endpoints.
 */
@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_DASHBOARD_STUDENT')")
    public ResponseEntity<StudentDashboardDto> getDashboard(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(studentService.getDashboard(requireUserId(currentUser)));
    }

    @GetMapping("/subjects")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_SUBJECT_READ_OWN')")
    public ResponseEntity<ItemsResponse<StudentSubjectDto>> getSubjects(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(studentService.getSubjects(requireUserId(currentUser)));
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_ATTENDANCE_VIEW_OWN')")
    public ResponseEntity<ItemsResponse<StudentAttendanceRowDto>> getAttendance(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestParam(name = "subject_id", required = false) Long subjectId,
            @RequestParam(name = "start_date", required = false) String startDate,
            @RequestParam(name = "end_date", required = false) String endDate) {
        return ResponseEntity.ok(
                studentService.getAttendance(requireUserId(currentUser), subjectId, startDate, endDate)
        );
    }

    @GetMapping("/results")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_RESULT_VIEW_OWN')")
    public ResponseEntity<ItemsResponse<StudentResultRowDto>> getResults(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(studentService.getResults(requireUserId(currentUser)));
    }

    @GetMapping("/leaves")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_LEAVE_APPLY')")
    public ResponseEntity<ItemsResponse<LeaveReportDto>> getLeaves(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(studentService.getLeaves(requireUserId(currentUser)));
    }

    @PostMapping("/leaves")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_LEAVE_APPLY')")
    public ResponseEntity<Map<String, Object>> applyLeave(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody LeaveApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.applyLeave(requireUserId(currentUser), request));
    }

    @GetMapping("/feedback")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_FEEDBACK_SUBMIT')")
    public ResponseEntity<ItemsResponse<FeedbackDto>> getFeedback(
            @AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(studentService.getFeedback(requireUserId(currentUser)));
    }

    @PostMapping("/feedback")
    @PreAuthorize("hasRole('STUDENT') and hasAuthority('PERM_FEEDBACK_SUBMIT')")
    public ResponseEntity<Map<String, Object>> submitFeedback(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(studentService.submitFeedback(requireUserId(currentUser), request));
    }

    private static Long requireUserId(CustomUserDetails currentUser) {
        if (currentUser == null || currentUser.getUserId() == null) {
            throw new UnauthorizedException("Authentication required.");
        }
        return currentUser.getUserId();
    }
}
