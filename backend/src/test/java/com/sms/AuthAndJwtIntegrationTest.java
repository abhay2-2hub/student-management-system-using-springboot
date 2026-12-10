package com.sms;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuthAndJwtIntegrationTest extends BaseIntegrationTest {

    @Test
    void login_validHodCredentials_returnsTokenAndHodClaims() throws Exception {
        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", "admin"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.email").value("admin@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("1"))
                .andExpect(jsonPath("$.user.role").value("HOD"))
                .andExpect(jsonPath("$.user.permissions.length()", greaterThan(0)))
                .andExpect(jsonPath("$.user.permissions", hasItems(
                        "DASHBOARD_HOD", "STAFF_READ", "AUDIT_READ", "PROFILE_SELF"
                )));
    }

    @Test
    void login_validStaffCredentials_returnsTokenAndStaffClaims() throws Exception {
        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "staff@gmail.com",
                                "password", "staff"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.email").value("staff@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("2"))
                .andExpect(jsonPath("$.user.role").value("Staff"))
                .andExpect(jsonPath("$.user.permissions.length()", greaterThan(0)))
                .andExpect(jsonPath("$.user.permissions", hasItems(
                        "DASHBOARD_STAFF", "ATTENDANCE_TAKE", "RESULT_WRITE", "PROFILE_SELF"
                )));
    }

    @Test
    void login_validStudentCredentials_returnsTokenAndStudentClaims() throws Exception {
        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "student@gmail.com",
                                "password", "student"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.email").value("student@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("3"))
                .andExpect(jsonPath("$.user.role").value("Student"))
                .andExpect(jsonPath("$.user.permissions.length()", greaterThan(0)))
                .andExpect(jsonPath("$.user.permissions", hasItems(
                        "DASHBOARD_STUDENT", "ATTENDANCE_VIEW_OWN", "RESULT_VIEW_OWN", "PROFILE_SELF"
                )));
    }

    @Test
    void login_blankEmailOrPassword_returns400WithError() throws Exception {
        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "   ",
                                "password", "admin"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", ""
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void login_invalidPassword_returns401WithError() throws Exception {
        mockMvc.perform(post("/api/login/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@gmail.com",
                                "password", "wrong-password"
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void me_missingTamperedOrMalformedJwt_returns401() throws Exception {
        mockMvc.perform(get("/api/me/"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        mockMvc.perform(get("/api/me/")
                        .header("Authorization", "Bearer malformed.jwt.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));

        String validToken = loginAndGetToken("admin@gmail.com", "admin");
        String tamperedToken = tamperJwtSignature(validToken);

        mockMvc.perform(get("/api/me/")
                        .header("Authorization", authHeader(tamperedToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", not(emptyOrNullString())));
    }

    @Test
    void me_trailingSlashAndNonTrailingSlash_bothReturn200() throws Exception {
        String token = loginAndGetToken("admin@gmail.com", "admin");

        mockMvc.perform(get("/api/me/")
                        .header("Authorization", authHeader(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("admin@gmail.com"));

        mockMvc.perform(get("/api/me")
                        .header("Authorization", authHeader(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("admin@gmail.com"));
    }

    @Test
    void me_returnsRoleSpecificProfileFieldsForHodStaffAndStudent() throws Exception {
        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        mockMvc.perform(get("/api/me/")
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("admin@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("1"))
                .andExpect(jsonPath("$.user.role").value("HOD"))
                .andExpect(jsonPath("$.address").doesNotExist());

        String staffToken = loginAndGetToken("staff@gmail.com", "staff");
        mockMvc.perform(get("/api/me/")
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("staff@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("2"))
                .andExpect(jsonPath("$.user.role").value("Staff"))
                .andExpect(jsonPath("$.address").value("Occaecat aut maiores2"));

        String studentToken = loginAndGetToken("student@gmail.com", "student");
        mockMvc.perform(get("/api/me/")
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("student@gmail.com"))
                .andExpect(jsonPath("$.user.user_type").value("3"))
                .andExpect(jsonPath("$.user.role").value("Student"))
                .andExpect(jsonPath("$.address").value("Maxime voluptates porro iste temporibus velit odio"))
                .andExpect(jsonPath("$.gender").value("Female"))
                .andExpect(jsonPath("$.course_name").value("Bsc. IT"))
                .andExpect(jsonPath("$.session_label").value("2018-06-01 to 2020-06-30"));
    }

    @Test
    void logout_invalidatesCurrentJwtSoSubsequentMeReturns401() throws Exception {
        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "logout-test-" + suffix + "@sms.local";
        String username = "logout_" + suffix;
        String password = "TempPass@123";

        Long disposableAdminId = createDisposableStaff(hodToken, username, email, password);
        try {
            String token = loginAndGetToken(email, password);

            mockMvc.perform(get("/api/me/")
                            .header("Authorization", authHeader(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.email").value(email));

            mockMvc.perform(post("/api/logout/")
                            .header("Authorization", authHeader(token)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message", not(emptyOrNullString())));

            mockMvc.perform(get("/api/me/")
                            .header("Authorization", authHeader(token)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error", not(emptyOrNullString())));
        } finally {
            deleteDisposableStaff(hodToken, disposableAdminId);
        }
    }

    @Test
    void updateProfilePasswordChange_invalidatesOldJwtAndReturnsWorkingNewJwt() throws Exception {
        String hodToken = loginAndGetToken("admin@gmail.com", "admin");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "pwd-test-" + suffix + "@sms.local";
        String username = "pwd_" + suffix;
        String oldPassword = "OldPass@123";
        String newPassword = "NewPass@456";

        Long disposableAdminId = createDisposableStaff(hodToken, username, email, oldPassword);
        try {
            String oldToken = loginAndGetToken(email, oldPassword);

            MvcResult updateResult = mockMvc.perform(put("/api/me/")
                            .header("Authorization", authHeader(oldToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "first_name", "Updated",
                                    "last_name", "Staff",
                                    "password", newPassword,
                                    "address", "New Address 123"
                            ))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                    .andExpect(jsonPath("$.user.email").value(email))
                    .andExpect(jsonPath("$.user.permissions", hasItem("PROFILE_SELF")))
                    .andReturn();

            JsonNode updateJson = objectMapper.readTree(updateResult.getResponse().getContentAsString());
            String newToken = updateJson.get("token").asText();

            mockMvc.perform(get("/api/me/")
                            .header("Authorization", authHeader(oldToken)))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/me/")
                            .header("Authorization", authHeader(newToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.email").value(email))
                    .andExpect(jsonPath("$.user.first_name").value("Updated"))
                    .andExpect(jsonPath("$.address").value("New Address 123"));

            mockMvc.perform(post("/api/login/")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", email,
                                    "password", oldPassword
                            ))))
                    .andExpect(status().isUnauthorized());

            String reloginToken = loginAndGetToken(email, newPassword);
            mockMvc.perform(get("/api/me/")
                            .header("Authorization", authHeader(reloginToken)))
                    .andExpect(status().isOk());
        } finally {
            deleteDisposableStaff(hodToken, disposableAdminId);
        }
    }

    private Long createDisposableStaff(String hodToken, String username, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/hod/staff/")
                        .header("Authorization", authHeader(hodToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "first_name", "Disposable",
                                "last_name", "Tester",
                                "username", username,
                                "email", email,
                                "password", password,
                                "address", "Initial Address"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("item").path("admin_id").asLong();
    }

    private void deleteDisposableStaff(String hodToken, Long adminId) throws Exception {
        if (adminId == null || adminId <= 0) {
            return;
        }
        mockMvc.perform(delete("/api/hod/staff/" + adminId)
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isOk());
    }

    private static String tamperJwtSignature(String jwt) {
        int lastDot = jwt.lastIndexOf('.');
        String prefix = jwt.substring(0, lastDot + 1);
        String sig = jwt.substring(lastDot + 1);
        char replacement = sig.charAt(0) == 'a' ? 'b' : 'a';
        return prefix + replacement + sig.substring(1);
    }
}
