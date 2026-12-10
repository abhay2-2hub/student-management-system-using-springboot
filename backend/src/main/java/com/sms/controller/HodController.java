package com.sms.controller;

import com.sms.dto.request.CourseRequest;
import com.sms.dto.request.CreateStaffRequest;
import com.sms.dto.request.CreateStudentRequest;
import com.sms.dto.request.FeedbackReplyRequest;
import com.sms.dto.request.LeaveActionRequest;
import com.sms.dto.request.SessionYearRequest;
import com.sms.dto.request.SubjectRequest;
import com.sms.dto.request.UpdateStaffRequest;
import com.sms.dto.request.UpdateStudentRequest;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.CourseDto;
import com.sms.dto.response.DeletedResponse;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.HodDashboardDto;
import com.sms.dto.response.ItemResponse;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.SessionYearDto;
import com.sms.dto.response.StaffDto;
import com.sms.dto.response.StudentDto;
import com.sms.dto.response.SubjectDto;
import com.sms.exception.BadRequestException;
import com.sms.service.HodService;
import jakarta.validation.Valid;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for Head of Department (HOD) endpoints under {@code /api/hod}.
 */
@RestController
@RequestMapping("/api/hod")
@PreAuthorize("hasRole('HOD')")
public class HodController {

    private final HodService hodService;

    public HodController(HodService hodService) {
        this.hodService = hodService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_DASHBOARD_HOD')")
    public HodDashboardDto getDashboard() {
        return hodService.getDashboard();
    }

    // ---------- Staff ----------

    @GetMapping("/staff")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STAFF_READ')")
    public ItemsResponse<StaffDto> listStaff() {
        return new ItemsResponse<>(hodService.listStaff());
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STAFF_WRITE')")
    public ResponseEntity<ItemResponse<StaffDto>> createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ItemResponse<>(hodService.createStaff(request)));
    }

    @PutMapping("/staff/{adminId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STAFF_WRITE')")
    public ItemResponse<StaffDto> updateStaff(
            @PathVariable Long adminId,
            @Valid @RequestBody UpdateStaffRequest request) {
        return new ItemResponse<>(hodService.updateStaff(adminId, request));
    }

    @DeleteMapping("/staff/{adminId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STAFF_WRITE')")
    public DeletedResponse deleteStaff(@PathVariable Long adminId) {
        hodService.deleteStaff(adminId);
        return new DeletedResponse(true);
    }

    // ---------- Students ----------

    @GetMapping("/students")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_READ')")
    public ItemsResponse<StudentDto> listStudents() {
        return new ItemsResponse<>(hodService.listStudents());
    }

    @PostMapping(value = "/students", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_WRITE')")
    public ResponseEntity<ItemResponse<StudentDto>> createStudentJson(
            @Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ItemResponse<>(hodService.createStudent(request, null)));
    }

