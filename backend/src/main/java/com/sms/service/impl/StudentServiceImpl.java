package com.sms.service.impl;

import com.sms.audit.Audited;
import com.sms.domain.entity.Attendance;
import com.sms.domain.entity.AttendanceReport;
import com.sms.domain.entity.FeedbackStudent;
import com.sms.domain.entity.LeaveReportStudent;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.StudentResult;
import com.sms.domain.entity.Subject;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.LeaveStatus;
import com.sms.dto.request.FeedbackRequest;
import com.sms.dto.request.LeaveApplyRequest;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.StudentAttendanceRowDto;
import com.sms.dto.response.StudentDashboardDto;
import com.sms.dto.response.StudentResultRowDto;
import com.sms.dto.response.StudentSubjectDto;
import com.sms.exception.BadRequestException;
import com.sms.exception.ResourceNotFoundException;
import com.sms.mapper.EntityMapper;
import com.sms.repository.AttendanceReportRepository;
import com.sms.repository.FeedbackStudentRepository;
import com.sms.repository.LeaveReportStudentRepository;
import com.sms.repository.StudentRepository;
import com.sms.repository.StudentResultRepository;
import com.sms.repository.SubjectRepository;
import com.sms.service.StudentService;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link StudentService}.
 */
@Service
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceReportRepository attendanceReportRepository;
    private final StudentResultRepository studentResultRepository;
    private final LeaveReportStudentRepository leaveReportStudentRepository;
    private final FeedbackStudentRepository feedbackStudentRepository;
    private final EntityMapper entityMapper;

    public StudentServiceImpl(
            StudentRepository studentRepository,
            SubjectRepository subjectRepository,
            AttendanceReportRepository attendanceReportRepository,
            StudentResultRepository studentResultRepository,
            LeaveReportStudentRepository leaveReportStudentRepository,
            FeedbackStudentRepository feedbackStudentRepository,
            EntityMapper entityMapper) {
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceReportRepository = attendanceReportRepository;
        this.studentResultRepository = studentResultRepository;
        this.leaveReportStudentRepository = leaveReportStudentRepository;
        this.feedbackStudentRepository = feedbackStudentRepository;
        this.entityMapper = entityMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDashboardDto getDashboard(Long userId) {
        Student student = findStudentByUserId(userId);
        Long studentId = student.getId();

        long totalAttendance = attendanceReportRepository.countByStudentId(studentId);
        long present = attendanceReportRepository.countByStudentIdAndStatusTrue(studentId);
        long absent = attendanceReportRepository.countByStudentIdAndStatusFalse(studentId);

        List<Subject> subjects = student.getCourse() != null
                ? subjectRepository.findByCourseId(student.getCourse().getId())
                : List.of();

        List<AttendanceReport> reports = attendanceReportRepository
                .findByStudentIdOrderByAttendanceAttendanceDateDesc(studentId);
        Map<Long, Long> presentBySubject = new HashMap<>();
        Map<Long, Long> absentBySubject = new HashMap<>();
        for (AttendanceReport report : reports) {
            Attendance attendance = report.getAttendance();
            Subject subject = attendance != null ? attendance.getSubject() : null;
            if (subject == null) {
                continue;
            }
            if (report.isStatus()) {
                presentBySubject.merge(subject.getId(), 1L, Long::sum);
            } else {
                absentBySubject.merge(subject.getId(), 1L, Long::sum);
            }
        }

        List<StudentDashboardDto.SubjectAttendance> subjectAttendance = subjects.stream()
                .map(subject -> new StudentDashboardDto.SubjectAttendance(
                        subject.getSubjectName(),
                        presentBySubject.getOrDefault(subject.getId(), 0L),
                        absentBySubject.getOrDefault(subject.getId(), 0L)
                ))
                .toList();

        StudentDashboardDto.Counts counts = new StudentDashboardDto.Counts(
                totalAttendance,
                present,
                absent,
                subjects.size()
        );

        String courseName = student.getCourse() != null ? student.getCourse().getCourseName() : "";
        String sessionLabel = student.getSessionYear() != null ? student.getSessionYear().getLabel() : "";

        return new StudentDashboardDto(counts, courseName, sessionLabel, subjectAttendance);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<StudentSubjectDto> getSubjects(Long userId) {
        Student student = findStudentByUserId(userId);
        List<Subject> subjects = student.getCourse() != null
                ? subjectRepository.findByCourseId(student.getCourse().getId())
                : List.of();
        List<StudentSubjectDto> items = subjects.stream()
                .map(entityMapper::toStudentSubjectDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<StudentAttendanceRowDto> getAttendance(
            Long userId,
            Long subjectId,
            String startDate,
            String endDate) {
        Student student = findStudentByUserId(userId);

        LocalDate start = null;
        LocalDate end = null;
        String trimmedStart = startDate != null ? startDate.trim() : "";
        String trimmedEnd = endDate != null ? endDate.trim() : "";
        if (!trimmedStart.isEmpty() && !trimmedEnd.isEmpty()) {
            try {
                start = LocalDate.parse(trimmedStart, DateTimeFormatter.ISO_LOCAL_DATE);
                end = LocalDate.parse(trimmedEnd, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException ex) {
                throw new BadRequestException("Invalid date range format.");
            }
        }

        List<AttendanceReport> reports = subjectId != null
                ? attendanceReportRepository.findByStudentIdAndAttendanceSubjectIdOrderByAttendanceAttendanceDateDesc(
                        student.getId(), subjectId)
                : attendanceReportRepository.findByStudentIdOrderByAttendanceAttendanceDateDesc(student.getId());

        final LocalDate filterStart = start;
        final LocalDate filterEnd = end;
        List<StudentAttendanceRowDto> items = reports.stream()
                .filter(report -> isWithinDateRange(report, filterStart, filterEnd))
                .map(entityMapper::toStudentAttendanceRowDto)
                .toList();

        return new ItemsResponse<>(items);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<StudentResultRowDto> getResults(Long userId) {
        Student student = findStudentByUserId(userId);
        List<StudentResultRowDto> items = studentResultRepository.findByStudentIdOrderByIdDesc(student.getId())
                .stream()
                .sorted(Comparator.comparing(StudentResult::getId))
                .map(entityMapper::toStudentResultRowDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<LeaveReportDto> getLeaves(Long userId) {
        Student student = findStudentByUserId(userId);
        List<LeaveReportDto> items = leaveReportStudentRepository.findByStudentIdOrderByIdDesc(student.getId())
                .stream()
                .map(entityMapper::toLeaveReportDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.LEAVE_APPLY, resourceType = "LeaveReportStudent")
    public Map<String, Object> applyLeave(Long userId, LeaveApplyRequest request) {
        Student student = findStudentByUserId(userId);
        String leaveDate = request.leaveDate() != null ? request.leaveDate().trim() : "";
        String leaveMessage = request.leaveMessage() != null ? request.leaveMessage().trim() : "";
        if (leaveDate.isEmpty() || leaveMessage.isEmpty()) {
            throw new BadRequestException("Leave date and reason are required.");
        }

        LeaveReportStudent leave = new LeaveReportStudent();
        leave.setStudent(student);
        leave.setLeaveDate(leaveDate);
        leave.setLeaveMessage(leaveMessage);
        leave.setLeaveStatus(LeaveStatus.PENDING.getCode());

        LeaveReportStudent saved = leaveReportStudentRepository.save(leave);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        response.put("leave_status", saved.getLeaveStatus());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ItemsResponse<FeedbackDto> getFeedback(Long userId) {
        Student student = findStudentByUserId(userId);
        List<FeedbackDto> items = feedbackStudentRepository.findByStudentIdOrderByIdDesc(student.getId())
                .stream()
                .map(entityMapper::toFeedbackDto)
                .toList();
        return new ItemsResponse<>(items);
    }

    @Override
    @Audited(action = AuditAction.FEEDBACK_SUBMIT, resourceType = "FeedbackStudent")
    public Map<String, Object> submitFeedback(Long userId, FeedbackRequest request) {
        Student student = findStudentByUserId(userId);
        String feedbackMessage = request.feedback() != null ? request.feedback().trim() : "";
        if (feedbackMessage.isEmpty()) {
            throw new BadRequestException("Feedback message is required.");
        }

        FeedbackStudent feedback = new FeedbackStudent();
        feedback.setStudent(student);
        feedback.setFeedback(feedbackMessage);
        feedback.setFeedbackReply("");

        FeedbackStudent saved = feedbackStudentRepository.save(feedback);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        return response;
    }

    private Student findStudentByUserId(Long userId) {
        return studentRepository.findByAdminId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    private static boolean isWithinDateRange(AttendanceReport report, LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return true;
        }
        Attendance attendance = report.getAttendance();
        if (attendance == null || attendance.getAttendanceDate() == null) {
            return false;
        }
        LocalDate date = attendance.getAttendanceDate();
        return !date.isBefore(start) && !date.isAfter(end);
    }
}
