package com.sms.mapper;

import com.sms.domain.entity.Attendance;
import com.sms.domain.entity.AttendanceReport;
import com.sms.domain.entity.AuditLog;
import com.sms.domain.entity.Course;
import com.sms.domain.entity.FeedbackStaff;
import com.sms.domain.entity.FeedbackStudent;
import com.sms.domain.entity.LeaveReportStaff;
import com.sms.domain.entity.LeaveReportStudent;
import com.sms.domain.entity.SessionYear;
import com.sms.domain.entity.Staff;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.StudentResult;
import com.sms.domain.entity.Subject;
import com.sms.domain.entity.User;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.AuditLogDto;
import com.sms.dto.response.CourseDto;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.MeResponse;
import com.sms.dto.response.SessionYearDto;
import com.sms.dto.response.StaffDto;
import com.sms.dto.response.StaffResultDto;
import com.sms.dto.response.StaffStudentRowDto;
import com.sms.dto.response.StudentAttendanceRowDto;
import com.sms.dto.response.StudentDto;
import com.sms.dto.response.StudentResultRowDto;
import com.sms.dto.response.StudentSubjectDto;
import com.sms.dto.response.SubjectDto;
import com.sms.dto.response.UserDto;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Maps JPA domain entities to API response DTO records.
 */
@Component
public class EntityMapper {

    private static final double PASSING_EXAM_MARKS = 40.0;

