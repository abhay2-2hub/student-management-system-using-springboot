package com.sms.service.impl;

import com.sms.audit.Audited;
import com.sms.domain.entity.Attendance;
import com.sms.domain.entity.AttendanceReport;
import com.sms.domain.entity.FeedbackStaff;
import com.sms.domain.entity.LeaveReportStaff;
import com.sms.domain.entity.SessionYear;
import com.sms.domain.entity.Staff;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.StudentResult;
import com.sms.domain.entity.Subject;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.LeaveStatus;
import com.sms.dto.request.AttendanceRecordInput;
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
import com.sms.dto.response.SessionYearDto;
import com.sms.dto.response.StaffDashboardDto;
import com.sms.dto.response.StaffMetaDto;
import com.sms.dto.response.StaffResultDto;
import com.sms.dto.response.StaffStudentRowDto;
import com.sms.dto.response.SubjectDto;
import com.sms.exception.BadRequestException;
import com.sms.exception.ResourceNotFoundException;
import com.sms.mapper.EntityMapper;
import com.sms.repository.AttendanceReportRepository;
import com.sms.repository.AttendanceRepository;
import com.sms.repository.FeedbackStaffRepository;
import com.sms.repository.LeaveReportStaffRepository;
import com.sms.repository.SessionYearRepository;
import com.sms.repository.StaffRepository;
import com.sms.repository.StudentRepository;
import com.sms.repository.StudentResultRepository;
import com.sms.repository.SubjectRepository;
import com.sms.service.StaffService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff service implementation enforcing strict subject ownership and audit logging.
 */
@Service
@Transactional
public class StaffServiceImpl implements StaffService {

    private static final String SUBJECT_NOT_OWNED_MESSAGE = "Subject not found for this staff member.";

    private final SubjectRepository subjectRepository;
    private final SessionYearRepository sessionYearRepository;
    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceReportRepository attendanceReportRepository;
    private final StudentResultRepository studentResultRepository;
    private final LeaveReportStaffRepository leaveReportStaffRepository;
    private final FeedbackStaffRepository feedbackStaffRepository;
    private final EntityMapper entityMapper;

