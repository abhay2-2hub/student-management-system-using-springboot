package com.sms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.sms.audit.RequestLoggingFilter;
import com.sms.domain.entity.AuditLog;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import com.sms.repository.AuditLogRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuditAndLoggingIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void loginFailure_wrongPasswordAndUnknownEmail_writesLoginFailureAuditLogs() throws Exception {
        String existingUserRequestId = "req-login-fail-pwd-" + UUID.randomUUID();

        mockMvc.perform(post("/api/login/")
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, existingUserRequestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", "wrong-password"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, existingUserRequestId))
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        AuditLog wrongPwdLog = findSingleAuditLogByRequestId(existingUserRequestId);
        assertThat(wrongPwdLog.getAction()).isEqualTo(AuditAction.LOGIN_FAILURE);
        assertThat(wrongPwdLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(wrongPwdLog.getActorId()).isNotNull();
        assertThat(wrongPwdLog.getActorEmail()).isEqualTo("admin@gmail.com");
        assertThat(wrongPwdLog.getActorRole()).isEqualTo("ROLE_HOD");
        assertThat(wrongPwdLog.getResourceType()).isEqualTo("USER");
        assertThat(wrongPwdLog.getDetails()).contains("Invalid password");
        assertThat(wrongPwdLog.getCreatedAt()).isNotNull();

        String unknownEmail = "missing-" + UUID.randomUUID() + "@sms.local";
        String unknownUserRequestId = "req-login-fail-unknown-" + UUID.randomUUID();

        mockMvc.perform(post("/api/login/")
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, unknownUserRequestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", unknownEmail,
                                "password", "any-password"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, unknownUserRequestId));

        AuditLog unknownUserLog = findSingleAuditLogByRequestId(unknownUserRequestId);
        assertThat(unknownUserLog.getAction()).isEqualTo(AuditAction.LOGIN_FAILURE);
        assertThat(unknownUserLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(unknownUserLog.getActorId()).isNull();
        assertThat(unknownUserLog.getActorEmail()).isEqualTo(unknownEmail);
        assertThat(unknownUserLog.getActorRole()).isNull();
        assertThat(unknownUserLog.getResourceType()).isEqualTo("USER");
        assertThat(unknownUserLog.getDetails()).contains("Invalid email or password");
    }

    @Test
    void loginSuccess_validCredentials_writesLoginSuccessAuditLog() throws Exception {
        String requestId = "req-login-ok-" + UUID.randomUUID();

        mockMvc.perform(post("/api/login/")
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, requestId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", "admin"
                        ))))
                .andExpect(status().isOk())
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, requestId))
                .andExpect(jsonPath("$.token", not(emptyOrNullString())));

        AuditLog entry = findSingleAuditLogByRequestId(requestId);
        assertThat(entry.getAction()).isEqualTo(AuditAction.LOGIN_SUCCESS);
        assertThat(entry.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(entry.getActorId()).isNotNull();
        assertThat(entry.getActorEmail()).isEqualTo("admin@gmail.com");
        assertThat(entry.getActorRole()).isEqualTo("ROLE_HOD");
        assertThat(entry.getResourceType()).isEqualTo("USER");
        assertThat(entry.getResourceId()).isEqualTo(String.valueOf(entry.getActorId()));
        assertThat(entry.getDetails()).isEqualTo("User logged in");
        assertThat(entry.getCreatedAt()).isNotNull();
    }

    @Test
    void studentCallingHodStaffEndpoint_writesAccessDeniedAuditLog() throws Exception {
        String studentToken = loginAndGetToken("student@gmail.com", "student");
        String requestId = "req-denied-" + UUID.randomUUID();

        mockMvc.perform(get("/api/hod/staff/")
                        .header("Authorization", authHeader(studentToken))
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, requestId))
                .andExpect(status().isForbidden())
                .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, requestId))
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        AuditLog entry = findSingleAuditLogByRequestId(requestId);
        assertThat(entry.getAction()).isEqualTo(AuditAction.ACCESS_DENIED);
        assertThat(entry.getStatus()).isEqualTo(AuditStatus.DENIED);
        assertThat(entry.getActorId()).isNotNull();
        assertThat(entry.getActorEmail()).isEqualTo("student@gmail.com");
        assertThat(entry.getActorRole()).isEqualTo("ROLE_STUDENT");
        assertThat(entry.getResourceType()).isEqualTo("ENDPOINT");
        assertThat(entry.getResourceId()).startsWith("/api/hod/staff");
        assertThat(entry.getDetails()).contains("Access denied for GET");
    }

    @Test
    void hodCourseCreation_writesCourseCreateAuditLog() throws Exception {
        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        String requestId = "req-course-create-" + UUID.randomUUID();
        String courseName = "Audit Course " + UUID.randomUUID().toString().substring(0, 8);
        Long createdCourseId = null;

        try {
            MvcResult createResult = mockMvc.perform(post("/api/hod/courses/")
                            .header("Authorization", authHeader(hodToken))
                            .header(RequestLoggingFilter.REQUEST_ID_HEADER, requestId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("course_name", courseName))))
                    .andExpect(status().isCreated())
                    .andExpect(header().string(RequestLoggingFilter.REQUEST_ID_HEADER, requestId))
                    .andExpect(jsonPath("$.item.course_name").value(courseName))
                    .andReturn();

            JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
            createdCourseId = createdJson.path("item").path("id").asLong();
            assertThat(createdCourseId).isPositive();

            AuditLog entry = findSingleAuditLogByRequestId(requestId);
            assertThat(entry.getAction()).isEqualTo(AuditAction.COURSE_CREATE);
            assertThat(entry.getStatus()).isEqualTo(AuditStatus.SUCCESS);
            assertThat(entry.getActorId()).isNotNull();
            assertThat(entry.getActorEmail()).isEqualTo("admin@gmail.com");
            assertThat(entry.getActorRole()).isEqualTo("ROLE_HOD");
            assertThat(entry.getResourceType()).isEqualTo("COURSE");
            assertThat(entry.getResourceId()).isEqualTo(String.valueOf(createdCourseId));
            assertThat(entry.getDetails()).contains("createCourse");
        } finally {
            deleteCourseQuietly(hodToken, createdCourseId);
        }
    }

    @Test
    void listAuditLogs_asHodWithFilters_returnsMatchingDtosAndInvalidActionReturns400() throws Exception {
        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String courseName = "Filter Course " + suffix;
        String uniqueCourseReqId = "req-filter-course-" + suffix;
        String uniqueFailEmail = "filter-fail-" + suffix + "@sms.local";
        Long createdCourseId = null;

        try {
            MvcResult createResult = mockMvc.perform(post("/api/hod/courses/")
                            .header("Authorization", authHeader(hodToken))
                            .header(RequestLoggingFilter.REQUEST_ID_HEADER, uniqueCourseReqId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("course_name", courseName))))
                    .andExpect(status().isCreated())
                    .andReturn();

            createdCourseId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                    .path("item").path("id").asLong();
            String courseIdStr = String.valueOf(createdCourseId);

            mockMvc.perform(post("/api/login/")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", uniqueFailEmail,
                                    "password", "bad-pass"
                            ))))
                    .andExpect(status().isUnauthorized());

            // Combined action, status, and search filter for COURSE_CREATE
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("action", "COURSE_CREATE")
                            .param("status", "SUCCESS")
                            .param("search", uniqueCourseReqId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()", is(1)))
                    .andExpect(jsonPath("$.items[0].id").isNumber())
                    .andExpect(jsonPath("$.items[0].actor_email").value("admin@gmail.com"))
                    .andExpect(jsonPath("$.items[0].actor_role").value("ROLE_HOD"))
                    .andExpect(jsonPath("$.items[0].action").value("COURSE_CREATE"))
                    .andExpect(jsonPath("$.items[0].resource_type").value("COURSE"))
                    .andExpect(jsonPath("$.items[0].resource_id").value(courseIdStr))
                    .andExpect(jsonPath("$.items[0].status").value("SUCCESS"))
                    .andExpect(jsonPath("$.items[0].details", not(emptyOrNullString())))
                    .andExpect(jsonPath("$.items[0].ip_address", not(emptyOrNullString())))
                    .andExpect(jsonPath("$.items[0].request_id").value(uniqueCourseReqId))
                    .andExpect(jsonPath("$.items[0].created_at", not(emptyOrNullString())));

            // Case-insensitive enum parsing + search by actor_email for LOGIN_FAILURE
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("action", "login_failure")
                            .param("status", "failure")
                            .param("search", uniqueFailEmail))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()", is(1)))
                    .andExpect(jsonPath("$.items[0].action").value("LOGIN_FAILURE"))
                    .andExpect(jsonPath("$.items[0].status").value("FAILURE"))
                    .andExpect(jsonPath("$.items[0].actor_email").value(uniqueFailEmail));

            // Action-only filter returns only matching action
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("action", "LOGIN_FAILURE")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.items[*].action", everyItem(is("LOGIN_FAILURE"))));

            // Status-only filter returns only matching status
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("status", "FAILURE")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()", greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.items[*].status", everyItem(is("FAILURE"))));

            // Search-only filter matches actor_email
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("search", uniqueFailEmail))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()", is(1)))
                    .andExpect(jsonPath("$.items[0].actor_email").value(uniqueFailEmail));

            // Mismatched status + action returns empty list
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("action", "LOGIN_FAILURE")
                            .param("status", "SUCCESS")
                            .param("search", uniqueFailEmail))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", empty()));

            // Invalid action returns 400
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("action", "NOT_A_VALID_ACTION"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));

            // Invalid status returns 400
            mockMvc.perform(get("/api/hod/audit-logs/")
                            .header("Authorization", authHeader(hodToken))
                            .param("status", "NOT_A_VALID_STATUS"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        } finally {
            deleteCourseQuietly(hodToken, createdCourseId);
        }
    }

    @Test
    void listAuditLogs_asStaffOrStudent_returns403() throws Exception {
        String staffToken = loginAndGetToken("staff@gmail.com", "staff");
        String studentToken = loginAndGetToken("student@gmail.com", "student");

        mockMvc.perform(get("/api/hod/audit-logs/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        mockMvc.perform(get("/api/hod/audit-logs/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void mdc_isClearedAfterHttpRequestsComplete() throws Exception {
        MDC.clear();

        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        assertMdcCleared();

        // Authenticated 200 request (populates requestId, clientIp, method, path, userId, userEmail, userRole)
        mockMvc.perform(get("/api/hod/audit-logs/")
                        .header("Authorization", authHeader(hodToken))
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, "req-mdc-200-" + UUID.randomUUID()))
                .andExpect(status().isOk());
        assertMdcCleared();

        // Failed login 401 request
        mockMvc.perform(post("/api/login/")
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, "req-mdc-401-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", "wrong-password"
                        ))))
                .andExpect(status().isUnauthorized());
        assertMdcCleared();

        // Forbidden 403 request with authenticated Student JWT
        String studentToken = loginAndGetToken("student@gmail.com", "student");
        assertMdcCleared();

        mockMvc.perform(get("/api/hod/staff/")
                        .header("Authorization", authHeader(studentToken))
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, "req-mdc-403-" + UUID.randomUUID()))
                .andExpect(status().isForbidden());
        assertMdcCleared();

        // Bad Request 400 request with authenticated HOD JWT
        mockMvc.perform(get("/api/hod/audit-logs/")
                        .header("Authorization", authHeader(hodToken))
                        .header(RequestLoggingFilter.REQUEST_ID_HEADER, "req-mdc-400-" + UUID.randomUUID())
                        .param("action", "INVALID_ACTION"))
                .andExpect(status().isBadRequest());
        assertMdcCleared();
    }

    private AuditLog findSingleAuditLogByRequestId(String requestId) {
        List<AuditLog> matches = auditLogRepository
                .searchAuditLogs(null, null, null, null, PageRequest.of(0, 500))
                .getContent()
                .stream()
                .filter(entry -> requestId.equals(entry.getRequestId()))
                .toList();

        assertThat(matches)
                .as("Expected exactly one audit log entry for requestId=%s", requestId)
                .hasSize(1);
        return matches.get(0);
    }

    private void deleteCourseQuietly(String hodToken, Long courseId) throws Exception {
        if (courseId == null || courseId <= 0) {
            return;
        }
        mockMvc.perform(delete("/api/hod/courses/" + courseId)
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isOk());
    }

    private static void assertMdcCleared() {
        assertThat(MDC.get(RequestLoggingFilter.MDC_REQUEST_ID)).isNull();
        assertThat(MDC.get(RequestLoggingFilter.MDC_CLIENT_IP)).isNull();
        assertThat(MDC.get(RequestLoggingFilter.MDC_METHOD)).isNull();
        assertThat(MDC.get(RequestLoggingFilter.MDC_PATH)).isNull();
        assertThat(MDC.get("userId")).isNull();
        assertThat(MDC.get("userEmail")).isNull();
        assertThat(MDC.get("userRole")).isNull();
        Map<String, String> copy = MDC.getCopyOfContextMap();
        assertThat(copy == null || copy.isEmpty()).isTrue();
    }
}