    @PostMapping(value = "/students", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_WRITE')")
    public ResponseEntity<ItemResponse<StudentDto>> createStudentMultipart(
            @RequestParam(value = "first_name", required = false) String firstName,
            @RequestParam(value = "last_name", required = false) String lastName,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "password", required = false) String password,
            @RequestParam(value = "course_id", required = false) Long courseId,
            @RequestParam(value = "session_year_id", required = false) Long sessionYearId,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "profile_pic", required = false) MultipartFile profilePic) {
        CreateStudentRequest request = new CreateStudentRequest(
                firstName,
                lastName,
                username,
                email,
                password,
                courseId,
                sessionYearId,
                gender,
                address
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ItemResponse<>(hodService.createStudent(request, profilePic)));
    }

    @RequestMapping(
            value = "/students/{adminId}",
            method = {RequestMethod.PUT, RequestMethod.POST},
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_WRITE')")
    public ItemResponse<StudentDto> updateStudentJson(
            @PathVariable Long adminId,
            @Valid @RequestBody UpdateStudentRequest request) {
        return new ItemResponse<>(hodService.updateStudent(adminId, request, null));
    }

    @RequestMapping(
            value = "/students/{adminId}",
            method = {RequestMethod.PUT, RequestMethod.POST},
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_WRITE')")
    public ItemResponse<StudentDto> updateStudentMultipart(
            @PathVariable Long adminId,
            @RequestParam(value = "first_name", required = false) String firstName,
            @RequestParam(value = "last_name", required = false) String lastName,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "course_id", required = false) Long courseId,
            @RequestParam(value = "session_year_id", required = false) Long sessionYearId,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "profile_pic", required = false) MultipartFile profilePic) {
        UpdateStudentRequest request = new UpdateStudentRequest(
                firstName,
                lastName,
                username,
                email,
                courseId,
                sessionYearId,
                gender,
                address
        );
        return new ItemResponse<>(hodService.updateStudent(adminId, request, profilePic));
    }

    @DeleteMapping("/students/{adminId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_STUDENT_WRITE')")
    public DeletedResponse deleteStudent(@PathVariable Long adminId) {
        hodService.deleteStudent(adminId);
        return new DeletedResponse(true);
    }

    // ---------- Courses ----------

    @GetMapping("/courses")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_COURSE_READ')")
    public ItemsResponse<CourseDto> listCourses() {
        return new ItemsResponse<>(hodService.listCourses());
    }

    @PostMapping("/courses")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_COURSE_WRITE')")
    public ResponseEntity<ItemResponse<CourseDto>> createCourse(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ItemResponse<>(hodService.createCourse(request)));
    }

    @PutMapping("/courses/{courseId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_COURSE_WRITE')")
    public ItemResponse<CourseDto> updateCourse(
            @PathVariable Long courseId,
            @Valid @RequestBody CourseRequest request) {
        return new ItemResponse<>(hodService.updateCourse(courseId, request));
    }

    @DeleteMapping("/courses/{courseId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_COURSE_WRITE')")
    public DeletedResponse deleteCourse(@PathVariable Long courseId) {
        hodService.deleteCourse(courseId);
        return new DeletedResponse(true);
    }

    // ---------- Subjects ----------

    @GetMapping("/subjects")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SUBJECT_READ')")
    public ItemsResponse<SubjectDto> listSubjects() {
        return new ItemsResponse<>(hodService.listSubjects());
    }

    @PostMapping("/subjects")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SUBJECT_WRITE')")
    public ResponseEntity<ItemResponse<SubjectDto>> createSubject(@Valid @RequestBody SubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ItemResponse<>(hodService.createSubject(request)));
    }

    @PutMapping("/subjects/{subjectId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SUBJECT_WRITE')")
    public ItemResponse<SubjectDto> updateSubject(
            @PathVariable Long subjectId,
            @Valid @RequestBody SubjectRequest request) {
        return new ItemResponse<>(hodService.updateSubject(subjectId, request));
    }

    @DeleteMapping("/subjects/{subjectId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SUBJECT_WRITE')")
    public DeletedResponse deleteSubject(@PathVariable Long subjectId) {
        hodService.deleteSubject(subjectId);
        return new DeletedResponse(true);
    }

    // ---------- Sessions ----------

    @GetMapping("/sessions")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SESSION_READ')")
    public ItemsResponse<SessionYearDto> listSessions() {
        return new ItemsResponse<>(hodService.listSessions());
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SESSION_WRITE')")
    public ResponseEntity<ItemResponse<SessionYearDto>> createSession(@Valid @RequestBody SessionYearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ItemResponse<>(hodService.createSession(request)));
    }

    @PutMapping("/sessions/{sessionId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SESSION_WRITE')")
    public ItemResponse<SessionYearDto> updateSession(
            @PathVariable Long sessionId,
            @Valid @RequestBody SessionYearRequest request) {
        return new ItemResponse<>(hodService.updateSession(sessionId, request));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_SESSION_WRITE')")
    public DeletedResponse deleteSession(@PathVariable Long sessionId) {
        hodService.deleteSession(sessionId);
        return new DeletedResponse(true);
    }

    // ---------- Attendance ----------

    @GetMapping("/attendance")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_ATTENDANCE_VIEW_ALL')")
    public ItemsResponse<AttendanceSummaryDto> listAttendance(
            @RequestParam("subject_id") Long subjectId,
            @RequestParam("session_year_id") Long sessionYearId) {
        return new ItemsResponse<>(hodService.listAttendance(subjectId, sessionYearId));
    }

    @GetMapping("/attendance/{attendanceId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_ATTENDANCE_VIEW_ALL')")
    public AttendanceDetailDto getAttendanceDetail(@PathVariable Long attendanceId) {
        return hodService.getAttendanceDetail(attendanceId);
    }

    // ---------- Leaves ----------

    @GetMapping("/leaves/students")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_LEAVE_REVIEW')")
    public ItemsResponse<LeaveReportDto> listStudentLeaves() {
        return new ItemsResponse<>(hodService.listStudentLeaves());
    }

    @PostMapping("/leaves/students/{leaveId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_LEAVE_REVIEW')")
    public Map<String, Object> actOnStudentLeave(
            @PathVariable Long leaveId,
            @Valid @RequestBody LeaveActionRequest request) {
        return dispatchLeaveAction(leaveId, request, hodService::approveStudentLeave, hodService::rejectStudentLeave);
    }

    @GetMapping("/leaves/staff")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_LEAVE_REVIEW')")
    public ItemsResponse<LeaveReportDto> listStaffLeaves() {
        return new ItemsResponse<>(hodService.listStaffLeaves());
    }

    @PostMapping("/leaves/staff/{leaveId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_LEAVE_REVIEW')")
    public Map<String, Object> actOnStaffLeave(
            @PathVariable Long leaveId,
            @Valid @RequestBody LeaveActionRequest request) {
        return dispatchLeaveAction(leaveId, request, hodService::approveStaffLeave, hodService::rejectStaffLeave);
    }

    // ---------- Feedback ----------

    @GetMapping("/feedback/students")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_FEEDBACK_REVIEW')")
    public ItemsResponse<FeedbackDto> listStudentFeedback() {
        return new ItemsResponse<>(hodService.listStudentFeedback());
    }

    @PostMapping("/feedback/students/{feedbackId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_FEEDBACK_REVIEW')")
    public Map<String, Object> replyStudentFeedback(
            @PathVariable Long feedbackId,
            @Valid @RequestBody FeedbackReplyRequest request) {
        return hodService.replyStudentFeedback(feedbackId, request);
    }

    @GetMapping("/feedback/staff")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_FEEDBACK_REVIEW')")
    public ItemsResponse<FeedbackDto> listStaffFeedback() {
        return new ItemsResponse<>(hodService.listStaffFeedback());
    }

    @PostMapping("/feedback/staff/{feedbackId}")
    @PreAuthorize("hasRole('HOD') and hasAuthority('PERM_FEEDBACK_REVIEW')")
    public Map<String, Object> replyStaffFeedback(
            @PathVariable Long feedbackId,
            @Valid @RequestBody FeedbackReplyRequest request) {
        return hodService.replyStaffFeedback(feedbackId, request);
    }

    private static Map<String, Object> dispatchLeaveAction(
            Long leaveId,
            LeaveActionRequest request,
            Function<Long, Map<String, Object>> approveAction,
            Function<Long, Map<String, Object>> rejectAction) {
        String action = request.action() != null ? request.action().trim().toLowerCase(Locale.ROOT) : "";
        return switch (action) {
            case "approve" -> approveAction.apply(leaveId);
            case "reject" -> rejectAction.apply(leaveId);
            default -> throw new BadRequestException("Action must be approve or reject.");
        };
    }
}