    public UserDto toUserDto(User user) {
        if (user == null) {
            return null;
        }
        String userType = user.getUserType() != null ? user.getUserType().getCode() : null;
        String role = user.getUserType() != null
                ? user.getUserType().getLabel()
                : (user.getRole() != null && user.getRole().getName() != null
                        ? user.getRole().getName().name()
                        : null);
        List<String> permissions = user.getRole() != null && user.getRole().getPermissions() != null
                ? user.getRole().getPermissions().stream()
                        .map(permission -> permission.getName().name())
                        .sorted()
                        .toList()
                : List.of();

        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getFullName(),
                userType,
                role,
                permissions,
                user.getLastLogin(),
                user.getDateJoined()
        );
    }

    public MeResponse toMeResponse(User user) {
        return new MeResponse(toUserDto(user), null, null, null, null);
    }

    public MeResponse toMeResponse(Staff staff) {
        if (staff == null) {
            return null;
        }
        return new MeResponse(
                toUserDto(staff.getAdmin()),
                staff.getAddress(),
                null,
                null,
                null
        );
    }

    public MeResponse toMeResponse(Student student) {
        if (student == null) {
            return null;
        }
        Course course = student.getCourse();
        SessionYear sessionYear = student.getSessionYear();
        return new MeResponse(
                toUserDto(student.getAdmin()),
                student.getAddress(),
                student.getGender(),
                course != null ? course.getCourseName() : null,
                sessionYear != null ? sessionYear.getLabel() : null
        );
    }

    public MeResponse toMeResponse(User user, Staff staff, Student student) {
        if (student != null) {
            return toMeResponse(student);
        }
        if (staff != null) {
            return toMeResponse(staff);
        }
        return toMeResponse(user);
    }

    public StaffDto toStaffDto(Staff staff) {
        if (staff == null) {
            return null;
        }
        User admin = staff.getAdmin();
        return new StaffDto(
                staff.getId(),
                admin != null ? admin.getId() : null,
                admin != null ? admin.getFirstName() : null,
                admin != null ? admin.getLastName() : null,
                admin != null ? admin.getFullName() : null,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getEmail() : null,
                staff.getAddress(),
                admin != null ? admin.getLastLogin() : null,
                admin != null ? admin.getDateJoined() : null
        );
    }

    public StudentDto toStudentDto(Student student) {
        if (student == null) {
            return null;
        }
        User admin = student.getAdmin();
        Course course = student.getCourse();
        SessionYear sessionYear = student.getSessionYear();
        return new StudentDto(
                student.getId(),
                admin != null ? admin.getId() : null,
                admin != null ? admin.getFirstName() : null,
                admin != null ? admin.getLastName() : null,
                admin != null ? admin.getFullName() : null,
                admin != null ? admin.getUsername() : null,
                admin != null ? admin.getEmail() : null,
                student.getAddress(),
                student.getGender(),
                normalizeProfilePic(student.getProfilePic()),
                course != null ? course.getId() : null,
                course != null ? course.getCourseName() : null,
                sessionYear != null ? sessionYear.getId() : null,
                sessionYear != null ? sessionYear.getLabel() : null,
                admin != null ? admin.getLastLogin() : null,
                admin != null ? admin.getDateJoined() : null
        );
    }

    public CourseDto toCourseDto(Course course) {
        if (course == null) {
            return null;
        }
        return new CourseDto(
                course.getId(),
                course.getCourseName(),
                course.getCreatedAt()
        );
    }

    public SubjectDto toSubjectDto(Subject subject) {
        if (subject == null) {
            return null;
        }
        Course course = subject.getCourse();
        User staff = subject.getStaff();
        return new SubjectDto(
                subject.getId(),
                subject.getSubjectName(),
                course != null ? course.getId() : null,
                course != null ? course.getCourseName() : null,
                staff != null ? staff.getId() : null,
                staff != null ? staff.getFullName() : null,
                subject.getCreatedAt()
        );
    }

    public SessionYearDto toSessionYearDto(SessionYear sessionYear) {
        if (sessionYear == null) {
            return null;
        }
        return new SessionYearDto(
                sessionYear.getId(),
                sessionYear.getSessionStartYear(),
                sessionYear.getSessionEndYear(),
                sessionYear.getLabel()
        );
    }

    public StaffStudentRowDto toStaffStudentRowDto(Student student, StudentResult existingResult) {
        if (student == null) {
            return null;
        }
        User admin = student.getAdmin();
        StaffStudentRowDto.ExistingResult existing = existingResult != null
                ? new StaffStudentRowDto.ExistingResult(
                        existingResult.getId(),
                        existingResult.getSubjectAssignmentMarks(),
                        existingResult.getSubjectExamMarks()
                )
                : null;
        return new StaffStudentRowDto(
                student.getId(),
                admin != null ? admin.getId() : null,
                admin != null ? admin.getFullName() : null,
                admin != null ? admin.getEmail() : null,
                existing
        );
    }

    public AttendanceSummaryDto toAttendanceSummaryDto(Attendance attendance) {
        if (attendance == null) {
            return null;
        }
        SessionYear sessionYear = attendance.getSessionYear();
        return new AttendanceSummaryDto(
                attendance.getId(),
                attendance.getAttendanceDate(),
                sessionYear != null ? sessionYear.getId() : null
        );
    }

    public AttendanceDetailDto toAttendanceDetailDto(Attendance attendance, List<AttendanceReport> reports) {
        if (attendance == null) {
            return null;
        }
        List<AttendanceDetailDto.Item> items = reports != null
                ? reports.stream().map(this::toAttendanceDetailItem).toList()
                : List.of();
        return new AttendanceDetailDto(
                attendance.getId(),
                attendance.getAttendanceDate(),
                items
        );
    }

    public AttendanceDetailDto.Item toAttendanceDetailItem(AttendanceReport report) {
        if (report == null) {
            return null;
        }
        Student student = report.getStudent();
        User admin = student != null ? student.getAdmin() : null;
        Long adminId = admin != null ? admin.getId() : null;
        return new AttendanceDetailDto.Item(
                adminId,
                adminId,
                admin != null ? admin.getFullName() : null,
                report.isStatus()
        );
    }

    public StaffResultDto toStaffResultDto(StudentResult result) {
        if (result == null) {
            return null;
        }
        Student student = result.getStudent();
        User studentAdmin = student != null ? student.getAdmin() : null;
        Subject subject = result.getSubject();
        return new StaffResultDto(
                result.getId(),
                studentAdmin != null ? studentAdmin.getId() : null,
                studentAdmin != null ? studentAdmin.getFullName() : null,
                subject != null ? subject.getId() : null,
                subject != null ? subject.getSubjectName() : null,
                result.getSubjectAssignmentMarks(),
                result.getSubjectExamMarks()
        );
    }

    public StudentSubjectDto toStudentSubjectDto(Subject subject) {
        if (subject == null) {
            return null;
        }
        User staff = subject.getStaff();
        return new StudentSubjectDto(
                subject.getId(),
                subject.getSubjectName(),
                staff != null ? staff.getFullName() : null
        );
    }

    public StudentAttendanceRowDto toStudentAttendanceRowDto(AttendanceReport report) {
        if (report == null) {
            return null;
        }
        Attendance attendance = report.getAttendance();
        Subject subject = attendance != null ? attendance.getSubject() : null;
        return new StudentAttendanceRowDto(
                report.getId(),
                subject != null ? subject.getSubjectName() : null,
                attendance != null ? attendance.getAttendanceDate() : null,
                report.isStatus()
        );
    }

    public StudentResultRowDto toStudentResultRowDto(StudentResult result) {
        if (result == null) {
            return null;
        }
        Subject subject = result.getSubject();
        double assignmentMarks = result.getSubjectAssignmentMarks();
        double examMarks = result.getSubjectExamMarks();
        double totalMarks = assignmentMarks + examMarks;
        boolean passed = examMarks >= PASSING_EXAM_MARKS;
        return new StudentResultRowDto(
                result.getId(),
                subject != null ? subject.getSubjectName() : null,
                assignmentMarks,
                examMarks,
                totalMarks,
                passed
        );
    }

    public LeaveReportDto toLeaveReportDto(LeaveReportStaff leave) {
        if (leave == null) {
            return null;
        }
        Staff staff = leave.getStaff();
        User admin = staff != null ? staff.getAdmin() : null;
        return new LeaveReportDto(
                leave.getId(),
                staff != null ? staff.getId() : null,
                admin != null ? admin.getFullName() : null,
                leave.getLeaveDate(),
                leave.getLeaveMessage(),
                leave.getLeaveStatus(),
                leave.getCreatedAt()
        );
    }

    public LeaveReportDto toLeaveReportDto(LeaveReportStudent leave) {
        if (leave == null) {
            return null;
        }
        Student student = leave.getStudent();
        User admin = student != null ? student.getAdmin() : null;
        return new LeaveReportDto(
                leave.getId(),
                student != null ? student.getId() : null,
                admin != null ? admin.getFullName() : null,
                leave.getLeaveDate(),
                leave.getLeaveMessage(),
                leave.getLeaveStatus(),
                leave.getCreatedAt()
        );
    }

    public FeedbackDto toFeedbackDto(FeedbackStaff feedback) {
        if (feedback == null) {
            return null;
        }
        Staff staff = feedback.getStaff();
        User admin = staff != null ? staff.getAdmin() : null;
        return new FeedbackDto(
                feedback.getId(),
                staff != null ? staff.getId() : null,
                admin != null ? admin.getFullName() : null,
                null,
                feedback.getFeedback(),
                feedback.getFeedbackReply(),
                feedback.getCreatedAt()
        );
    }

    public FeedbackDto toFeedbackDto(FeedbackStudent feedback) {
        if (feedback == null) {
            return null;
        }
        Student student = feedback.getStudent();
        User admin = student != null ? student.getAdmin() : null;
        SessionYear sessionYear = student != null ? student.getSessionYear() : null;
        return new FeedbackDto(
                feedback.getId(),
                student != null ? student.getId() : null,
                admin != null ? admin.getFullName() : null,
                sessionYear != null ? sessionYear.getLabel() : null,
                feedback.getFeedback(),
                feedback.getFeedbackReply(),
                feedback.getCreatedAt()
        );
    }

    public AuditLogDto toAuditLogDto(AuditLog log) {
        if (log == null) {
            return null;
        }
        return new AuditLogDto(
                log.getId(),
                log.getActorId(),
                log.getActorEmail(),
                log.getActorRole(),
                log.getAction() != null ? log.getAction().name() : null,
                log.getResourceType(),
                log.getResourceId(),
                log.getStatus() != null ? log.getStatus().name() : null,
                log.getDetails(),
                log.getIpAddress(),
                log.getRequestId(),
                log.getCreatedAt()
        );
    }

    public String normalizeProfilePic(String profilePic) {
        if (profilePic == null || profilePic.isBlank()) {
            return "";
        }
        String trimmed = profilePic.trim();
        if (trimmed.startsWith("/") || trimmed.toLowerCase(Locale.ROOT).startsWith("http")) {
            return trimmed;
        }
        return "/media/" + trimmed;
    }
}
