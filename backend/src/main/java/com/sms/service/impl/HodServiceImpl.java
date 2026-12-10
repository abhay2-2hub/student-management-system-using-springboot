package com.sms.service.impl;

import com.sms.audit.Audited;
import com.sms.domain.entity.Attendance;
import com.sms.domain.entity.AttendanceReport;
import com.sms.domain.entity.Course;
import com.sms.domain.entity.FeedbackStaff;
import com.sms.domain.entity.FeedbackStudent;
import com.sms.domain.entity.LeaveReportStaff;
import com.sms.domain.entity.LeaveReportStudent;
import com.sms.domain.entity.Role;
import com.sms.domain.entity.SessionYear;
import com.sms.domain.entity.Staff;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.Subject;
import com.sms.domain.entity.User;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.LeaveStatus;
import com.sms.domain.enums.RoleName;
import com.sms.domain.enums.UserType;
import com.sms.dto.request.CourseRequest;
import com.sms.dto.request.CreateStaffRequest;
import com.sms.dto.request.CreateStudentRequest;
import com.sms.dto.request.FeedbackReplyRequest;
import com.sms.dto.request.SessionYearRequest;
import com.sms.dto.request.SubjectRequest;
import com.sms.dto.request.UpdateStaffRequest;
import com.sms.dto.request.UpdateStudentRequest;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.CourseDto;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.HodDashboardDto;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.SessionYearDto;
import com.sms.dto.response.StaffDto;
import com.sms.dto.response.StudentDto;
import com.sms.dto.response.SubjectDto;
import com.sms.exception.BadRequestException;
import com.sms.exception.DuplicateResourceException;
import com.sms.exception.ResourceNotFoundException;
import com.sms.mapper.EntityMapper;
import com.sms.repository.AttendanceReportRepository;
import com.sms.repository.AttendanceRepository;
import com.sms.repository.CourseRepository;
import com.sms.repository.FeedbackStaffRepository;
import com.sms.repository.FeedbackStudentRepository;
import com.sms.repository.LeaveReportStaffRepository;
import com.sms.repository.LeaveReportStudentRepository;
import com.sms.repository.NotificationStaffRepository;
import com.sms.repository.NotificationStudentRepository;
import com.sms.repository.RoleRepository;
import com.sms.repository.SessionYearRepository;
import com.sms.repository.StaffRepository;
import com.sms.repository.StudentRepository;
import com.sms.repository.StudentResultRepository;
import com.sms.repository.SubjectRepository;
import com.sms.repository.UserRepository;
import com.sms.service.HodService;
import com.sms.service.MediaStorageService;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Default implementation of {@link HodService}.
 */