    public StaffServiceImpl(
            SubjectRepository subjectRepository,
            SessionYearRepository sessionYearRepository,
            StudentRepository studentRepository,
            StaffRepository staffRepository,
            AttendanceRepository attendanceRepository,
            AttendanceReportRepository attendanceReportRepository,
            StudentResultRepository studentResultRepository,
            LeaveReportStaffRepository leaveReportStaffRepository,
            FeedbackStaffRepository feedbackStaffRepository,
            EntityMapper entityMapper) {
        this.subjectRepository = subjectRepository;
        this.sessionYearRepository = sessionYearRepository;
        this.studentRepository = studentRepository;
        this.staffRepository = staffRepository;
        this.attendanceRepository = attendanceRepository;
        this.attendanceReportRepository = attendanceReportRepository;
        this.studentResultRepository = studentResultRepository;
        this.leaveReportStaffRepository = leaveReportStaffRepository;
        this.feedbackStaffRepository = feedbackStaffRepository;
        this.entityMapper = entityMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public StaffDashboardDto getDashboard(Long staffUserId) {
        List<Subject> subjects = subjectRepository.findByStaffId(staffUserId);
        Set<Long> courseIds = subjects.stream()
                .map(subject -> subject.getCourse().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Student> students = loadStudentsForCourseIds(courseIds);

        long attendanceTaken = 0L;
        List<StaffDashboardDto.SubjectStat> subjectStats = new ArrayList<>(subjects.size());
        for (Subject subject : subjects) {
            long sessions = attendanceRepository.countBySubjectId(subject.getId());
            attendanceTaken += sessions;
            subjectStats.add(new StaffDashboardDto.SubjectStat(subject.getSubjectName(), sessions));
        }

        Staff staff = staffRepository.findByAdminId(staffUserId).orElse(null);
        long approvedLeaves = staff != null
                ? leaveReportStaffRepository.countByStaffIdAndLeaveStatus(staff.getId(), LeaveStatus.APPROVED.getCode())
                : 0L;

        List<StaffDashboardDto.StudentStat> studentStats = students.stream()
                .map(student -> new StaffDashboardDto.StudentStat(
                        student.getAdmin() != null ? student.getAdmin().getFullName() : "",
                        attendanceReportRepository.countByStudentIdAndStatusTrue(student.getId()),
                        attendanceReportRepository.countByStudentIdAndStatusFalse(student.getId())
                ))
                .toList();

        StaffDashboardDto.Counts counts = new StaffDashboardDto.Counts(
                students.size(),
                attendanceTaken,
                approvedLeaves,
                subjects.size()
        );
        return new StaffDashboardDto(counts, subjectStats, studentStats);
    }

    @Override
    @Transactional(readOnly = true)
    public StaffMetaDto getMeta(Long staffUserId) {
        List<SubjectDto> subjects = subjectRepository.findByStaffId(staffUserId).stream()
                .map(entityMapper::toSubjectDto)
                .toList();
        List<SessionYearDto> sessions = sessionYearRepository.findAllByOrderBySessionStartYearDesc().stream()
                .map(entityMapper::toSessionYearDto)
                .toList();
        return new StaffMetaDto(subjects, sessions);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<StaffStudentRowDto> getStudents(Long staffUserId, Long subjectId, Long sessionYearId) {
        Subject subject = requireOwnedSubject(subjectId, staffUserId);
        List<Student> students = studentRepository.findByCourseIdAndSessionYearId(
                subject.getCourse().getId(),
                sessionYearId
        );

        Map<Long, StudentResult> resultsByStudentId = studentResultRepository.findBySubjectId(subject.getId()).stream()
                .collect(Collectors.toMap(
                        result -> result.getStudent().getId(),
                        Function.identity(),
                        (first, second) -> second
                ));

        List<StaffStudentRowDto> items = students.stream()
                .map(student -> entityMapper.toStaffStudentRowDto(student, resultsByStudentId.get(student.getId())))
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<AttendanceSummaryDto> getAttendanceDates(Long staffUserId, Long subjectId, Long sessionYearId) {
        Subject subject = requireOwnedSubject(subjectId, staffUserId);
        List<AttendanceSummaryDto> items = attendanceRepository
                .findBySubjectIdAndSessionYearIdOrderByAttendanceDateDesc(subject.getId(), sessionYearId)
                .stream()
                .map(entityMapper::toAttendanceSummaryDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.ATTENDANCE_CREATE, resourceType = "Attendance")
    public Map<String, Object> takeAttendance(Long staffUserId, TakeAttendanceRequest request) {
        Subject subject = requireOwnedSubject(request.subjectId(), staffUserId);
        SessionYear sessionYear = sessionYearRepository.findById(request.sessionYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Session year not found."));

        Attendance attendance = new Attendance();
        attendance.setSubject(subject);
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setSessionYear(sessionYear);
        Attendance savedAttendance = attendanceRepository.save(attendance);

        List<AttendanceReport> reports = new ArrayList<>(request.records().size());
        for (AttendanceRecordInput record : request.records()) {
            Student student = studentRepository.findByAdminId(record.adminId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with admin id: " + record.adminId()));
            AttendanceReport report = new AttendanceReport();
            report.setStudent(student);
            report.setAttendance(savedAttendance);
            report.setStatus(Boolean.TRUE.equals(record.status()));
            reports.add(report);
        }
        attendanceReportRepository.saveAll(reports);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", savedAttendance.getId());
        response.put("saved", true);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceDetailDto getAttendanceDetail(Long staffUserId, Long attendanceId) {
        Attendance attendance = requireOwnedAttendance(attendanceId, staffUserId);
        List<AttendanceReport> reports = attendanceReportRepository.findByAttendanceId(attendance.getId());
        return entityMapper.toAttendanceDetailDto(attendance, reports);
    }

    @Override
    @Audited(action = AuditAction.ATTENDANCE_UPDATE, resourceType = "Attendance")
    public Map<String, Object> updateAttendance(Long staffUserId, Long attendanceId, UpdateAttendanceRequest request) {
        Attendance attendance = requireOwnedAttendance(attendanceId, staffUserId);

        for (AttendanceRecordInput record : request.records()) {
            Optional<Student> studentOpt = studentRepository.findByAdminId(record.adminId());
            if (studentOpt.isEmpty()) {
                continue;
            }
            attendanceReportRepository.findByAttendanceIdAndStudentId(attendance.getId(), studentOpt.get().getId())
                    .ifPresent(report -> {
                        report.setStatus(Boolean.TRUE.equals(record.status()));
                        attendanceReportRepository.save(report);
                    });
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("updated", true);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<StaffResultDto> getResults(Long staffUserId) {
        List<StaffResultDto> items = studentResultRepository.findBySubjectStaffId(staffUserId).stream()
                .sorted(Comparator.comparing(StudentResult::getId).reversed())
                .map(entityMapper::toStaffResultDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.RESULT_UPSERT, resourceType = "StudentResult")
    public Map<String, Object> saveResult(Long staffUserId, SaveResultRequest request) {
        validateMarks(request.assignmentMarks(), "Assignment marks");
        validateMarks(request.examMarks(), "Exam marks");

        Subject subject = requireOwnedSubject(request.subjectId(), staffUserId);
        Student student = studentRepository.findByAdminId(request.studentAdminId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        Optional<StudentResult> existingOpt = studentResultRepository
                .findByStudentIdAndSubjectId(student.getId(), subject.getId());
        boolean created = existingOpt.isEmpty();

        StudentResult result = existingOpt.orElseGet(() -> {
            StudentResult createdResult = new StudentResult();
            createdResult.setStudent(student);
            createdResult.setSubject(subject);
            return createdResult;
        });
        result.setSubjectAssignmentMarks(request.assignmentMarks());
        result.setSubjectExamMarks(request.examMarks());
        StudentResult saved = studentResultRepository.save(result);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        response.put("created", created);
        response.put("assignment_marks", saved.getSubjectAssignmentMarks());
        response.put("exam_marks", saved.getSubjectExamMarks());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<LeaveReportDto> getLeaves(Long staffUserId) {
        Staff staff = requireStaffProfile(staffUserId);
        List<LeaveReportDto> items = leaveReportStaffRepository.findByStaffIdOrderByIdDesc(staff.getId()).stream()
                .map(entityMapper::toLeaveReportDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.LEAVE_APPLY, resourceType = "LeaveReportStaff")
    public Map<String, Object> applyLeave(Long staffUserId, LeaveApplyRequest request) {
        Staff staff = requireStaffProfile(staffUserId);
        LeaveReportStaff leave = new LeaveReportStaff();
        leave.setStaff(staff);
        leave.setLeaveDate(request.leaveDate().trim());
        leave.setLeaveMessage(request.leaveMessage().trim());
        leave.setLeaveStatus(LeaveStatus.PENDING.getCode());
        LeaveReportStaff saved = leaveReportStaffRepository.save(leave);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        response.put("leave_status", saved.getLeaveStatus());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<FeedbackDto> getFeedback(Long staffUserId) {
        Staff staff = requireStaffProfile(staffUserId);
        List<FeedbackDto> items = feedbackStaffRepository.findByStaffIdOrderByIdDesc(staff.getId()).stream()
                .map(entityMapper::toFeedbackDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.FEEDBACK_SUBMIT, resourceType = "FeedbackStaff")
    public Map<String, Object> submitFeedback(Long staffUserId, FeedbackRequest request) {
        Staff staff = requireStaffProfile(staffUserId);
        FeedbackStaff feedback = new FeedbackStaff();
        feedback.setStaff(staff);
        feedback.setFeedback(request.feedback().trim());
        feedback.setFeedbackReply("");
        FeedbackStaff saved = feedbackStaffRepository.save(feedback);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        return response;
    }

    private Subject requireOwnedSubject(Long subjectId, Long staffUserId) {
        if (subjectId == null) {
            throw new BadRequestException("subject_id is required");
        }
        return subjectRepository.findById(subjectId)
                .filter(subject -> subject.getStaff() != null && subject.getStaff().getId().equals(staffUserId))
                .orElseThrow(() -> new ResourceNotFoundException(SUBJECT_NOT_OWNED_MESSAGE));
    }

    private Attendance requireOwnedAttendance(Long attendanceId, Long staffUserId) {
        if (attendanceId == null) {
            throw new BadRequestException("attendanceId is required");
        }
        return attendanceRepository.findById(attendanceId)
                .filter(attendance -> attendance.getSubject() != null
                        && attendance.getSubject().getStaff() != null
                        && attendance.getSubject().getStaff().getId().equals(staffUserId))
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
    }

    private Staff requireStaffProfile(Long staffUserId) {
        return staffRepository.findByAdminId(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found."));
    }

    private List<Student> loadStudentsForCourseIds(Set<Long> courseIds) {
        if (courseIds.isEmpty()) {
            return List.of();
        }
        List<Student> students = new ArrayList<>();
        for (Long courseId : courseIds) {
            students.addAll(studentRepository.findByCourseId(courseId));
        }
        return students;
    }

    private static void validateMarks(Double marks, String label) {
        if (marks == null || !Double.isFinite(marks) || marks < 0.0) {
            throw new BadRequestException(label + " must be a non-negative finite number");
        }
    }
}
