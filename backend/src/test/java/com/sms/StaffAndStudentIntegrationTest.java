package com.sms;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class StaffAndStudentIntegrationTest extends BaseIntegrationTest {

    private String staffToken;
    private String otherStaffToken;
    private String studentToken;

    @BeforeEach
    void setUpTokens() throws Exception {
        staffToken = loginAndGetToken("staff@gmail.com", "staff");
        otherStaffToken = loginAndGetToken("cihezymo@mailinator.net", "DemoPass@123");
        studentToken = loginAndGetToken("student@gmail.com", "student");
    }

    @Test
    void staffDashboardAndMeta_returnAssignedSubjectsSessionsAndStats() throws Exception {
        MvcResult dashboardResult = mockMvc.perform(get("/api/staff/dashboard/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.counts.subjects").value(3))
                .andExpect(jsonPath("$.counts.students", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.counts.attendance_taken", greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.counts.approved_leaves", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.subject_stats.length()").value(3))
                .andExpect(jsonPath("$.subject_stats[*].name", hasItems("PHP", "Python", "java")))
                .andExpect(jsonPath("$.student_stats.length()", greaterThanOrEqualTo(2)))
                .andReturn();

        JsonNode dashboard = objectMapper.readTree(dashboardResult.getResponse().getContentAsString());
        long sumSubjectSessions = 0;
        for (JsonNode stat : dashboard.path("subject_stats")) {
            sumSubjectSessions += stat.path("sessions").asLong();
        }
        assertEquals(dashboard.path("counts").path("attendance_taken").asLong(), sumSubjectSessions);

        mockMvc.perform(get("/api/staff/meta/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjects.length()").value(3))
                .andExpect(jsonPath("$.subjects[*].subject_name", hasItems("PHP", "Python", "java")))
                .andExpect(jsonPath("$.subjects[*].subject_name", not(hasItem("Finance"))))
                .andExpect(jsonPath("$.sessions.length()").value(2))
                .andExpect(jsonPath("$.sessions[*].label", hasItems(
                        "2018-06-01 to 2020-06-30",
                        "2020-06-01 to 2022-06-30"
                )));
    }

    @Test
    void staffStudents_returnsCourseSessionRosterAndEnforcesSubjectOwnershipGuard() throws Exception {
        JsonNode staffMeta = getStaffMeta(staffToken);
        long phpSubjectId = findSubjectId(staffMeta, "PHP");
        long session2018Id = findSessionId(staffMeta, "2018-06-01 to 2020-06-30");

        MvcResult studentsResult = mockMvc.perform(get("/api/staff/students/")
                        .header("Authorization", authHeader(staffToken))
                        .param("subject_id", String.valueOf(phpSubjectId))
                        .param("session_year_id", String.valueOf(session2018Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[*].email", hasItems("student@gmail.com", "pymujemav@mailinator.net")))
                .andReturn();

        JsonNode studentsJson = objectMapper.readTree(studentsResult.getResponse().getContentAsString());
        JsonNode studentHeroRow = findItemByField(studentsJson.path("items"), "email", "student@gmail.com");
        assertNotNull(studentHeroRow);
        assertEquals(55.0, studentHeroRow.path("existing_result").path("assignment_marks").asDouble());
        assertEquals(60.0, studentHeroRow.path("existing_result").path("exam_marks").asDouble());

        JsonNode otherStaffMeta = getStaffMeta(otherStaffToken);
        long financeSubjectId = findSubjectId(otherStaffMeta, "Finance");

        mockMvc.perform(get("/api/staff/students/")
                        .header("Authorization", authHeader(staffToken))
                        .param("subject_id", String.valueOf(financeSubjectId))
                        .param("session_year_id", String.valueOf(session2018Id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void staffAttendance_takeListViewAndUpdateLifecycle() throws Exception {
        JsonNode staffMeta = getStaffMeta(staffToken);
        long phpSubjectId = findSubjectId(staffMeta, "PHP");
        long session2018Id = findSessionId(staffMeta, "2018-06-01 to 2020-06-30");
        JsonNode roster = getStaffStudents(staffToken, phpSubjectId, session2018Id);
        long student1AdminId = findStudentAdminIdByEmail(roster, "student@gmail.com");
        long student2AdminId = findStudentAdminIdByEmail(roster, "pymujemav@mailinator.net");

        String attendanceDate = "2026-03-15";
        MvcResult createResult = mockMvc.perform(post("/api/staff/attendance/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject_id", phpSubjectId,
                                "session_year_id", session2018Id,
                                "attendance_date", attendanceDate,
                                "records", List.of(
                                        Map.of("admin_id", student1AdminId, "status", true),
                                        Map.of("admin_id", student2AdminId, "status", false)
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andExpect(jsonPath("$.saved").value(true))
                .andReturn();

        long attendanceId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult datesResult = mockMvc.perform(get("/api/staff/attendance/")
                        .header("Authorization", authHeader(staffToken))
                        .param("subject_id", String.valueOf(phpSubjectId))
                        .param("session_year_id", String.valueOf(session2018Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(2)))
                .andReturn();

        JsonNode datesItems = objectMapper.readTree(datesResult.getResponse().getContentAsString()).path("items");
        JsonNode createdSummary = findItemByLongField(datesItems, "id", attendanceId);
        assertNotNull(createdSummary);
        assertEquals(attendanceDate, createdSummary.path("attendance_date").asText());
        assertEquals(session2018Id, createdSummary.path("session_year_id").asLong());

        MvcResult detailBeforeResult = mockMvc.perform(get("/api/staff/attendance/" + attendanceId + "/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(attendanceId))
                .andExpect(jsonPath("$.attendance_date").value(attendanceDate))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andReturn();

        JsonNode detailBeforeItems = objectMapper.readTree(detailBeforeResult.getResponse().getContentAsString())
                .path("items");
        assertTrue(findItemByLongField(detailBeforeItems, "admin_id", student1AdminId).path("status").asBoolean());
        assertFalse(findItemByLongField(detailBeforeItems, "admin_id", student2AdminId).path("status").asBoolean());

        mockMvc.perform(put("/api/staff/attendance/" + attendanceId + "/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "records", List.of(
                                        Map.of("admin_id", student1AdminId, "status", false),
                                        Map.of("admin_id", student2AdminId, "status", true)
                                )
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(true));

        MvcResult detailAfterResult = mockMvc.perform(get("/api/staff/attendance/" + attendanceId + "/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(attendanceId))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andReturn();

        JsonNode detailAfterItems = objectMapper.readTree(detailAfterResult.getResponse().getContentAsString())
                .path("items");
        assertFalse(findItemByLongField(detailAfterItems, "admin_id", student1AdminId).path("status").asBoolean());
        assertTrue(findItemByLongField(detailAfterItems, "admin_id", student2AdminId).path("status").asBoolean());

        mockMvc.perform(get("/api/staff/attendance/" + attendanceId + "/")
                        .header("Authorization", authHeader(otherStaffToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffResults_createThenUpdateAndList() throws Exception {
        JsonNode staffMeta = getStaffMeta(staffToken);
        long pythonSubjectId = findSubjectId(staffMeta, "Python");
        long session2018Id = findSessionId(staffMeta, "2018-06-01 to 2020-06-30");
        JsonNode roster = getStaffStudents(staffToken, pythonSubjectId, session2018Id);
        long wandaAdminId = findStudentAdminIdByEmail(roster, "pymujemav@mailinator.net");

        MvcResult createResult = mockMvc.perform(post("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "student_admin_id", wandaAdminId,
                                "subject_id", pythonSubjectId,
                                "assignment_marks", 28.5,
                                "exam_marks", 52.0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andExpect(jsonPath("$.created").value(true))
                .andExpect(jsonPath("$.assignment_marks").value(28.5))
                .andExpect(jsonPath("$.exam_marks").value(52.0))
                .andReturn();

        long resultId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("id").asLong();

        mockMvc.perform(post("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "student_admin_id", wandaAdminId,
                                "subject_id", pythonSubjectId,
                                "assignment_marks", 35.0,
                                "exam_marks", 71.5
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(resultId))
                .andExpect(jsonPath("$.created").value(false))
                .andExpect(jsonPath("$.assignment_marks").value(35.0))
                .andExpect(jsonPath("$.exam_marks").value(71.5));

        MvcResult listResult = mockMvc.perform(get("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(4)))
                .andReturn();

        JsonNode resultItems = objectMapper.readTree(listResult.getResponse().getContentAsString()).path("items");
        JsonNode updatedRow = findItemByLongField(resultItems, "id", resultId);
        assertNotNull(updatedRow);
        assertEquals(wandaAdminId, updatedRow.path("student_admin_id").asLong());
        assertEquals(pythonSubjectId, updatedRow.path("subject_id").asLong());
        assertEquals("Python", updatedRow.path("subject_name").asText());
        assertEquals(35.0, updatedRow.path("assignment_marks").asDouble());
        assertEquals(71.5, updatedRow.path("exam_marks").asDouble());

        long financeSubjectId = findSubjectId(getStaffMeta(otherStaffToken), "Finance");
        mockMvc.perform(post("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "student_admin_id", wandaAdminId,
                                "subject_id", financeSubjectId,
                                "assignment_marks", 20.0,
                                "exam_marks", 50.0
                        ))))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffLeavesAndFeedback_applySubmitAndList() throws Exception {
        MvcResult initialLeavesResult = mockMvc.perform(get("/api/staff/leaves/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(4)))
                .andReturn();
        int initialLeaveCount = objectMapper.readTree(initialLeavesResult.getResponse().getContentAsString())
                .path("items").size();

        MvcResult applyLeaveResult = mockMvc.perform(post("/api/staff/leaves/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leave_date", "2026-04-10",
                                "leave_message", "Attending academic conference"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andExpect(jsonPath("$.leave_status").value(0))
                .andReturn();
        long leaveId = objectMapper.readTree(applyLeaveResult.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult updatedLeavesResult = mockMvc.perform(get("/api/staff/leaves/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(initialLeaveCount + 1))
                .andReturn();
        JsonNode createdLeave = findItemByLongField(
                objectMapper.readTree(updatedLeavesResult.getResponse().getContentAsString()).path("items"),
                "id",
                leaveId
        );
        assertNotNull(createdLeave);
        assertEquals("2026-04-10", createdLeave.path("leave_date").asText());
        assertEquals("Attending academic conference", createdLeave.path("leave_message").asText());
        assertEquals(0, createdLeave.path("leave_status").asInt());

        MvcResult initialFeedbackResult = mockMvc.perform(get("/api/staff/feedback/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(4)))
                .andReturn();
        int initialFeedbackCount = objectMapper.readTree(initialFeedbackResult.getResponse().getContentAsString())
                .path("items").size();

        MvcResult submitFeedbackResult = mockMvc.perform(post("/api/staff/feedback/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "feedback", "Need updated lab workstations"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andReturn();
        long feedbackId = objectMapper.readTree(submitFeedbackResult.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult updatedFeedbackResult = mockMvc.perform(get("/api/staff/feedback/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(initialFeedbackCount + 1))
                .andReturn();
        JsonNode createdFeedback = findItemByLongField(
                objectMapper.readTree(updatedFeedbackResult.getResponse().getContentAsString()).path("items"),
                "id",
                feedbackId
        );
        assertNotNull(createdFeedback);
        assertEquals("Need updated lab workstations", createdFeedback.path("feedback").asText());
        assertEquals("", createdFeedback.path("feedback_reply").asText());
    }

    @Test
    void studentDashboardAndSubjects_returnCourseSessionAndSubjectBreakdown() throws Exception {
        MvcResult dashboardResult = mockMvc.perform(get("/api/student/dashboard/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course_name").value("Bsc. IT"))
                .andExpect(jsonPath("$.session_label").value("2018-06-01 to 2020-06-30"))
                .andExpect(jsonPath("$.counts.subjects").value(2))
                .andExpect(jsonPath("$.counts.total_attendance", greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.subject_attendance.length()").value(2))
                .andExpect(jsonPath("$.subject_attendance[*].subject_name", hasItems("PHP", "Python")))
                .andReturn();

        JsonNode dashboard = objectMapper.readTree(dashboardResult.getResponse().getContentAsString());
        long total = dashboard.path("counts").path("total_attendance").asLong();
        long present = dashboard.path("counts").path("present").asLong();
        long absent = dashboard.path("counts").path("absent").asLong();
        assertEquals(total, present + absent);

        long subjectPresent = 0;
        long subjectAbsent = 0;
        for (JsonNode subjectStat : dashboard.path("subject_attendance")) {
            subjectPresent += subjectStat.path("present").asLong();
            subjectAbsent += subjectStat.path("absent").asLong();
        }
        assertEquals(present, subjectPresent);
        assertEquals(absent, subjectAbsent);

        mockMvc.perform(get("/api/student/subjects/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[*].subject_name", hasItems("PHP", "Python")))
                .andExpect(jsonPath("$.items[*].staff_name", hasItem("Staff Kumar")));
    }

    @Test
    void studentAttendance_filtersBySubjectAndDateRangeAndRejectsInvalidDates() throws Exception {
        MvcResult subjectsResult = mockMvc.perform(get("/api/student/subjects/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode subjectItems = objectMapper.readTree(subjectsResult.getResponse().getContentAsString()).path("items");
        long phpSubjectId = findItemByField(subjectItems, "subject_name", "PHP").path("id").asLong();
        long pythonSubjectId = findItemByField(subjectItems, "subject_name", "Python").path("id").asLong();

        mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(6)));

        MvcResult phpOnlyResult = mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken))
                        .param("subject_id", String.valueOf(phpSubjectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(1)))
                .andReturn();
        for (JsonNode row : objectMapper.readTree(phpOnlyResult.getResponse().getContentAsString()).path("items")) {
            assertEquals("PHP", row.path("subject_name").asText());
        }

        mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken))
                        .param("start_date", "2020-06-25")
                        .param("end_date", "2020-06-25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].subject_name").value("Python"))
                .andExpect(jsonPath("$.items[0].attendance_date").value("2020-06-25"))
                .andExpect(jsonPath("$.items[0].status").value(true));

        MvcResult pythonDayResult = mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken))
                        .param("subject_id", String.valueOf(pythonSubjectId))
                        .param("start_date", "2020-06-26")
                        .param("end_date", "2020-06-26"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4))
                .andReturn();
        for (JsonNode row : objectMapper.readTree(pythonDayResult.getResponse().getContentAsString()).path("items")) {
            assertEquals("Python", row.path("subject_name").asText());
            assertEquals("2020-06-26", row.path("attendance_date").asText());
        }

        mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken))
                        .param("start_date", "invalid-date")
                        .param("end_date", "2020-06-26"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        mockMvc.perform(get("/api/student/attendance/")
                        .header("Authorization", authHeader(studentToken))
                        .param("start_date", "2020-06-25")
                        .param("end_date", "2020/06/26"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void studentResults_computesTotalMarksAndPassingThreshold() throws Exception {
        JsonNode staffMeta = getStaffMeta(staffToken);
        long pythonSubjectId = findSubjectId(staffMeta, "Python");
        long session2018Id = findSessionId(staffMeta, "2018-06-01 to 2020-06-30");
        long studentAdminId = findStudentAdminIdByEmail(
                getStaffStudents(staffToken, pythonSubjectId, session2018Id),
                "student@gmail.com"
        );

        mockMvc.perform(post("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "student_admin_id", studentAdminId,
                                "subject_id", pythonSubjectId,
                                "assignment_marks", 25.0,
                                "exam_marks", 39.0
                        ))))
                .andExpect(status().isOk());

        MvcResult resultsResponse = mockMvc.perform(get("/api/student/results/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andReturn();

        JsonNode resultItems = objectMapper.readTree(resultsResponse.getResponse().getContentAsString()).path("items");
        JsonNode phpRow = findItemByField(resultItems, "subject_name", "PHP");
        assertNotNull(phpRow);
        assertEquals(55.0, phpRow.path("assignment_marks").asDouble());
        assertEquals(60.0, phpRow.path("exam_marks").asDouble());
        assertEquals(115.0, phpRow.path("total_marks").asDouble());
        assertTrue(phpRow.path("passed").asBoolean());

        JsonNode pythonFailRow = findItemByField(resultItems, "subject_name", "Python");
        assertNotNull(pythonFailRow);
        assertEquals(25.0, pythonFailRow.path("assignment_marks").asDouble());
        assertEquals(39.0, pythonFailRow.path("exam_marks").asDouble());
        assertEquals(64.0, pythonFailRow.path("total_marks").asDouble());
        assertFalse(pythonFailRow.path("passed").asBoolean());

        mockMvc.perform(post("/api/staff/results/")
                        .header("Authorization", authHeader(staffToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "student_admin_id", studentAdminId,
                                "subject_id", pythonSubjectId,
                                "assignment_marks", 25.0,
                                "exam_marks", 40.0
                        ))))
                .andExpect(status().isOk());

        MvcResult boundaryResponse = mockMvc.perform(get("/api/student/results/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode boundaryItems = objectMapper.readTree(boundaryResponse.getResponse().getContentAsString()).path("items");
        for (JsonNode row : boundaryItems) {
            double assignment = row.path("assignment_marks").asDouble();
            double exam = row.path("exam_marks").asDouble();
            assertEquals(assignment + exam, row.path("total_marks").asDouble());
            assertEquals(exam >= 40.0, row.path("passed").asBoolean());
        }
        JsonNode pythonPassRow = findItemByField(boundaryItems, "subject_name", "Python");
        assertNotNull(pythonPassRow);
        assertEquals(65.0, pythonPassRow.path("total_marks").asDouble());
        assertTrue(pythonPassRow.path("passed").asBoolean());
    }

    @Test
    void studentLeavesAndFeedback_applySubmitAndList() throws Exception {
        MvcResult initialLeavesResult = mockMvc.perform(get("/api/student/leaves/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(1)))
                .andReturn();
        int initialLeaveCount = objectMapper.readTree(initialLeavesResult.getResponse().getContentAsString())
                .path("items").size();

        MvcResult applyLeaveResult = mockMvc.perform(post("/api/student/leaves/")
                        .header("Authorization", authHeader(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "leave_date", "2026-05-01",
                                "leave_message", "Medical checkup"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andExpect(jsonPath("$.leave_status").value(0))
                .andReturn();
        long leaveId = objectMapper.readTree(applyLeaveResult.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult updatedLeavesResult = mockMvc.perform(get("/api/student/leaves/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(initialLeaveCount + 1))
                .andReturn();
        JsonNode createdLeave = findItemByLongField(
                objectMapper.readTree(updatedLeavesResult.getResponse().getContentAsString()).path("items"),
                "id",
                leaveId
        );
        assertNotNull(createdLeave);
        assertEquals("2026-05-01", createdLeave.path("leave_date").asText());
        assertEquals("Medical checkup", createdLeave.path("leave_message").asText());
        assertEquals(0, createdLeave.path("leave_status").asInt());

        MvcResult initialFeedbackResult = mockMvc.perform(get("/api/student/feedback/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(2)))
                .andReturn();
        int initialFeedbackCount = objectMapper.readTree(initialFeedbackResult.getResponse().getContentAsString())
                .path("items").size();

        MvcResult submitFeedbackResult = mockMvc.perform(post("/api/student/feedback/")
                        .header("Authorization", authHeader(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "feedback", "Please upload recorded lab tutorials"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", greaterThan(0)))
                .andReturn();
        long feedbackId = objectMapper.readTree(submitFeedbackResult.getResponse().getContentAsString())
                .path("id").asLong();

        MvcResult updatedFeedbackResult = mockMvc.perform(get("/api/student/feedback/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(initialFeedbackCount + 1))
                .andReturn();
        JsonNode createdFeedback = findItemByLongField(
                objectMapper.readTree(updatedFeedbackResult.getResponse().getContentAsString()).path("items"),
                "id",
                feedbackId
        );
        assertNotNull(createdFeedback);
        assertEquals("Please upload recorded lab tutorials", createdFeedback.path("feedback").asText());
        assertEquals("", createdFeedback.path("feedback_reply").asText());
    }

    private JsonNode getStaffMeta(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/staff/meta/")
                        .header("Authorization", authHeader(token)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getStaffStudents(String token, long subjectId, long sessionYearId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/staff/students/")
                        .header("Authorization", authHeader(token))
                        .param("subject_id", String.valueOf(subjectId))
                        .param("session_year_id", String.valueOf(sessionYearId)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private static long findSubjectId(JsonNode staffMeta, String subjectName) {
        JsonNode match = findItemByField(staffMeta.path("subjects"), "subject_name", subjectName);
        assertNotNull(match, "Expected subject in meta: " + subjectName);
        return match.path("id").asLong();
    }

    private static long findSessionId(JsonNode staffMeta, String label) {
        JsonNode match = findItemByField(staffMeta.path("sessions"), "label", label);
        assertNotNull(match, "Expected session in meta: " + label);
        return match.path("id").asLong();
    }

    private static long findStudentAdminIdByEmail(JsonNode studentsResponse, String email) {
        JsonNode match = findItemByField(studentsResponse.path("items"), "email", email);
        assertNotNull(match, "Expected student in roster: " + email);
        return match.path("admin_id").asLong();
    }

    private static JsonNode findItemByField(JsonNode arrayNode, String fieldName, String expectedValue) {
        for (JsonNode item : arrayNode) {
            if (expectedValue.equals(item.path(fieldName).asText())) {
                return item;
            }
        }
        return null;
    }

    private static JsonNode findItemByLongField(JsonNode arrayNode, String fieldName, long expectedValue) {
        for (JsonNode item : arrayNode) {
            if (item.path(fieldName).asLong() == expectedValue) {
                return item;
            }
        }
        return null;
    }
}
