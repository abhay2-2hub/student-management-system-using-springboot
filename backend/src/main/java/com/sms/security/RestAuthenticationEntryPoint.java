package com.sms.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.audit.AuditService;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public RestAuthenticationEntryPoint(AuditService auditService, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException, ServletException {

        String ipAddress = extractClientIp(request);
        String details = "Authentication required for " + request.getMethod() + " " + request.getRequestURI();

        log.warn("Unauthorized request to {} {} from {}", request.getMethod(), request.getRequestURI(), ipAddress);

        try {
            auditService.recordSecurityEvent(
                    null,
                    null,
                    null,
                    AuditAction.AUTH_REQUIRED,
                    AuditStatus.DENIED,
                    "ENDPOINT",
                    request.getRequestURI(),
                    details,
                    ipAddress);
        } catch (Exception ex) {
            log.error("Failed to record AUTH_REQUIRED audit event", ex);
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), Map.of("error", "Authentication required."));
    }

    static String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            int commaIdx = forwardedFor.indexOf(',');
            return (commaIdx > 0 ? forwardedFor.substring(0, commaIdx) : forwardedFor).trim();
        }
        return request.getRemoteAddr();
    }
}
