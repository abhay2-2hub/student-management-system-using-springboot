package com.sms.controller;

import com.sms.dto.request.FeedbackRequest;
import com.sms.dto.request.LeaveApplyRequest;
import com.sms.dto.request.SaveResultRequest;
import com.sms.dto.request.TakeAttendanceRequest;
import com.sms.dto.request.UpdateAttendanceRequest;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.StaffDashboardDto;
import com.sms.dto.response.StaffMetaDto;
import com.sms.dto.response.StaffResultDto;
import com.sms.dto.response.StaffStudentRowDto;
import com.sms.exception.UnauthorizedException;
import com.sms.security.CustomUserDetails;
import com.sms.service.StaffService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing all staff-scoped endpoints under /api/staff.
 */
@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('STAFF')")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_DASHBOARD_STAFF')")
    public StaffDashboardDto getDashboard(@AuthenticationPrincipal CustomUserDetails principal) {
        return staffService.getDashboard(requireUserId(principal));
    }

    @GetMapping("/meta")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_SUBJECT_READ_OWN')")
    public StaffMetaDto getMeta(@AuthenticationPrincipal CustomUserDetails principal) {
        return staffService.getMeta(requireUserId(principal));
    }

    @GetMapping("/students")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_SUBJECT_READ_OWN')")
    public ItemsResponse<StaffStudentRowDto> getStudents(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam("subject_id") Long subjectId,
            @RequestParam("session_year_id") Long sessionYearId) {
        return staffService.getStudents(requireUserId(principal), subjectId, sessionYearId);
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_ATTENDANCE_UPDATE')")
    public ItemsResponse<AttendanceSummaryDto> getAttendanceDates(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam("subject_id") Long subjectId,
            @RequestParam("session_year_id") Long sessionYearId) {
        return staffService.getAttendanceDates(requireUserId(principal), subjectId, sessionYearId);
    }

    @PostMapping("/attendance")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_ATTENDANCE_TAKE')")
    public ResponseEntity<Map<String, Object>> takeAttendance(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody TakeAttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(staffService.takeAttendance(requireUserId(principal), request));
    }

    @GetMapping("/attendance/{attendanceId}")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_ATTENDANCE_UPDATE')")
    public AttendanceDetailDto getAttendanceDetail(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long attendanceId) {
        return staffService.getAttendanceDetail(requireUserId(principal), attendanceId);
    }

    @PutMapping("/attendance/{attendanceId}")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_ATTENDANCE_UPDATE')")
    public Map<String, Object> updateAttendance(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long attendanceId,
            @Valid @RequestBody UpdateAttendanceRequest request) {
        return staffService.updateAttendance(requireUserId(principal), attendanceId, request);
    }

    @GetMapping("/results")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_RESULT_READ_STAFF')")
    public ItemsResponse<StaffResultDto> getResults(@AuthenticationPrincipal CustomUserDetails principal) {
        return staffService.getResults(requireUserId(principal));
    }

    @PostMapping("/results")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_RESULT_WRITE')")
    public Map<String, Object> saveResult(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody SaveResultRequest request) {
        return staffService.saveResult(requireUserId(principal), request);
    }

    @GetMapping("/leaves")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_LEAVE_APPLY')")
    public ItemsResponse<LeaveReportDto> getLeaves(@AuthenticationPrincipal CustomUserDetails principal) {
        return staffService.getLeaves(requireUserId(principal));
    }

    @PostMapping("/leaves")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_LEAVE_APPLY')")
    public ResponseEntity<Map<String, Object>> applyLeave(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody LeaveApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(staffService.applyLeave(requireUserId(principal), request));
    }

    @GetMapping("/feedback")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_FEEDBACK_SUBMIT')")
    public ItemsResponse<FeedbackDto> getFeedback(@AuthenticationPrincipal CustomUserDetails principal) {
        return staffService.getFeedback(requireUserId(principal));
    }

    @PostMapping("/feedback")
    @PreAuthorize("hasRole('STAFF') and hasAuthority('PERM_FEEDBACK_SUBMIT')")
    public ResponseEntity<Map<String, Object>> submitFeedback(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(staffService.submitFeedback(requireUserId(principal), request));
    }

    private static Long requireUserId(CustomUserDetails principal) {
        if (principal == null || principal.getUserId() == null) {
            throw new UnauthorizedException("Authentication required.");
        }
        return principal.getUserId();
    }
}
