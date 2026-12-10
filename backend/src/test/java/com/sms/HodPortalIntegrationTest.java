package com.sms;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class HodPortalIntegrationTest extends BaseIntegrationTest {

    @Value("${app.media.dir}")
    private String mediaDir;

    private String hodToken;

    @BeforeEach
    void setUpHodToken() throws Exception {
        hodToken = loginAndGetToken("admin@gmail.com", "admin");
    }

    @Test
    void dashboard_returnsCountsAndBreakdowns() throws Exception {
        mockMvc.perform(get("/api/hod/dashboard/")
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.counts", hasKey("students")))
                .andExpect(jsonPath("$.counts", hasKey("staff")))
                .andExpect(jsonPath("$.counts", hasKey("courses")))
                .andExpect(jsonPath("$.counts", hasKey("subjects")))
                .andExpect(jsonPath("$.counts", hasKey("pending_student_leaves")))
                .andExpect(jsonPath("$.counts", hasKey("pending_staff_leaves")))
                .andExpect(jsonPath("$.counts", hasKey("unreplied_student_feedback")))
                .andExpect(jsonPath("$.counts", hasKey("unreplied_staff_feedback")))
                .andExpect(jsonPath("$.counts.students", greaterThan(0)))
                .andExpect(jsonPath("$.counts.staff", greaterThan(0)))
                .andExpect(jsonPath("$.counts.courses", greaterThan(0)))
                .andExpect(jsonPath("$.counts.subjects", greaterThan(0)))
                .andExpect(jsonPath("$.counts.pending_student_leaves", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.counts.pending_staff_leaves", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.counts.unreplied_student_feedback", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.counts.unreplied_staff_feedback", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.course_breakdown").isArray())
                .andExpect(jsonPath("$.course_breakdown.length()", greaterThan(0)))
                .andExpect(jsonPath("$.course_breakdown[0]", hasKey("name")))
                .andExpect(jsonPath("$.course_breakdown[0]", hasKey("students")))
                .andExpect(jsonPath("$.course_breakdown[0]", hasKey("subjects")))
                .andExpect(jsonPath("$.subject_breakdown").isArray())
                .andExpect(jsonPath("$.subject_breakdown.length()", greaterThan(0)))
                .andExpect(jsonPath("$.subject_breakdown[0]", hasKey("name")))
                .andExpect(jsonPath("$.subject_breakdown[0]", hasKey("course_name")))
                .andExpect(jsonPath("$.subject_breakdown[0]", hasKey("attendance_sessions")))
                .andExpect(jsonPath("$.staff_activity").isArray())
                .andExpect(jsonPath("$.staff_activity.length()", greaterThan(0)))
                .andExpect(jsonPath("$.staff_activity[0]", hasKey("name")))
                .andExpect(jsonPath("$.staff_activity[0]", hasKey("attendance_sessions")))
                .andExpect(jsonPath("$.staff_activity[0]", hasKey("approved_leaves")))
                .andExpect(jsonPath("$.student_activity").isArray())
                .andExpect(jsonPath("$.student_activity.length()", greaterThan(0)))
                .andExpect(jsonPath("$.student_activity[0]", hasKey("name")))
                .andExpect(jsonPath("$.student_activity[0]", hasKey("present")))
                .andExpect(jsonPath("$.student_activity[0]", hasKey("absent_or_leave")));
    }

    @Test
    void staffCrud_createDuplicateChecksUpdateAndDelete() throws Exception {
        mockMvc.perform(get("/api/hod/staff/")
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()", greaterThan(0)));

        String suffix = uniqueSuffix();
        String username = "staff_" + suffix;
        String email = "staff-" + suffix + "@sms.local";
        Long staffAdminId = null;

        try {
            MvcResult createResult = mockMvc.perform(post("/api/hod/staff/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Alice",
                                    "last_name", "Mentor",
                                    "username", username,
                                    "email", email,
                                    "password", "StaffPass@123",
                                    "address", "10 Faculty Row"
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.item.admin_id", greaterThan(0)))
                    .andExpect(jsonPath("$.item.first_name").value("Alice"))
                    .andExpect(jsonPath("$.item.last_name").value("Mentor"))
                    .andExpect(jsonPath("$.item.full_name").value("Alice Mentor"))
                    .andExpect(jsonPath("$.item.username").value(username))
                    .andExpect(jsonPath("$.item.email").value(email))
                    .andExpect(jsonPath("$.item.address").value("10 Faculty Row"))
                    .andReturn();

            staffAdminId = readJson(createResult).path("item").path("admin_id").asLong();

            mockMvc.perform(get("/api/hod/staff/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].admin_id", hasItem(staffAdminId.intValue())));

            // Duplicate email -> 400
            mockMvc.perform(post("/api/hod/staff/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Dup",
                                    "last_name", "Email",
                                    "username", "other_" + suffix,
                                    "email", email,
                                    "password", "StaffPass@123",
                                    "address", "Elsewhere"
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            // Duplicate username -> 400
            mockMvc.perform(post("/api/hod/staff/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Dup",
                                    "last_name", "Username",
                                    "username", username,
                                    "email", "other-" + suffix + "@sms.local",
                                    "password", "StaffPass@123",
                                    "address", "Elsewhere"
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            // Update staff
            String updatedUsername = "staff_upd_" + suffix;
            String updatedEmail = "staff-upd-" + suffix + "@sms.local";
            mockMvc.perform(put("/api/hod/staff/" + staffAdminId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Alicia",
                                    "last_name", "Professor",
                                    "username", updatedUsername,
                                    "email", updatedEmail,
                                    "address", "20 Deans Ave"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.admin_id").value(staffAdminId))
                    .andExpect(jsonPath("$.item.first_name").value("Alicia"))
                    .andExpect(jsonPath("$.item.last_name").value("Professor"))
                    .andExpect(jsonPath("$.item.username").value(updatedUsername))
                    .andExpect(jsonPath("$.item.email").value(updatedEmail))
                    .andExpect(jsonPath("$.item.address").value("20 Deans Ave"));

            // Delete staff
            mockMvc.perform(delete("/api/hod/staff/" + staffAdminId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));

            Long deletedId = staffAdminId;
            staffAdminId = null;

            mockMvc.perform(get("/api/hod/staff/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].admin_id", not(hasItem(deletedId.intValue()))));
        } finally {
            deleteStaffQuietly(staffAdminId);
        }
    }

    @Test
    void studentCrud_multipartCreateAndUpdateJsonUpdateAndDelete() throws Exception {
        String suffix = uniqueSuffix();
        Long courseId = null;
        Long sessionYearId = null;
        Long studentAdminId = null;
        List<String> uploadedMediaPaths = new ArrayList<>();

        try {
            courseId = createCourse("Course-" + suffix);
            sessionYearId = createSession("2025-08-01", "2026-05-31");

            String username = "stu_" + suffix;
            String email = "stu-" + suffix + "@sms.local";
            MockMultipartFile initialPic = new MockMultipartFile(
                    "profile_pic",
                    "avatar.png",
                    MediaType.IMAGE_PNG_VALUE,
                    "png-bytes".getBytes(StandardCharsets.UTF_8)
            );

            MvcResult createResult = mockMvc.perform(multipart("/api/hod/students/")
                            .file(initialPic)
                            .param("first_name", "Bob")
                            .param("last_name", "Learner")
                            .param("username", username)
                            .param("email", email)
                            .param("password", "StudentPass@123")
                            .param("course_id", String.valueOf(courseId))
                            .param("session_year_id", String.valueOf(sessionYearId))
                            .param("gender", "Male")
                            .param("address", "100 Dorm Lane")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.item.admin_id", greaterThan(0)))
                    .andExpect(jsonPath("$.item.first_name").value("Bob"))
                    .andExpect(jsonPath("$.item.last_name").value("Learner"))
                    .andExpect(jsonPath("$.item.username").value(username))
                    .andExpect(jsonPath("$.item.email").value(email))
                    .andExpect(jsonPath("$.item.course_id").value(courseId))
                    .andExpect(jsonPath("$.item.session_year_id").value(sessionYearId))
                    .andExpect(jsonPath("$.item.gender").value("Male"))
                    .andExpect(jsonPath("$.item.address").value("100 Dorm Lane"))
                    .andExpect(jsonPath("$.item.profile_pic", startsWith("/media/")))
                    .andReturn();

            JsonNode createdItem = readJson(createResult).path("item");
            studentAdminId = createdItem.path("admin_id").asLong();
            String firstPicPath = createdItem.path("profile_pic").asText();
            uploadedMediaPaths.add(firstPicPath);

            mockMvc.perform(get("/api/hod/students/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].admin_id", hasItem(studentAdminId.intValue())));

            // Multipart POST update
            MockMultipartFile updatedPic = new MockMultipartFile(
                    "profile_pic",
                    "new_avatar.jpg",
                    MediaType.IMAGE_JPEG_VALUE,
                    "jpg-bytes".getBytes(StandardCharsets.UTF_8)
            );
            String midUsername = "stu_mp_" + suffix;
            String midEmail = "stu-mp-" + suffix + "@sms.local";

            MvcResult multipartUpdateResult = mockMvc.perform(multipart("/api/hod/students/" + studentAdminId + "/")
                            .file(updatedPic)
                            .param("first_name", "Bobby")
                            .param("last_name", "Scholar")
                            .param("username", midUsername)
                            .param("email", midEmail)
                            .param("course_id", String.valueOf(courseId))
                            .param("session_year_id", String.valueOf(sessionYearId))
                            .param("gender", "Male")
                            .param("address", "200 Library Rd")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.admin_id").value(studentAdminId))
                    .andExpect(jsonPath("$.item.first_name").value("Bobby"))
                    .andExpect(jsonPath("$.item.last_name").value("Scholar"))
                    .andExpect(jsonPath("$.item.username").value(midUsername))
                    .andExpect(jsonPath("$.item.email").value(midEmail))
                    .andExpect(jsonPath("$.item.address").value("200 Library Rd"))
                    .andExpect(jsonPath("$.item.profile_pic", startsWith("/media/")))
                    .andReturn();

            String secondPicPath = readJson(multipartUpdateResult).path("item").path("profile_pic").asText();
            uploadedMediaPaths.add(secondPicPath);
            assertNotEquals(firstPicPath, secondPicPath);

            // JSON PUT update
            String jsonUsername = "stu_json_" + suffix;
            String jsonEmail = "stu-json-" + suffix + "@sms.local";
            mockMvc.perform(put("/api/hod/students/" + studentAdminId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Robert",
                                    "last_name", "Graduate",
                                    "username", jsonUsername,
                                    "email", jsonEmail,
                                    "course_id", courseId,
                                    "session_year_id", sessionYearId,
                                    "gender", "Other",
                                    "address", "300 Quad Blvd"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.admin_id").value(studentAdminId))
                    .andExpect(jsonPath("$.item.first_name").value("Robert"))
                    .andExpect(jsonPath("$.item.last_name").value("Graduate"))
                    .andExpect(jsonPath("$.item.username").value(jsonUsername))
                    .andExpect(jsonPath("$.item.email").value(jsonEmail))
                    .andExpect(jsonPath("$.item.gender").value("Other"))
                    .andExpect(jsonPath("$.item.address").value("300 Quad Blvd"))
                    .andExpect(jsonPath("$.item.profile_pic").value(secondPicPath));

            // Delete student
            mockMvc.perform(delete("/api/hod/students/" + studentAdminId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));

            Long deletedStudentId = studentAdminId;
            studentAdminId = null;

            mockMvc.perform(get("/api/hod/students/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].admin_id", not(hasItem(deletedStudentId.intValue()))));
        } finally {
            deleteStudentQuietly(studentAdminId);
            deleteCourseQuietly(courseId);
            deleteSessionQuietly(sessionYearId);
            deleteMediaFilesQuietly(uploadedMediaPaths);
        }
    }

    @Test
    void coursesSubjectsAndSessionsCrud_includingValidationErrors() throws Exception {
        String suffix = uniqueSuffix();
        Long courseId = null;
        Long sessionId = null;
        Long staffAdminId = null;
        Long subjectId = null;

        try {
            // Courses CRUD
            mockMvc.perform(get("/api/hod/courses/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());

            String courseName = "Data Engineering " + suffix;
            MvcResult courseResult = mockMvc.perform(post("/api/hod/courses/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("course_name", courseName))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.item.id", greaterThan(0)))
                    .andExpect(jsonPath("$.item.course_name").value(courseName))
                    .andReturn();
            courseId = readJson(courseResult).path("item").path("id").asLong();

            // Duplicate course name -> 400
            mockMvc.perform(post("/api/hod/courses/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("course_name", courseName))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            String updatedCourseName = "AI Systems " + suffix;
            mockMvc.perform(put("/api/hod/courses/" + courseId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("course_name", updatedCourseName))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.id").value(courseId))
                    .andExpect(jsonPath("$.item.course_name").value(updatedCourseName));

            // Sessions CRUD
            mockMvc.perform(get("/api/hod/sessions/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());

            // Invalid date format -> 400
            mockMvc.perform(post("/api/hod/sessions/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"session_start_year\":\"not-a-date\",\"session_end_year\":\"2027-06-30\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            // End date before start date -> 400
            mockMvc.perform(post("/api/hod/sessions/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "session_start_year", "2027-06-30",
                                    "session_end_year", "2026-06-30"
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            MvcResult sessionResult = mockMvc.perform(post("/api/hod/sessions/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "session_start_year", "2026-09-01",
                                    "session_end_year", "2027-06-30"
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.item.id", greaterThan(0)))
                    .andExpect(jsonPath("$.item.session_start_year").value("2026-09-01"))
                    .andExpect(jsonPath("$.item.session_end_year").value("2027-06-30"))
                    .andExpect(jsonPath("$.item.label").value("2026-09-01 to 2027-06-30"))
                    .andReturn();
            sessionId = readJson(sessionResult).path("item").path("id").asLong();

            mockMvc.perform(put("/api/hod/sessions/" + sessionId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "session_start_year", "2026-10-01",
                                    "session_end_year", "2027-07-31"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.id").value(sessionId))
                    .andExpect(jsonPath("$.item.session_start_year").value("2026-10-01"))
                    .andExpect(jsonPath("$.item.session_end_year").value("2027-07-31"))
                    .andExpect(jsonPath("$.item.label").value("2026-10-01 to 2027-07-31"));

            // Subjects CRUD
            staffAdminId = createStaff("subj_staff_" + suffix, "subj-staff-" + suffix + "@sms.local", "StaffPass@123");

            mockMvc.perform(get("/api/hod/subjects/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());

            // Invalid staff_id -> 400
            mockMvc.perform(post("/api/hod/subjects/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "subject_name", "Invalid Staff Subject",
                                    "course_id", courseId,
                                    "staff_id", 999999999L
                            ))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            String subjectName = "Distributed Systems " + suffix;
            MvcResult subjectResult = mockMvc.perform(post("/api/hod/subjects/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "subject_name", subjectName,
                                    "course_id", courseId,
                                    "staff_id", staffAdminId
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.item.id", greaterThan(0)))
                    .andExpect(jsonPath("$.item.subject_name").value(subjectName))
                    .andExpect(jsonPath("$.item.course_id").value(courseId))
                    .andExpect(jsonPath("$.item.staff_id").value(staffAdminId))
                    .andReturn();
            subjectId = readJson(subjectResult).path("item").path("id").asLong();

            String updatedSubjectName = "Cloud Computing " + suffix;
            mockMvc.perform(put("/api/hod/subjects/" + subjectId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "subject_name", updatedSubjectName,
                                    "course_id", courseId,
                                    "staff_id", staffAdminId
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.item.id").value(subjectId))
                    .andExpect(jsonPath("$.item.subject_name").value(updatedSubjectName));

            // Delete Subject, Session, Course
            mockMvc.perform(delete("/api/hod/subjects/" + subjectId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));
            subjectId = null;

            mockMvc.perform(delete("/api/hod/sessions/" + sessionId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));
            sessionId = null;

            mockMvc.perform(delete("/api/hod/courses/" + courseId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.deleted").value(true));
            courseId = null;
        } finally {
            deleteSubjectQuietly(subjectId);
            deleteStaffQuietly(staffAdminId);
            deleteCourseQuietly(courseId);
            deleteSessionQuietly(sessionId);
        }
    }

    @Test
    void attendanceInspection_listBySubjectAndSessionAndGetDetail() throws Exception {
        String suffix = uniqueSuffix();
        Long courseId = null;
        Long sessionYearId = null;
        Long staffAdminId = null;
        Long subjectId = null;
        Long studentAdminId = null;

        try {
            courseId = createCourse("AttCourse-" + suffix);
            sessionYearId = createSession("2025-01-01", "2025-12-31");

            String staffEmail = "att-staff-" + suffix + "@sms.local";
            String staffPassword = "StaffPass@123";
            staffAdminId = createStaff("att_staff_" + suffix, staffEmail, staffPassword);
            subjectId = createSubject("AttSubject-" + suffix, courseId, staffAdminId);

            String studentEmail = "att-stu-" + suffix + "@sms.local";
            studentAdminId = createStudent("att_stu_" + suffix, studentEmail, "StudentPass@123", courseId, sessionYearId);

            // Staff takes attendance for the created subject, session, and student
            String staffToken = loginAndGetToken(staffEmail, staffPassword);
            MvcResult takeAttendanceResult = mockMvc.perform(post("/api/staff/attendance/")
                            .header("Authorization", authHeader(staffToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "subject_id", subjectId,
                                    "session_year_id", sessionYearId,
                                    "attendance_date", "2025-05-15",
                                    "records", List.of(Map.of(
                                            "admin_id", studentAdminId,
                                            "status", true
                                    ))
                            ))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.saved").value(true))
                    .andReturn();

            Long attendanceId = readJson(takeAttendanceResult).path("id").asLong();

            // Missing required query params -> 400
            mockMvc.perform(get("/api/hod/attendance/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isBadRequest());

            // HOD lists attendance summaries
            mockMvc.perform(get("/api/hod/attendance/")
                            .param("subject_id", String.valueOf(subjectId))
                            .param("session_year_id", String.valueOf(sessionYearId))
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].id").value(attendanceId))
                    .andExpect(jsonPath("$.items[0].attendance_date").value("2025-05-15"))
                    .andExpect(jsonPath("$.items[0].session_year_id").value(sessionYearId));

            // HOD inspects attendance detail
            mockMvc.perform(get("/api/hod/attendance/" + attendanceId + "/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(attendanceId))
                    .andExpect(jsonPath("$.attendance_date").value("2025-05-15"))
                    .andExpect(jsonPath("$.items.length()").value(1))
                    .andExpect(jsonPath("$.items[0].student_admin_id").value(studentAdminId))
                    .andExpect(jsonPath("$.items[0].admin_id").value(studentAdminId))
                    .andExpect(jsonPath("$.items[0].name").value("Test Student"))
                    .andExpect(jsonPath("$.items[0].status").value(true));

            // Non-existent attendance ID -> 404
            mockMvc.perform(get("/api/hod/attendance/999999999/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isNotFound());
        } finally {
            deleteStudentQuietly(studentAdminId);
            deleteSubjectQuietly(subjectId);
            deleteStaffQuietly(staffAdminId);
            deleteCourseQuietly(courseId);
            deleteSessionQuietly(sessionYearId);
        }
    }

    @Test
    void leaves_studentAndStaffApproveRejectAndInvalidAction() throws Exception {
        String suffix = uniqueSuffix();
        Long courseId = null;
        Long sessionYearId = null;
        Long staffAdminId = null;
        Long studentAdminId = null;

        try {
            courseId = createCourse("LeaveCourse-" + suffix);
            sessionYearId = createSession("2025-02-01", "2025-11-30");

            String staffEmail = "leave-staff-" + suffix + "@sms.local";
            String staffPassword = "StaffPass@123";
            staffAdminId = createStaff("leave_staff_" + suffix, staffEmail, staffPassword);

            String studentEmail = "leave-stu-" + suffix + "@sms.local";
            String studentPassword = "StudentPass@123";
            studentAdminId = createStudent("leave_stu_" + suffix, studentEmail, studentPassword, courseId, sessionYearId);

            String studentToken = loginAndGetToken(studentEmail, studentPassword);
            Long studentLeaveApproveId = applyStudentLeave(studentToken, "2025-06-10", "Medical appointment");
            Long studentLeaveRejectId = applyStudentLeave(studentToken, "2025-06-12", "Personal travel");

            String staffToken = loginAndGetToken(staffEmail, staffPassword);
            Long staffLeaveApproveId = applyStaffLeave(staffToken, "2025-06-15", "Conference attendance");
            Long staffLeaveRejectId = applyStaffLeave(staffToken, "2025-06-20", "Extended vacation");

            // Student leaves: list, approve, reject, invalid action
            mockMvc.perform(get("/api/hod/leaves/students/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", hasItem(studentLeaveApproveId.intValue())))
                    .andExpect(jsonPath("$.items[*].id", hasItem(studentLeaveRejectId.intValue())));

            mockMvc.perform(post("/api/hod/leaves/students/" + studentLeaveApproveId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "approve"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(studentLeaveApproveId))
                    .andExpect(jsonPath("$.leave_status").value(1));

            mockMvc.perform(post("/api/hod/leaves/students/" + studentLeaveRejectId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "reject"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(studentLeaveRejectId))
                    .andExpect(jsonPath("$.leave_status").value(2));

            mockMvc.perform(post("/api/hod/leaves/students/" + studentLeaveApproveId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "invalid_action"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            // Staff leaves: list, approve, reject, invalid action
            mockMvc.perform(get("/api/hod/leaves/staff/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", hasItem(staffLeaveApproveId.intValue())))
                    .andExpect(jsonPath("$.items[*].id", hasItem(staffLeaveRejectId.intValue())));

            mockMvc.perform(post("/api/hod/leaves/staff/" + staffLeaveApproveId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "approve"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(staffLeaveApproveId))
                    .andExpect(jsonPath("$.leave_status").value(1));

            mockMvc.perform(post("/api/hod/leaves/staff/" + staffLeaveRejectId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "reject"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(staffLeaveRejectId))
                    .andExpect(jsonPath("$.leave_status").value(2));

            mockMvc.perform(post("/api/hod/leaves/staff/" + staffLeaveApproveId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("action", "hold"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        } finally {
            deleteStudentQuietly(studentAdminId);
            deleteStaffQuietly(staffAdminId);
            deleteCourseQuietly(courseId);
            deleteSessionQuietly(sessionYearId);
        }
    }

    @Test
    void feedback_studentAndStaffReplyAndBlankReplyValidation() throws Exception {
        String suffix = uniqueSuffix();
        Long courseId = null;
        Long sessionYearId = null;
        Long staffAdminId = null;
        Long studentAdminId = null;

        try {
            courseId = createCourse("FbCourse-" + suffix);
            sessionYearId = createSession("2025-03-01", "2025-12-15");

            String staffEmail = "fb-staff-" + suffix + "@sms.local";
            String staffPassword = "StaffPass@123";
            staffAdminId = createStaff("fb_staff_" + suffix, staffEmail, staffPassword);

            String studentEmail = "fb-stu-" + suffix + "@sms.local";
            String studentPassword = "StudentPass@123";
            studentAdminId = createStudent("fb_stu_" + suffix, studentEmail, studentPassword, courseId, sessionYearId);

            String studentToken = loginAndGetToken(studentEmail, studentPassword);
            Long studentFeedbackId = submitStudentFeedback(studentToken, "Need more lab hours.");

            String staffToken = loginAndGetToken(staffEmail, staffPassword);
            Long staffFeedbackId = submitStaffFeedback(staffToken, "Projector in room 204 needs replacement.");

            // Student feedback: list, blank reply -> 400, valid reply -> 200
            mockMvc.perform(get("/api/hod/feedback/students/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", hasItem(studentFeedbackId.intValue())));

            mockMvc.perform(post("/api/hod/feedback/students/" + studentFeedbackId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("reply", "   "))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            mockMvc.perform(post("/api/hod/feedback/students/" + studentFeedbackId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("reply", "Additional lab slots scheduled."))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(studentFeedbackId))
                    .andExpect(jsonPath("$.feedback_reply").value("Additional lab slots scheduled."));

            // Staff feedback: list, blank reply -> 400, valid reply -> 200
            mockMvc.perform(get("/api/hod/feedback/staff/")
                            .header("Authorization", authHeader(hodToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].id", hasItem(staffFeedbackId.intValue())));

            mockMvc.perform(post("/api/hod/feedback/staff/" + staffFeedbackId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("reply", ""))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            mockMvc.perform(post("/api/hod/feedback/staff/" + staffFeedbackId + "/")
                            .header("Authorization", authHeader(hodToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("reply", "Maintenance ticket raised."))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(staffFeedbackId))
                    .andExpect(jsonPath("$.feedback_reply").value("Maintenance ticket raised."));
        } finally {
            deleteStudentQuietly(studentAdminId);
            deleteStaffQuietly(staffAdminId);
            deleteCourseQuietly(courseId);
            deleteSessionQuietly(sessionYearId);
        }
    }

    private Long createStaff(String username, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/staff/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "first_name", "Test",
                                "last_name", "Staff",
                                "username", username,
                                "email", email,
                                "password", password,
                                "address", "Test Staff Address"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("item").path("admin_id").asLong();
    }

    private Long createStudent(
            String username,
            String email,
            String password,
            Long courseId,
            Long sessionYearId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/students/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "first_name", "Test",
                                "last_name", "Student",
                                "username", username,
                                "email", email,
                                "password", password,
                                "course_id", courseId,
                                "session_year_id", sessionYearId,
                                "gender", "Female",
                                "address", "Test Student Address"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("item").path("admin_id").asLong();
    }

    private Long createCourse(String courseName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/courses/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("course_name", courseName))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("item").path("id").asLong();
    }

    private Long createSession(String startDate, String endDate) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/sessions/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "session_start_year", startDate,
                                "session_end_year", endDate
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("item").path("id").asLong();
    }

    private Long createSubject(String subjectName, Long courseId, Long staffAdminId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/subjects/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject_name", subjectName,
                                "course_id", courseId,
                                "staff_id", staffAdminId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("item").path("id").asLong();
    }

    private Long applyStudentLeave(String studentToken, String leaveDate, String message) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/student/leaves/")
                        .header("Authorization", authHeader(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leave_date", leaveDate,
                                "leave_message", message
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("id").asLong();
    }

    private Long applyStaffLeave(String staffToken, String leaveDate, String message) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/staff/leaves/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leave_date", leaveDate,
                                "leave_message", message
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("id").asLong();
    }

    private Long submitStudentFeedback(String studentToken, String feedback) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/student/feedback/")
                        .header("Authorization", authHeader(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("feedback", feedback))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("id").asLong();
    }

    private Long submitStaffFeedback(String staffToken, String feedback) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/staff/feedback/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("feedback", feedback))))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).path("id").asLong();
    }

    private void deleteStaffQuietly(Long adminId) {
        deleteResourceQuietly("/api/hod/staff/", adminId);
    }

    private void deleteStudentQuietly(Long adminId) {
        deleteResourceQuietly("/api/hod/students/", adminId);
    }

    private void deleteCourseQuietly(Long courseId) {
        deleteResourceQuietly("/api/hod/courses/", courseId);
    }

    private void deleteSessionQuietly(Long sessionId) {
        deleteResourceQuietly("/api/hod/sessions/", sessionId);
    }

    private void deleteSubjectQuietly(Long subjectId) {
        deleteResourceQuietly("/api/hod/subjects/", subjectId);
    }

    private void deleteResourceQuietly(String basePath, Long id) {
        if (id == null || id <= 0) {
            return;
        }
        try {
            mockMvc.perform(delete(basePath + id + "/")
                    .header("Authorization", authHeader(hodToken)));
        } catch (Exception ignored) {
            // Cleanup should not mask test failures.
        }
    }

    private void deleteMediaFilesQuietly(List<String> mediaPaths) {
        if (mediaDir == null || mediaPaths.isEmpty()) {
            return;
        }
        Path root = Paths.get(mediaDir).toAbsolutePath().normalize();
        for (String mediaPath : mediaPaths) {
            if (mediaPath == null || !mediaPath.startsWith("/media/")) {
                continue;
            }
            String fileName = mediaPath.substring("/media/".length());
            Path target = root.resolve(fileName).normalize();
            if (target.startsWith(root)) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException ignored) {
                    // Best-effort cleanup of temp test uploads.
                }
            }
        }
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private static String uniqueSuffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
