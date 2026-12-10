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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(RestAccessDeniedHandler.class);

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(AuditService auditService, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException, ServletException {

        Long actorId = null;
        String actorEmail = null;
        String actorRole = null;

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            actorId = principal.getUserId();
            actorEmail = principal.getEmail();
            actorRole = principal.getRoleName();
        }

        String ipAddress = RestAuthenticationEntryPoint.extractClientIp(request);
        String details = "Access denied for " + request.getMethod() + " " + request.getRequestURI();

        log.warn("Access denied for user={} role={} on {} {} from {}",
                actorEmail, actorRole, request.getMethod(), request.getRequestURI(), ipAddress);

        try {
            auditService.recordSecurityEvent(
                    actorId,
                    actorEmail,
                    actorRole,
                    AuditAction.ACCESS_DENIED,
                    AuditStatus.DENIED,
                    "ENDPOINT",
                    request.getRequestURI(),
                    details,
                    ipAddress);
        } catch (Exception ex) {
            log.error("Failed to record ACCESS_DENIED audit event", ex);
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), Map.of("error", "Permission denied."));
    }
}
