package com.sms.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.domain.entity.AdminHod;
import com.sms.domain.entity.Attendance;
import com.sms.domain.entity.AttendanceReport;
import com.sms.domain.entity.BaseAuditableEntity;
import com.sms.domain.entity.Course;
import com.sms.domain.entity.FeedbackStaff;
import com.sms.domain.entity.FeedbackStudent;
import com.sms.domain.entity.LeaveReportStaff;
import com.sms.domain.entity.LeaveReportStudent;
import com.sms.domain.entity.Permission;
import com.sms.domain.entity.Role;
import com.sms.domain.entity.SessionYear;
import com.sms.domain.entity.Staff;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.StudentResult;
import com.sms.domain.entity.Subject;
import com.sms.domain.entity.User;
import com.sms.domain.enums.PermissionName;
import com.sms.domain.enums.RoleName;
import com.sms.domain.enums.UserType;
import com.sms.repository.AdminHodRepository;
import com.sms.repository.AttendanceReportRepository;
import com.sms.repository.AttendanceRepository;
import com.sms.repository.CourseRepository;
import com.sms.repository.FeedbackStaffRepository;
import com.sms.repository.FeedbackStudentRepository;
import com.sms.repository.LeaveReportStaffRepository;
import com.sms.repository.LeaveReportStudentRepository;
import com.sms.repository.PermissionRepository;
import com.sms.repository.RoleRepository;
import com.sms.repository.SessionYearRepository;
import com.sms.repository.StaffRepository;
import com.sms.repository.StudentRepository;
import com.sms.repository.StudentResultRepository;
import com.sms.repository.SubjectRepository;
import com.sms.repository.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String SEED_DATA_PATH = "seed-data.json";

    private static final Map<RoleName, Set<PermissionName>> ROLE_PERMISSIONS = Map.of(
            RoleName.ROLE_HOD, EnumSet.of(
                    PermissionName.DASHBOARD_HOD,
                    PermissionName.STAFF_READ,
                    PermissionName.STAFF_WRITE,
                    PermissionName.STUDENT_READ,
                    PermissionName.STUDENT_WRITE,
                    PermissionName.COURSE_READ,
                    PermissionName.COURSE_WRITE,
                    PermissionName.SUBJECT_READ,
                    PermissionName.SUBJECT_WRITE,
                    PermissionName.SESSION_READ,
                    PermissionName.SESSION_WRITE,
                    PermissionName.ATTENDANCE_VIEW_ALL,
                    PermissionName.LEAVE_REVIEW,
                    PermissionName.FEEDBACK_REVIEW,
                    PermissionName.AUDIT_READ,
                    PermissionName.PROFILE_SELF
            ),
            RoleName.ROLE_STAFF, EnumSet.of(
                    PermissionName.DASHBOARD_STAFF,
                    PermissionName.ATTENDANCE_TAKE,
                    PermissionName.ATTENDANCE_UPDATE,
                    PermissionName.RESULT_WRITE,
                    PermissionName.RESULT_READ_STAFF,
                    PermissionName.SUBJECT_READ_OWN,
                    PermissionName.LEAVE_APPLY,
                    PermissionName.FEEDBACK_SUBMIT,
                    PermissionName.PROFILE_SELF
            ),
            RoleName.ROLE_STUDENT, EnumSet.of(
                    PermissionName.DASHBOARD_STUDENT,
                    PermissionName.SUBJECT_READ_OWN,
                    PermissionName.ATTENDANCE_VIEW_OWN,
                    PermissionName.RESULT_VIEW_OWN,
                    PermissionName.LEAVE_APPLY,
                    PermissionName.FEEDBACK_SUBMIT,
                    PermissionName.PROFILE_SELF
            )
    );

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AdminHodRepository adminHodRepository;
    private final StaffRepository staffRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final SessionYearRepository sessionYearRepository;
    private final SubjectRepository subjectRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceReportRepository attendanceReportRepository;
    private final LeaveReportStudentRepository leaveReportStudentRepository;
    private final LeaveReportStaffRepository leaveReportStaffRepository;
    private final FeedbackStudentRepository feedbackStudentRepository;
    private final FeedbackStaffRepository feedbackStaffRepository;
    private final StudentResultRepository studentResultRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public DataInitializer(
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            UserRepository userRepository,
            AdminHodRepository adminHodRepository,
            StaffRepository staffRepository,
            StudentRepository studentRepository,
            CourseRepository courseRepository,
            SessionYearRepository sessionYearRepository,
            SubjectRepository subjectRepository,
            AttendanceRepository attendanceRepository,
            AttendanceReportRepository attendanceReportRepository,
            LeaveReportStudentRepository leaveReportStudentRepository,
            LeaveReportStaffRepository leaveReportStaffRepository,
            FeedbackStudentRepository feedbackStudentRepository,
            FeedbackStaffRepository feedbackStaffRepository,
            StudentResultRepository studentResultRepository,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.adminHodRepository = adminHodRepository;
        this.staffRepository = staffRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.sessionYearRepository = sessionYearRepository;
        this.subjectRepository = subjectRepository;
        this.attendanceRepository = attendanceRepository;
        this.attendanceReportRepository = attendanceReportRepository;
        this.leaveReportStudentRepository = leaveReportStudentRepository;
        this.leaveReportStaffRepository = leaveReportStaffRepository;
        this.feedbackStudentRepository = feedbackStudentRepository;
        this.feedbackStaffRepository = feedbackStaffRepository;
        this.studentResultRepository = studentResultRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Map<RoleName, Role> roleMap = ensureRolesAndPermissions();
        if (userRepository.count() > 0) {
            return;
        }

        ClassPathResource seedResource = new ClassPathResource(SEED_DATA_PATH);
        if (seedResource.exists()) {
            try (InputStream inputStream = seedResource.getInputStream()) {
                JsonNode root = objectMapper.readTree(inputStream);
                importSeedData(root, roleMap);
                return;
            } catch (IOException ex) {
                log.warn("Failed to read {}, falling back to default demo users", SEED_DATA_PATH, ex);
            }
        } else {
            log.info("{} not found on classpath, creating default demo users", SEED_DATA_PATH);
        }

        if (userRepository.count() == 0) {
            seedDefaultDemoData(roleMap);
        }
    }

    private Map<RoleName, Role> ensureRolesAndPermissions() {
        Map<PermissionName, Permission> permissionMap = new EnumMap<>(PermissionName.class);
        for (PermissionName permissionName : PermissionName.values()) {
            Permission permission = permissionRepository.findByName(permissionName)
                    .orElseGet(() -> permissionRepository.save(
                            new Permission(permissionName, formatPermissionDescription(permissionName))
                    ));
            permissionMap.put(permissionName, permission);
        }

        Map<RoleName, Role> roleMap = new EnumMap<>(RoleName.class);
        for (RoleName roleName : RoleName.values()) {
            Set<PermissionName> expectedNames = ROLE_PERMISSIONS.getOrDefault(roleName, EnumSet.noneOf(PermissionName.class));
            Set<Permission> expectedPermissions = expectedNames.stream()
                    .map(permissionMap::get)
                    .collect(Collectors.toCollection(HashSet::new));

            Role role = roleRepository.findByName(roleName).orElse(null);
            if (role == null) {
                role = new Role(roleName, formatRoleDescription(roleName));
                role.setPermissions(expectedPermissions);
                role = roleRepository.save(role);
            } else {
                Set<PermissionName> currentNames = role.getPermissions().stream()
                        .map(Permission::getName)
                        .collect(Collectors.toSet());
                if (!currentNames.equals(expectedNames)) {
                    role.setPermissions(expectedPermissions);
                    role = roleRepository.save(role);
                }
            }
            roleMap.put(roleName, role);
        }
        return roleMap;
    }

    private void importSeedData(JsonNode root, Map<RoleName, Role> roleMap) {
        Map<Long, SessionYear> sessionYearMap = importSessionYears(root.path("session_years"));
        Map<Long, Course> courseMap = importCourses(root.path("courses"));

        Set<Long> hodAdminIds = collectAdminIds(root.path("admin_hods"));
        Set<Long> staffAdminIds = collectAdminIds(root.path("staffs"));
        Set<Long> studentAdminIds = collectValidStudentAdminIds(root.path("students"), courseMap, sessionYearMap);

        Map<Long, User> userMap = importUsers(
                root.path("users"),
                roleMap,
                hodAdminIds,
                staffAdminIds,
                studentAdminIds
        );

        importAdminHods(root.path("admin_hods"), userMap);
        Map<Long, Staff> staffMap = importStaffs(root.path("staffs"), userMap);
        Map<Long, Subject> subjectMap = importSubjects(root.path("subjects"), courseMap, userMap);
        Map<Long, Student> studentMap = importStudents(root.path("students"), userMap, courseMap, sessionYearMap);
        Map<Long, Attendance> attendanceMap = importAttendances(root.path("attendances"), subjectMap, sessionYearMap);

        importAttendanceReports(root.path("attendance_reports"), studentMap, attendanceMap);
        importLeaveReportStudents(root.path("leave_report_students"), studentMap);
        importLeaveReportStaffs(root.path("leave_report_staffs"), staffMap);
        importFeedbackStudents(root.path("feedback_students"), studentMap);
        importFeedbackStaffs(root.path("feedback_staffs"), staffMap);
        importStudentResults(root.path("student_results"), studentMap, subjectMap);

        log.info(
                "Seeded database from {}: {} sessionYears, {} courses, {} users, {} staffs, {} students, {} subjects",
                SEED_DATA_PATH,
                sessionYearMap.size(),
                courseMap.size(),
                userMap.size(),
                staffMap.size(),
                studentMap.size(),
                subjectMap.size()
        );
    }

    private Map<Long, SessionYear> importSessionYears(JsonNode arrayNode) {
        Map<Long, SessionYear> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            LocalDate start = dateVal(node, "session_start_year");
            LocalDate end = dateVal(node, "session_end_year");
            if (oldId == null || start == null || end == null) {
                continue;
            }
            SessionYear saved = sessionYearRepository.save(new SessionYear(start, end));
            map.put(oldId, saved);
        }
        return map;
    }

    private Map<Long, Course> importCourses(JsonNode arrayNode) {
        Map<Long, Course> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            String courseName = text(node, "course_name", null);
            if (oldId == null || courseName == null || courseName.isBlank()) {
                continue;
            }
            Course course = new Course(courseName);
            applyAuditTimestamps(course, node);
            Course saved = courseRepository.save(course);
            map.put(oldId, saved);
        }
        return map;
    }

    private Set<Long> collectAdminIds(JsonNode arrayNode) {
        Set<Long> ids = new HashSet<>();
        if (!arrayNode.isArray()) {
            return ids;
        }
        for (JsonNode node : arrayNode) {
            Long adminId = longVal(node, "admin_id");
            if (adminId != null) {
                ids.add(adminId);
            }
        }
        return ids;
    }

    private Set<Long> collectValidStudentAdminIds(
            JsonNode arrayNode,
            Map<Long, Course> courseMap,
            Map<Long, SessionYear> sessionYearMap) {
        Set<Long> ids = new HashSet<>();
        if (!arrayNode.isArray()) {
            return ids;
        }
        for (JsonNode node : arrayNode) {
            Long adminId = longVal(node, "admin_id");
            Long courseId = longVal(node, "course_id");
            Long sessionYearId = longVal(node, "session_year_id");
            if (adminId != null
                    && courseId != null && courseMap.containsKey(courseId)
                    && sessionYearId != null && sessionYearMap.containsKey(sessionYearId)) {
                ids.add(adminId);
            }
        }
        return ids;
    }

    private Map<Long, User> importUsers(
            JsonNode arrayNode,
            Map<RoleName, Role> roleMap,
            Set<Long> hodAdminIds,
            Set<Long> staffAdminIds,
            Set<Long> studentAdminIds) {
        Map<Long, User> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }

        Set<String> seenEmails = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();

        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            String username = text(node, "username", null);
            String email = text(node, "email", null);
            String userTypeCode = text(node, "user_type", null);
            if (oldId == null || isBlank(username) || isBlank(email) || isBlank(userTypeCode)) {
                continue;
            }

            UserType userType;
            try {
                userType = UserType.fromCode(userTypeCode);
            } catch (IllegalArgumentException ex) {
                log.warn("Skipping user {} with unknown user_type '{}'", oldId, userTypeCode);
                continue;
            }

            boolean hasProfile = switch (userType) {
                case HOD -> hodAdminIds.contains(oldId);
                case STAFF -> staffAdminIds.contains(oldId);
                case STUDENT -> studentAdminIds.contains(oldId);
            };
            if (!hasProfile) {
                log.debug("Skipping user {} ({}) with no matching {} profile", oldId, email, userType);
                continue;
            }

            String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
            String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
            if (!seenEmails.add(normalizedEmail) || !seenUsernames.add(normalizedUsername)) {
                continue;
            }

            User user = new User();
            user.setUsername(username.trim());
            user.setEmail(email.trim());
            user.setPassword(passwordEncoder.encode(resolveSeedPassword(email.trim())));
            user.setFirstName(text(node, "first_name", ""));
            user.setLastName(text(node, "last_name", ""));
            user.setUserType(userType);
            user.setRole(roleMap.get(userType.toRoleName()));
            user.setActive(boolVal(node, "is_active", true));
            user.setStaffFlag(boolVal(node, "is_staff", false));
            user.setSuperuserFlag(boolVal(node, "is_superuser", false));
            user.setLastLogin(dateTimeVal(node, "last_login"));

            LocalDateTime dateJoined = dateTimeVal(node, "date_joined");
            user.setDateJoined(dateJoined != null ? dateJoined : LocalDateTime.now());

            User saved = userRepository.save(user);
            map.put(oldId, saved);
        }
        return map;
    }

    private void importAdminHods(JsonNode arrayNode, Map<Long, User> userMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long adminId = longVal(node, "admin_id");
            User admin = adminId != null ? userMap.get(adminId) : null;
            if (admin == null) {
                continue;
            }
            AdminHod hod = new AdminHod(admin);
            applyAuditTimestamps(hod, node);
            adminHodRepository.save(hod);
        }
    }

    private Map<Long, Staff> importStaffs(JsonNode arrayNode, Map<Long, User> userMap) {
        Map<Long, Staff> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            Long adminId = longVal(node, "admin_id");
            User admin = adminId != null ? userMap.get(adminId) : null;
            if (oldId == null || admin == null) {
                continue;
            }
            Staff staff = new Staff(admin, text(node, "address", ""));
            applyAuditTimestamps(staff, node);
            Staff saved = staffRepository.save(staff);
            map.put(oldId, saved);
        }
        return map;
    }

    private Map<Long, Subject> importSubjects(
            JsonNode arrayNode,
            Map<Long, Course> courseMap,
            Map<Long, User> userMap) {
        Map<Long, Subject> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            String subjectName = text(node, "subject_name", null);
            Long courseId = longVal(node, "course_id");
            Long staffUserId = longVal(node, "staff_id");

            Course course = courseId != null ? courseMap.get(courseId) : null;
            User staffUser = staffUserId != null ? userMap.get(staffUserId) : null;
            if (oldId == null || isBlank(subjectName) || course == null || staffUser == null) {
                continue;
            }

            Subject subject = new Subject(subjectName, course, staffUser);
            applyAuditTimestamps(subject, node);
            Subject saved = subjectRepository.save(subject);
            map.put(oldId, saved);
        }
        return map;
    }

    private Map<Long, Student> importStudents(
            JsonNode arrayNode,
            Map<Long, User> userMap,
            Map<Long, Course> courseMap,
            Map<Long, SessionYear> sessionYearMap) {
        Map<Long, Student> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            Long adminId = longVal(node, "admin_id");
            Long courseId = longVal(node, "course_id");
            Long sessionYearId = longVal(node, "session_year_id");

            User admin = adminId != null ? userMap.get(adminId) : null;
            Course course = courseId != null ? courseMap.get(courseId) : null;
            SessionYear sessionYear = sessionYearId != null ? sessionYearMap.get(sessionYearId) : null;
            if (oldId == null || admin == null || course == null || sessionYear == null) {
                continue;
            }

            Student student = new Student();
            student.setAdmin(admin);
            student.setGender(text(node, "gender", ""));
            student.setProfilePic(text(node, "profile_pic", ""));
            student.setAddress(text(node, "address", ""));
            student.setCourse(course);
            student.setSessionYear(sessionYear);
            applyAuditTimestamps(student, node);

            Student saved = studentRepository.save(student);
            map.put(oldId, saved);
        }
        return map;
    }

    private Map<Long, Attendance> importAttendances(
            JsonNode arrayNode,
            Map<Long, Subject> subjectMap,
            Map<Long, SessionYear> sessionYearMap) {
        Map<Long, Attendance> map = new HashMap<>();
        if (!arrayNode.isArray()) {
            return map;
        }
        for (JsonNode node : arrayNode) {
            Long oldId = longVal(node, "id");
            Long subjectId = longVal(node, "subject_id");
            Long sessionYearId = longVal(node, "session_year_id");
            LocalDate attendanceDate = dateVal(node, "attendance_date");

            Subject subject = subjectId != null ? subjectMap.get(subjectId) : null;
            SessionYear sessionYear = sessionYearId != null ? sessionYearMap.get(sessionYearId) : null;
            if (oldId == null || subject == null || sessionYear == null || attendanceDate == null) {
                continue;
            }

            Attendance attendance = new Attendance();
            attendance.setSubject(subject);
            attendance.setAttendanceDate(attendanceDate);
            attendance.setSessionYear(sessionYear);
            applyAuditTimestamps(attendance, node);

            Attendance saved = attendanceRepository.save(attendance);
            map.put(oldId, saved);
        }
        return map;
    }

    private void importAttendanceReports(
            JsonNode arrayNode,
            Map<Long, Student> studentMap,
            Map<Long, Attendance> attendanceMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long studentId = longVal(node, "student_id");
            Long attendanceId = longVal(node, "attendance_id");
            Student student = studentId != null ? studentMap.get(studentId) : null;
            Attendance attendance = attendanceId != null ? attendanceMap.get(attendanceId) : null;
            if (student == null || attendance == null) {
                continue;
            }

            AttendanceReport report = new AttendanceReport();
            report.setStudent(student);
            report.setAttendance(attendance);
            report.setStatus(boolVal(node, "status", false));
            applyAuditTimestamps(report, node);
            attendanceReportRepository.save(report);
        }
    }

    private void importLeaveReportStudents(JsonNode arrayNode, Map<Long, Student> studentMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long studentId = longVal(node, "student_id");
            Student student = studentId != null ? studentMap.get(studentId) : null;
            if (student == null) {
                continue;
            }

            LeaveReportStudent leave = new LeaveReportStudent();
            leave.setStudent(student);
            leave.setLeaveDate(text(node, "leave_date", ""));
            leave.setLeaveMessage(text(node, "leave_message", ""));
            leave.setLeaveStatus(intVal(node, "leave_status", 0));
            applyAuditTimestamps(leave, node);
            leaveReportStudentRepository.save(leave);
        }
    }

    private void importLeaveReportStaffs(JsonNode arrayNode, Map<Long, Staff> staffMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long staffId = longVal(node, "staff_id");
            Staff staff = staffId != null ? staffMap.get(staffId) : null;
            if (staff == null) {
                continue;
            }

            LeaveReportStaff leave = new LeaveReportStaff();
            leave.setStaff(staff);
            leave.setLeaveDate(text(node, "leave_date", ""));
            leave.setLeaveMessage(text(node, "leave_message", ""));
            leave.setLeaveStatus(intVal(node, "leave_status", 0));
            applyAuditTimestamps(leave, node);
            leaveReportStaffRepository.save(leave);
        }
    }

    private void importFeedbackStudents(JsonNode arrayNode, Map<Long, Student> studentMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long studentId = longVal(node, "student_id");
            Student student = studentId != null ? studentMap.get(studentId) : null;
            if (student == null) {
                continue;
            }

            FeedbackStudent feedback = new FeedbackStudent();
            feedback.setStudent(student);
            feedback.setFeedback(text(node, "feedback", ""));
            feedback.setFeedbackReply(text(node, "feedback_reply", ""));
            applyAuditTimestamps(feedback, node);
            feedbackStudentRepository.save(feedback);
        }
    }

    private void importFeedbackStaffs(JsonNode arrayNode, Map<Long, Staff> staffMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long staffId = longVal(node, "staff_id");
            Staff staff = staffId != null ? staffMap.get(staffId) : null;
            if (staff == null) {
                continue;
            }

            FeedbackStaff feedback = new FeedbackStaff();
            feedback.setStaff(staff);
            feedback.setFeedback(text(node, "feedback", ""));
            feedback.setFeedbackReply(text(node, "feedback_reply", ""));
            applyAuditTimestamps(feedback, node);
            feedbackStaffRepository.save(feedback);
        }
    }

    private void importStudentResults(
            JsonNode arrayNode,
            Map<Long, Student> studentMap,
            Map<Long, Subject> subjectMap) {
        if (!arrayNode.isArray()) {
            return;
        }
        for (JsonNode node : arrayNode) {
            Long studentId = longVal(node, "student_id");
            Long subjectId = longVal(node, "subject_id");
            Student student = studentId != null ? studentMap.get(studentId) : null;
            Subject subject = subjectId != null ? subjectMap.get(subjectId) : null;
            if (student == null || subject == null) {
                continue;
            }

            StudentResult result = new StudentResult();
            result.setStudent(student);
            result.setSubject(subject);
            result.setSubjectExamMarks(doubleVal(node, "subject_exam_marks", 0.0));
            result.setSubjectAssignmentMarks(doubleVal(node, "subject_assignment_marks", 0.0));
            applyAuditTimestamps(result, node);
            studentResultRepository.save(result);
        }
    }

    private void seedDefaultDemoData(Map<RoleName, Role> roleMap) {
        SessionYear sessionYear = sessionYearRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> sessionYearRepository.save(
                        new SessionYear(LocalDate.of(2020, 6, 1), LocalDate.of(2022, 6, 30))
                ));

        Course course = courseRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> courseRepository.save(new Course("Bsc. IT")));

        User adminUser = createDemoUser(
                "admin",
                "admin@gmail.com",
                "admin",
                "Admin",
                "HOD",
                UserType.HOD,
                roleMap.get(RoleName.ROLE_HOD),
                true,
                true
        );
        adminHodRepository.save(new AdminHod(adminUser));

        User staffUser = createDemoUser(
                "staff",
                "staff@gmail.com",
                "staff",
                "Staff",
                "User",
                UserType.STAFF,
                roleMap.get(RoleName.ROLE_STAFF),
                false,
                false
        );
        staffRepository.save(new Staff(staffUser, ""));

        User studentUser = createDemoUser(
                "student",
                "student@gmail.com",
                "student",
                "Student",
                "User",
                UserType.STUDENT,
                roleMap.get(RoleName.ROLE_STUDENT),
                false,
                false
        );
        Student student = new Student();
        student.setAdmin(studentUser);
        student.setCourse(course);
        student.setSessionYear(sessionYear);
        student.setGender("");
        student.setProfilePic("");
        student.setAddress("");
        studentRepository.save(student);
    }

    private User createDemoUser(
            String username,
            String email,
            String rawPassword,
            String firstName,
            String lastName,
            UserType userType,
            Role role,
            boolean staffFlag,
            boolean superuserFlag) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setUserType(userType);
        user.setRole(role);
        user.setActive(true);
        user.setStaffFlag(staffFlag);
        user.setSuperuserFlag(superuserFlag);
        user.setDateJoined(LocalDateTime.now());
        return userRepository.save(user);
    }

    private String resolveSeedPassword(String email) {
        if ("admin@gmail.com".equalsIgnoreCase(email)) {
            return "admin";
        }
        if ("staff@gmail.com".equalsIgnoreCase(email)) {
            return "staff";
        }
        if ("student@gmail.com".equalsIgnoreCase(email) || "student2@gmail.com".equalsIgnoreCase(email)) {
            return "student";
        }
        return "DemoPass@123";
    }

    private void applyAuditTimestamps(BaseAuditableEntity entity, JsonNode node) {
        LocalDateTime createdAt = dateTimeVal(node, "created_at");
        LocalDateTime updatedAt = dateTimeVal(node, "updated_at");
        if (createdAt != null) {
            entity.setCreatedAt(createdAt);
        }
        if (updatedAt != null) {
            entity.setUpdatedAt(updatedAt);
        }
    }

    private String text(JsonNode node, String field, String defaultValue) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return defaultValue;
        }
        return child.asText(defaultValue);
    }

    private Long longVal(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull() || !child.isNumber()) {
            return null;
        }
        return child.asLong();
    }

    private int intVal(JsonNode node, String field, int defaultValue) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return defaultValue;
        }
        return child.asInt(defaultValue);
    }

    private double doubleVal(JsonNode node, String field, double defaultValue) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return defaultValue;
        }
        return child.asDouble(defaultValue);
    }

    private boolean boolVal(JsonNode node, String field, boolean defaultValue) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return defaultValue;
        }
        if (child.isBoolean()) {
            return child.asBoolean();
        }
        if (child.isNumber()) {
            return child.asInt() != 0;
        }
        String text = child.asText("").trim();
        if ("1".equals(text) || "true".equalsIgnoreCase(text)) {
            return true;
        }
        if ("0".equals(text) || "false".equalsIgnoreCase(text)) {
            return false;
        }
        return defaultValue;
    }

    private LocalDate dateVal(JsonNode node, String field) {
        String raw = text(node, field, null);
        if (isBlank(raw)) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            log.warn("Invalid date '{}' for field '{}'", raw, field);
            return null;
        }
    }

    private LocalDateTime dateTimeVal(JsonNode node, String field) {
        String raw = text(node, field, null);
        if (isBlank(raw)) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.trim().replace(' ', 'T'));
        } catch (DateTimeParseException ex) {
            log.warn("Invalid datetime '{}' for field '{}'", raw, field);
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String formatPermissionDescription(PermissionName permissionName) {
        return permissionName.name().replace('_', ' ').toLowerCase(Locale.ROOT);
    }

    private String formatRoleDescription(RoleName roleName) {
        return switch (roleName) {
            case ROLE_HOD -> "Head of Department administrator role";
            case ROLE_STAFF -> "Teaching staff role";
            case ROLE_STUDENT -> "Student role";
        };
    }
}