@Service
@Transactional
public class HodServiceImpl implements HodService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final StaffRepository staffRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final SubjectRepository subjectRepository;
    private final SessionYearRepository sessionYearRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceReportRepository attendanceReportRepository;
    private final LeaveReportStudentRepository leaveReportStudentRepository;
    private final LeaveReportStaffRepository leaveReportStaffRepository;
    private final FeedbackStudentRepository feedbackStudentRepository;
    private final FeedbackStaffRepository feedbackStaffRepository;
    private final NotificationStudentRepository notificationStudentRepository;
    private final NotificationStaffRepository notificationStaffRepository;
    private final StudentResultRepository studentResultRepository;
    private final PasswordEncoder passwordEncoder;
    private final MediaStorageService mediaStorageService;
    private final EntityMapper entityMapper;

    public HodServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            StaffRepository staffRepository,
            StudentRepository studentRepository,
            CourseRepository courseRepository,
            SubjectRepository subjectRepository,
            SessionYearRepository sessionYearRepository,
            AttendanceRepository attendanceRepository,
            AttendanceReportRepository attendanceReportRepository,
            LeaveReportStudentRepository leaveReportStudentRepository,
            LeaveReportStaffRepository leaveReportStaffRepository,
            FeedbackStudentRepository feedbackStudentRepository,
            FeedbackStaffRepository feedbackStaffRepository,
            NotificationStudentRepository notificationStudentRepository,
            NotificationStaffRepository notificationStaffRepository,
            StudentResultRepository studentResultRepository,
            PasswordEncoder passwordEncoder,
            MediaStorageService mediaStorageService,
            EntityMapper entityMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.staffRepository = staffRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.subjectRepository = subjectRepository;
        this.sessionYearRepository = sessionYearRepository;
        this.attendanceRepository = attendanceRepository;
        this.attendanceReportRepository = attendanceReportRepository;
        this.leaveReportStudentRepository = leaveReportStudentRepository;
        this.leaveReportStaffRepository = leaveReportStaffRepository;
        this.feedbackStudentRepository = feedbackStudentRepository;
        this.feedbackStaffRepository = feedbackStaffRepository;
        this.notificationStudentRepository = notificationStudentRepository;
        this.notificationStaffRepository = notificationStaffRepository;
        this.studentResultRepository = studentResultRepository;
        this.passwordEncoder = passwordEncoder;
        this.mediaStorageService = mediaStorageService;
        this.entityMapper = entityMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public HodDashboardDto getDashboard() {
        List<Course> courses = courseRepository.findAll();
        List<Subject> subjects = subjectRepository.findAll();
        List<Staff> staffs = staffRepository.findAll();
        List<Student> students = studentRepository.findAll();
        List<Attendance> attendances = attendanceRepository.findAll();
        List<AttendanceReport> attendanceReports = attendanceReportRepository.findAll();
        List<LeaveReportStudent> studentLeaves = leaveReportStudentRepository.findAll();
        List<LeaveReportStaff> staffLeaves = leaveReportStaffRepository.findAll();
        List<FeedbackStudent> studentFeedbacks = feedbackStudentRepository.findAll();
        List<FeedbackStaff> staffFeedbacks = feedbackStaffRepository.findAll();

        Map<Long, Long> studentsByCourse = new HashMap<>();
        for (Student student : students) {
            if (student.getCourse() != null) {
                studentsByCourse.merge(student.getCourse().getId(), 1L, Long::sum);
            }
        }

        Map<Long, Long> subjectsByCourse = new HashMap<>();
        for (Subject subject : subjects) {
            if (subject.getCourse() != null) {
                subjectsByCourse.merge(subject.getCourse().getId(), 1L, Long::sum);
            }
        }

        Map<Long, Long> attendanceBySubject = new HashMap<>();
        Map<Long, Long> attendanceByStaffUser = new HashMap<>();
        for (Attendance attendance : attendances) {
            Subject subject = attendance.getSubject();
            if (subject != null) {
                attendanceBySubject.merge(subject.getId(), 1L, Long::sum);
                if (subject.getStaff() != null) {
                    attendanceByStaffUser.merge(subject.getStaff().getId(), 1L, Long::sum);
                }
            }
        }

        Map<Long, Long> approvedStaffLeaves = new HashMap<>();
        long pendingStaffLeaveCount = 0;
        for (LeaveReportStaff leave : staffLeaves) {
            if (leave.getLeaveStatus() == LeaveStatus.PENDING.getCode()) {
                pendingStaffLeaveCount++;
            } else if (leave.getLeaveStatus() == LeaveStatus.APPROVED.getCode() && leave.getStaff() != null) {
                approvedStaffLeaves.merge(leave.getStaff().getId(), 1L, Long::sum);
            }
        }

        Map<Long, Long> approvedStudentLeaves = new HashMap<>();
        long pendingStudentLeaveCount = 0;
        for (LeaveReportStudent leave : studentLeaves) {
            if (leave.getLeaveStatus() == LeaveStatus.PENDING.getCode()) {
                pendingStudentLeaveCount++;
            } else if (leave.getLeaveStatus() == LeaveStatus.APPROVED.getCode() && leave.getStudent() != null) {
                approvedStudentLeaves.merge(leave.getStudent().getId(), 1L, Long::sum);
            }
        }

        Map<Long, Long> presentByStudent = new HashMap<>();
        Map<Long, Long> absentByStudent = new HashMap<>();
        for (AttendanceReport report : attendanceReports) {
            if (report.getStudent() != null) {
                Long studentId = report.getStudent().getId();
                if (report.isStatus()) {
                    presentByStudent.merge(studentId, 1L, Long::sum);
                } else {
                    absentByStudent.merge(studentId, 1L, Long::sum);
                }
            }
        }

        long unrepliedStudentFeedback = studentFeedbacks.stream()
                .filter(fb -> fb.getFeedbackReply() == null || fb.getFeedbackReply().isBlank())
                .count();
        long unrepliedStaffFeedback = staffFeedbacks.stream()
                .filter(fb -> fb.getFeedbackReply() == null || fb.getFeedbackReply().isBlank())
                .count();

        HodDashboardDto.Counts counts = new HodDashboardDto.Counts(
                students.size(),
                staffs.size(),
                courses.size(),
                subjects.size(),
                pendingStudentLeaveCount,
                pendingStaffLeaveCount,
                unrepliedStudentFeedback,
                unrepliedStaffFeedback
        );

        List<HodDashboardDto.CourseBreakdown> courseBreakdown = courses.stream()
                .map(c -> new HodDashboardDto.CourseBreakdown(
                        c.getCourseName(),
                        studentsByCourse.getOrDefault(c.getId(), 0L),
                        subjectsByCourse.getOrDefault(c.getId(), 0L)
                ))
                .toList();

        List<HodDashboardDto.SubjectBreakdown> subjectBreakdown = subjects.stream()
                .map(s -> new HodDashboardDto.SubjectBreakdown(
                        s.getSubjectName(),
                        s.getCourse() != null ? s.getCourse().getCourseName() : "",
                        attendanceBySubject.getOrDefault(s.getId(), 0L)
                ))
                .toList();

        List<HodDashboardDto.StaffActivity> staffActivity = staffs.stream()
                .map(st -> {
                    User admin = st.getAdmin();
                    long sessions = admin != null ? attendanceByStaffUser.getOrDefault(admin.getId(), 0L) : 0L;
                    long leaves = approvedStaffLeaves.getOrDefault(st.getId(), 0L);
                    return new HodDashboardDto.StaffActivity(
                            admin != null ? admin.getFullName() : "",
                            sessions,
                            leaves
                    );
                })
                .toList();

        List<HodDashboardDto.StudentActivity> studentActivity = students.stream()
                .map(stu -> {
                    User admin = stu.getAdmin();
                    long present = presentByStudent.getOrDefault(stu.getId(), 0L);
                    long absent = absentByStudent.getOrDefault(stu.getId(), 0L);
                    long leaves = approvedStudentLeaves.getOrDefault(stu.getId(), 0L);
                    return new HodDashboardDto.StudentActivity(
                            admin != null ? admin.getFullName() : "",
                            present,
                            absent + leaves
                    );
                })
                .toList();

        return new HodDashboardDto(counts, courseBreakdown, subjectBreakdown, staffActivity, studentActivity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffDto> listStaff() {
        return staffRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toStaffDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.STAFF_CREATE, resourceType = "STAFF")
    public StaffDto createStaff(CreateStaffRequest request) {
        String firstName = requireNonBlank(request.firstName(), "First name is required");
        String lastName = requireNonBlank(request.lastName(), "Last name is required");
        String username = requireNonBlank(request.username(), "Username is required");
        String email = requireValidEmail(request.email());
        String password = requireNonBlank(request.password(), "Password is required");
        String address = trimToEmpty(request.address());

        validateUniqueNewUser(email, username);

        Role staffRole = getRoleOrThrow(RoleName.ROLE_STAFF);
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setUserType(UserType.STAFF);
        user.setRole(staffRole);
        user.setActive(true);
        user.setStaffFlag(false);
        user.setSuperuserFlag(false);
        user.setDateJoined(LocalDateTime.now());
        User savedUser = userRepository.save(user);

        Staff staff = staffRepository.save(new Staff(savedUser, address));
        return entityMapper.toStaffDto(staff);
    }

    @Override
    @Audited(action = AuditAction.STAFF_UPDATE, resourceType = "STAFF")
    public StaffDto updateStaff(Long adminId, UpdateStaffRequest request) {
        Staff staff = staffRepository.findByAdminId(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found."));
        User user = staff.getAdmin();

        String firstName = requireNonBlank(request.firstName(), "First name is required");
        String lastName = requireNonBlank(request.lastName(), "Last name is required");
        String username = requireNonBlank(request.username(), "Username is required");
        String email = requireValidEmail(request.email());

        validateUniqueExistingUser(email, username, user.getId());

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setEmail(email);
        userRepository.save(user);

        if (request.address() != null) {
            staff.setAddress(request.address().trim());
        }
        Staff saved = staffRepository.save(staff);
        return entityMapper.toStaffDto(saved);
    }

    @Override
    @Audited(action = AuditAction.STAFF_DELETE, resourceType = "STAFF")
    public void deleteStaff(Long adminId) {
        Staff staff = staffRepository.findByAdminId(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found."));
        deleteStaffCascade(staff);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentDto> listStudents() {
        return studentRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toStudentDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.STUDENT_CREATE, resourceType = "STUDENT")
    public StudentDto createStudent(CreateStudentRequest request, MultipartFile profilePic) {
        String firstName = requireNonBlank(request.firstName(), "First name is required");
        String lastName = requireNonBlank(request.lastName(), "Last name is required");
        String username = requireNonBlank(request.username(), "Username is required");
        String email = requireValidEmail(request.email());
        String password = requireNonBlank(request.password(), "Password is required");
        if (request.courseId() == null) {
            throw new BadRequestException("Course ID is required");
        }
        if (request.sessionYearId() == null) {
            throw new BadRequestException("Session year ID is required");
        }

        validateUniqueNewUser(email, username);

        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new BadRequestException("Invalid course."));
        SessionYear sessionYear = sessionYearRepository.findById(request.sessionYearId())
                .orElseThrow(() -> new BadRequestException("Invalid session year."));

        String profilePicPath = "";
        if (profilePic != null && !profilePic.isEmpty()) {
            profilePicPath = mediaStorageService.store(profilePic);
        }

        Role studentRole = getRoleOrThrow(RoleName.ROLE_STUDENT);
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setUserType(UserType.STUDENT);
        user.setRole(studentRole);
        user.setActive(true);
        user.setStaffFlag(false);
        user.setSuperuserFlag(false);
        user.setDateJoined(LocalDateTime.now());
        User savedUser = userRepository.save(user);

        Student student = new Student();
        student.setAdmin(savedUser);
        student.setCourse(course);
        student.setSessionYear(sessionYear);
        student.setGender(trimToEmpty(request.gender()));
        student.setAddress(trimToEmpty(request.address()));
        student.setProfilePic(profilePicPath);
        Student savedStudent = studentRepository.save(student);
        return entityMapper.toStudentDto(savedStudent);
    }

    @Override
    @Audited(action = AuditAction.STUDENT_UPDATE, resourceType = "STUDENT")
    public StudentDto updateStudent(Long adminId, UpdateStudentRequest request, MultipartFile profilePic) {
        Student student = studentRepository.findByAdminId(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        User user = student.getAdmin();

        String firstName = requireNonBlank(request.firstName(), "First name is required");
        String lastName = requireNonBlank(request.lastName(), "Last name is required");
        String username = requireNonBlank(request.username(), "Username is required");
        String email = requireValidEmail(request.email());
        if (request.courseId() == null) {
            throw new BadRequestException("Course ID is required");
        }
        if (request.sessionYearId() == null) {
            throw new BadRequestException("Session year ID is required");
        }

        validateUniqueExistingUser(email, username, user.getId());

        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new BadRequestException("Invalid course."));
        SessionYear sessionYear = sessionYearRepository.findById(request.sessionYearId())
                .orElseThrow(() -> new BadRequestException("Invalid session year."));

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUsername(username);
        user.setEmail(email);
        userRepository.save(user);

        student.setCourse(course);
        student.setSessionYear(sessionYear);
        if (request.gender() != null && !request.gender().isBlank()) {
            student.setGender(request.gender().trim());
        }
        if (request.address() != null) {
            student.setAddress(request.address().trim());
        }
        if (profilePic != null && !profilePic.isEmpty()) {
            student.setProfilePic(mediaStorageService.store(profilePic));
        }
        Student saved = studentRepository.save(student);
        return entityMapper.toStudentDto(saved);
    }

    @Override
    @Audited(action = AuditAction.STUDENT_DELETE, resourceType = "STUDENT")
    public void deleteStudent(Long adminId) {
        Student student = studentRepository.findByAdminId(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        deleteStudentCascade(student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCourses() {
        return courseRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toCourseDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.COURSE_CREATE, resourceType = "COURSE")
    public CourseDto createCourse(CourseRequest request) {
        String courseName = requireNonBlank(request.courseName(), "Course name is required");
        if (courseRepository.existsByCourseNameIgnoreCase(courseName)) {
            throw new DuplicateResourceException("A course with this name already exists.");
        }
        Course saved = courseRepository.save(new Course(courseName));
        return entityMapper.toCourseDto(saved);
    }

    @Override
    @Audited(action = AuditAction.COURSE_UPDATE, resourceType = "COURSE")
    public CourseDto updateCourse(Long courseId, CourseRequest request) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        String courseName = requireNonBlank(request.courseName(), "Course name is required");
        if (courseRepository.existsByCourseNameIgnoreCaseAndIdNot(courseName, courseId)) {
            throw new DuplicateResourceException("A course with this name already exists.");
        }
        course.setCourseName(courseName);
        return entityMapper.toCourseDto(courseRepository.save(course));
    }

    @Override
    @Audited(action = AuditAction.COURSE_DELETE, resourceType = "COURSE")
    public void deleteCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        List<Student> students = studentRepository.findByCourseId(courseId);
        for (Student student : students) {
            deleteStudentCascade(student);
        }

        List<Subject> subjects = subjectRepository.findByCourseId(courseId);
        for (Subject subject : subjects) {
            deleteSubjectCascade(subject);
        }

        flushDeletes();
        courseRepository.delete(course);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectDto> listSubjects() {
        return subjectRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toSubjectDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.SUBJECT_CREATE, resourceType = "SUBJECT")
    public SubjectDto createSubject(SubjectRequest request) {
        String subjectName = requireNonBlank(request.subjectName(), "Subject name is required");
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new BadRequestException("Invalid course."));
        User staffUser = resolveStaffUser(request.staffId());

        Subject subject = subjectRepository.save(new Subject(subjectName, course, staffUser));
        return entityMapper.toSubjectDto(subject);
    }

    @Override
    @Audited(action = AuditAction.SUBJECT_UPDATE, resourceType = "SUBJECT")
    public SubjectDto updateSubject(Long subjectId, SubjectRequest request) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        String subjectName = requireNonBlank(request.subjectName(), "Subject name is required");
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new BadRequestException("Invalid course."));
        User staffUser = resolveStaffUser(request.staffId());

        subject.setSubjectName(subjectName);
        subject.setCourse(course);
        subject.setStaff(staffUser);
        return entityMapper.toSubjectDto(subjectRepository.save(subject));
    }

    @Override
    @Audited(action = AuditAction.SUBJECT_DELETE, resourceType = "SUBJECT")
    public void deleteSubject(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        deleteSubjectCascade(subject);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionYearDto> listSessions() {
        return sessionYearRepository.findAllByOrderBySessionStartYearDesc().stream()
                .map(entityMapper::toSessionYearDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.SESSION_CREATE, resourceType = "SESSION_YEAR")
    public SessionYearDto createSession(SessionYearRequest request) {
        validateSessionDates(request);
        SessionYear saved = sessionYearRepository.save(
                new SessionYear(request.sessionStartYear(), request.sessionEndYear())
        );
        return entityMapper.toSessionYearDto(saved);
    }

    @Override
    @Audited(action = AuditAction.SESSION_UPDATE, resourceType = "SESSION_YEAR")
    public SessionYearDto updateSession(Long sessionId, SessionYearRequest request) {
        SessionYear sessionYear = sessionYearRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session year not found."));
        validateSessionDates(request);
        sessionYear.setSessionStartYear(request.sessionStartYear());
        sessionYear.setSessionEndYear(request.sessionEndYear());
        return entityMapper.toSessionYearDto(sessionYearRepository.save(sessionYear));
    }

    @Override
    @Audited(action = AuditAction.SESSION_DELETE, resourceType = "SESSION_YEAR")
    public void deleteSession(Long sessionId) {
        SessionYear sessionYear = sessionYearRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session year not found."));

        List<Student> students = studentRepository.findAllByOrderByIdDesc().stream()
                .filter(s -> s.getSessionYear() != null && sessionId.equals(s.getSessionYear().getId()))
                .toList();
        for (Student student : students) {
            deleteStudentCascade(student);
        }

        List<Attendance> attendances = attendanceRepository.findAll().stream()
                .filter(a -> a.getSessionYear() != null && sessionId.equals(a.getSessionYear().getId()))
                .toList();
        for (Attendance attendance : attendances) {
            deleteAttendanceCascade(attendance);
        }

        flushDeletes();
        sessionYearRepository.delete(sessionYear);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceSummaryDto> listAttendance(Long subjectId, Long sessionYearId) {
        if (subjectId == null || sessionYearId == null) {
            throw new BadRequestException("subject_id and session_year_id are required.");
        }
        return attendanceRepository.findBySubjectIdAndSessionYearIdOrderByAttendanceDateDesc(subjectId, sessionYearId)
                .stream()
                .map(entityMapper::toAttendanceSummaryDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceDetailDto getAttendanceDetail(Long attendanceId) {
        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
        List<AttendanceReport> reports = attendanceReportRepository.findByAttendanceId(attendanceId);
        return entityMapper.toAttendanceDetailDto(attendance, reports);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveReportDto> listStudentLeaves() {
        return leaveReportStudentRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toLeaveReportDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.LEAVE_APPROVE, resourceType = "LEAVE_STUDENT")
    public Map<String, Object> approveStudentLeave(Long leaveId) {
        return updateStudentLeaveStatus(leaveId, LeaveStatus.APPROVED);
    }

    @Override
    @Audited(action = AuditAction.LEAVE_REJECT, resourceType = "LEAVE_STUDENT")
    public Map<String, Object> rejectStudentLeave(Long leaveId) {
        return updateStudentLeaveStatus(leaveId, LeaveStatus.REJECTED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveReportDto> listStaffLeaves() {
        return leaveReportStaffRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toLeaveReportDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.LEAVE_APPROVE, resourceType = "LEAVE_STAFF")
    public Map<String, Object> approveStaffLeave(Long leaveId) {
        return updateStaffLeaveStatus(leaveId, LeaveStatus.APPROVED);
    }

    @Override
    @Audited(action = AuditAction.LEAVE_REJECT, resourceType = "LEAVE_STAFF")
    public Map<String, Object> rejectStaffLeave(Long leaveId) {
        return updateStaffLeaveStatus(leaveId, LeaveStatus.REJECTED);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackDto> listStudentFeedback() {
        return feedbackStudentRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toFeedbackDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.FEEDBACK_REPLY, resourceType = "FEEDBACK_STUDENT")
    public Map<String, Object> replyStudentFeedback(Long feedbackId, FeedbackReplyRequest request) {
        FeedbackStudent feedback = feedbackStudentRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found."));
        String reply = requireNonBlank(request.reply(), "Reply cannot be empty.");
        feedback.setFeedbackReply(reply);
        FeedbackStudent saved = feedbackStudentRepository.save(feedback);
        return Map.of("id", saved.getId(), "feedback_reply", saved.getFeedbackReply());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackDto> listStaffFeedback() {
        return feedbackStaffRepository.findAllByOrderByIdDesc().stream()
                .map(entityMapper::toFeedbackDto)
                .toList();
    }

    @Override
    @Audited(action = AuditAction.FEEDBACK_REPLY, resourceType = "FEEDBACK_STAFF")
    public Map<String, Object> replyStaffFeedback(Long feedbackId, FeedbackReplyRequest request) {
        FeedbackStaff feedback = feedbackStaffRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found."));
        String reply = requireNonBlank(request.reply(), "Reply cannot be empty.");
        feedback.setFeedbackReply(reply);
        FeedbackStaff saved = feedbackStaffRepository.save(feedback);
        return Map.of("id", saved.getId(), "feedback_reply", saved.getFeedbackReply());
    }

    private Map<String, Object> updateStudentLeaveStatus(Long leaveId, LeaveStatus status) {
        LeaveReportStudent leave = leaveReportStudentRepository.findById(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        leave.setLeaveStatus(status.getCode());
        LeaveReportStudent saved = leaveReportStudentRepository.save(leave);
        return Map.of("id", saved.getId(), "leave_status", saved.getLeaveStatus());
    }

    private Map<String, Object> updateStaffLeaveStatus(Long leaveId, LeaveStatus status) {
        LeaveReportStaff leave = leaveReportStaffRepository.findById(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        leave.setLeaveStatus(status.getCode());
        LeaveReportStaff saved = leaveReportStaffRepository.save(leave);
        return Map.of("id", saved.getId(), "leave_status", saved.getLeaveStatus());
    }

    private void deleteStaffCascade(Staff staff) {
        Long staffId = staff.getId();
        User admin = staff.getAdmin();

        leaveReportStaffRepository.deleteAll(leaveReportStaffRepository.findByStaffIdOrderByIdDesc(staffId));
        feedbackStaffRepository.deleteAll(feedbackStaffRepository.findByStaffIdOrderByIdDesc(staffId));
        notificationStaffRepository.deleteAll(notificationStaffRepository.findByStaffIdOrderByIdDesc(staffId));

        if (admin != null) {
            List<Subject> subjects = subjectRepository.findByStaffId(admin.getId());
            for (Subject subject : subjects) {
                deleteSubjectCascade(subject);
            }
        }

        flushDeletes();
        staffRepository.delete(staff);
        flushDeletes();
        if (admin != null) {
            userRepository.delete(admin);
        }
    }

    private void deleteStudentCascade(Student student) {
        Long studentId = student.getId();
        User admin = student.getAdmin();

        attendanceReportRepository.deleteAll(
                attendanceReportRepository.findByStudentIdOrderByAttendanceAttendanceDateDesc(studentId)
        );
        leaveReportStudentRepository.deleteAll(leaveReportStudentRepository.findByStudentIdOrderByIdDesc(studentId));
        feedbackStudentRepository.deleteAll(feedbackStudentRepository.findByStudentIdOrderByIdDesc(studentId));
        notificationStudentRepository.deleteAll(notificationStudentRepository.findByStudentIdOrderByIdDesc(studentId));
        studentResultRepository.deleteAll(studentResultRepository.findByStudentIdOrderByIdDesc(studentId));

        flushDeletes();
        studentRepository.delete(student);
        flushDeletes();
        if (admin != null) {
            userRepository.delete(admin);
        }
    }

    private void deleteSubjectCascade(Subject subject) {
        Long subjectId = subject.getId();
        List<Attendance> attendances = attendanceRepository.findBySubjectIdOrderByAttendanceDateDesc(subjectId);
        for (Attendance attendance : attendances) {
            deleteAttendanceCascade(attendance);
        }
        studentResultRepository.deleteAll(studentResultRepository.findBySubjectId(subjectId));
        flushDeletes();
        subjectRepository.delete(subject);
    }

    private void deleteAttendanceCascade(Attendance attendance) {
        attendanceReportRepository.deleteAll(attendanceReportRepository.findByAttendanceId(attendance.getId()));
        flushDeletes();
        attendanceRepository.delete(attendance);
    }

    private void flushDeletes() {
        attendanceReportRepository.flush();
        attendanceRepository.flush();
        studentResultRepository.flush();
        subjectRepository.flush();
        studentRepository.flush();
        staffRepository.flush();
        userRepository.flush();
    }

    private User resolveStaffUser(Long staffUserId) {
        if (staffUserId == null) {
            throw new BadRequestException("Invalid staff member.");
        }
        return userRepository.findById(staffUserId)
                .filter(user -> user.getUserType() == UserType.STAFF)
                .orElseThrow(() -> new BadRequestException("Invalid staff member."));
    }

    private Role getRoleOrThrow(RoleName roleName) {
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Required role not initialized: " + roleName));
    }

    private void validateUniqueNewUser(String email, String username) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A user with this email already exists.");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("A user with this username already exists.");
        }
    }

    private void validateUniqueExistingUser(String email, String username, Long existingUserId) {
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, existingUserId)) {
            throw new DuplicateResourceException("Email is already in use.");
        }
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, existingUserId)) {
            throw new DuplicateResourceException("Username is already in use.");
        }
    }

    private static void validateSessionDates(SessionYearRequest request) {
        if (request.sessionStartYear() == null || request.sessionEndYear() == null) {
            throw new BadRequestException("Start date and end date are required.");
        }
        if (request.sessionEndYear().isBefore(request.sessionStartYear())) {
            throw new BadRequestException("Session end date must not be before start date.");
        }
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(message);
        }
        return value.trim();
    }

    private static String requireValidEmail(String email) {
        String trimmed = requireNonBlank(email, "Email is required");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new BadRequestException("Email must be valid");
        }
        return trimmed;
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
