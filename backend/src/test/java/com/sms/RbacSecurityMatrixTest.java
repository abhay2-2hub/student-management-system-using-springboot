package com.sms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RbacSecurityMatrixTest extends BaseIntegrationTest {

    private String hodToken;
    private String staffToken;
    private String studentToken;

    @BeforeEach
    void setUpTokens() throws Exception {
        hodToken = loginAndGetToken("admin@gmail.com", "admin");
        staffToken = loginAndGetToken("staff@gmail.com", "staff");
        studentToken = loginAndGetToken("student@gmail.com", "student");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/hod/dashboard/",
            "/api/hod/staff/",
            "/api/hod/courses/",
            "/api/hod/audit-logs/",
            "/api/staff/dashboard/",
            "/api/staff/attendance/"
    })
    void studentToken_forbiddenOnHodAndStaffEndpoints(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("Authorization", authHeader(studentToken)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/hod/dashboard/",
            "/api/hod/students/",
            "/api/hod/audit-logs/",
            "/api/student/dashboard/",
            "/api/student/results/"
    })
    void staffToken_forbiddenOnHodAndStudentEndpoints(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("Authorization", authHeader(staffToken)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/staff/dashboard/",
            "/api/student/dashboard/"
    })
    void hodToken_forbiddenOnStaffAndStudentEndpoints(String path) throws Exception {
        mockMvc.perform(get(path)
                        .header("Authorization", authHeader(hodToken)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/me/",
            "/api/hod/dashboard/",
            "/api/hod/staff/",
            "/api/hod/courses/",
            "/api/hod/audit-logs/",
            "/api/staff/dashboard/",
            "/api/staff/attendance/",
            "/api/student/dashboard/",
            "/api/student/results/"
    })
    void unauthenticatedRequest_returns401AcrossAllPortals(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized());
    }
}
