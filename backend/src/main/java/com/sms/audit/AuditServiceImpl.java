package com.sms.audit;

import com.sms.domain.entity.AuditLog;
import com.sms.domain.entity.User;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import com.sms.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditServiceImpl implements AuditService {

    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("com.sms.audit");
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 500;

    private final AuditLogRepository auditLogRepository;

    public AuditServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditAction action, AuditStatus status, String resourceType, String resourceId, String details) {
        ActorInfo actor = resolveCurrentActor();
        String ipAddress = resolveClientIp();
        persistAndLog(
                actor.actorId(),
                actor.actorEmail(),
                actor.actorRole(),
                action,
                status,
                resourceType,
                resourceId,
                details,
                ipAddress
        );
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurityEvent(
            Long actorId,
            String actorEmail,
            String actorRole,
            AuditAction action,
            AuditStatus status,
            String resourceType,
            String resourceId,
            String details,
            String ipAddress
    ) {
        String effectiveIp = (ipAddress != null && !ipAddress.isBlank()) ? ipAddress.trim() : resolveClientIp();
        persistAndLog(actorId, actorEmail, actorRole, action, status, resourceType, resourceId, details, effectiveIp);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> findRecent(AuditAction action, AuditStatus status, String search, int limit) {
        int effectiveLimit = limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return auditLogRepository.searchAuditLogs(
                action,
                status,
                null,
                normalizedSearch,
                PageRequest.of(0, effectiveLimit)
        ).getContent();
    }

    private void persistAndLog(
            Long actorId,
            String actorEmail,
            String actorRole,
            AuditAction action,
            AuditStatus status,
            String resourceType,
            String resourceId,
            String details,
            String ipAddress
    ) {
        Objects.requireNonNull(action, "action must not be null");
        Objects.requireNonNull(status, "status must not be null");

        String requestId = trimToNull(MDC.get(RequestLoggingFilter.MDC_REQUEST_ID));

        AuditLog entry = new AuditLog();
        entry.setActorId(actorId);
        entry.setActorEmail(truncate(trimToNull(actorEmail), 254));
        entry.setActorRole(truncate(trimToNull(actorRole), 50));
        entry.setAction(action);
        entry.setStatus(status);
        entry.setResourceType(truncate(trimToNull(resourceType), 64));
        entry.setResourceId(truncate(trimToNull(resourceId), 64));
        entry.setDetails(trimToNull(details));
        entry.setIpAddress(truncate(trimToNull(ipAddress), 64));
        entry.setRequestId(truncate(requestId, 64));

        auditLogRepository.save(entry);

        if (status == AuditStatus.FAILURE || status == AuditStatus.DENIED) {
            AUDIT_LOG.warn(
                    "AUDIT action={} status={} actorId={} actorEmail={} actorRole={} resourceType={} resourceId={} ip={} requestId={} details={}",
                    action,
                    status,
                    actorId,
                    safeLogValue(entry.getActorEmail()),
                    safeLogValue(entry.getActorRole()),
                    safeLogValue(entry.getResourceType()),
                    safeLogValue(entry.getResourceId()),
                    safeLogValue(entry.getIpAddress()),
                    safeLogValue(entry.getRequestId()),
                    safeLogValue(entry.getDetails())
            );
        } else {
            AUDIT_LOG.info(
                    "AUDIT action={} status={} actorId={} actorEmail={} actorRole={} resourceType={} resourceId={} ip={} requestId={} details={}",
                    action,
                    status,
                    actorId,
                    safeLogValue(entry.getActorEmail()),
                    safeLogValue(entry.getActorRole()),
                    safeLogValue(entry.getResourceType()),
                    safeLogValue(entry.getResourceId()),
                    safeLogValue(entry.getIpAddress()),
                    safeLogValue(entry.getRequestId()),
                    safeLogValue(entry.getDetails())
            );
        }
    }

    private ActorInfo resolveCurrentActor() {
        Long actorId = parseLong(MDC.get("userId"));
        if (actorId == null) {
            actorId = parseLong(MDC.get("actorId"));
        }
        String actorEmail = trimToNull(MDC.get("userEmail"));
        String actorRole = trimToNull(MDC.get("userRole"));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            Object principal = authentication.getPrincipal();

            if (principal instanceof User user) {
                if (actorId == null) {
                    actorId = user.getId();
                }
                if (actorEmail == null) {
                    actorEmail = trimToNull(user.getEmail());
                }
                if (actorRole == null) {
                    if (user.getRole() != null && user.getRole().getName() != null) {
                        actorRole = user.getRole().getName().name();
                    } else if (user.getUserType() != null) {
                        actorRole = user.getUserType().toRoleName().name();
                    }
                }
            } else if (principal instanceof UserDetails userDetails) {
                if (actorId == null) {
                    actorId = extractLongProperty(principal, "getId");
                }
                if (actorEmail == null) {
                    actorEmail = trimToNull(extractStringProperty(principal, "getEmail"));
                }
                if (actorEmail == null) {
                    actorEmail = trimToNull(userDetails.getUsername());
                }
            } else {
                if (actorId == null) {
                    actorId = extractLongProperty(principal, "getId");
                }
                if (actorEmail == null) {
                    String name = trimToNull(authentication.getName());
                    if (name != null && !"anonymousUser".equalsIgnoreCase(name)) {
                        actorEmail = name;
                    }
                }
            }

            if (actorRole == null && authentication.getAuthorities() != null) {
                String authorities = authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(a -> a != null && !a.isBlank())
                        .collect(Collectors.joining(","));
                actorRole = trimToNull(authorities);
            }
        }

        return new ActorInfo(actorId, actorEmail, actorRole);
    }

    private String resolveClientIp() {
        String mdcIp = trimToNull(MDC.get(RequestLoggingFilter.MDC_CLIENT_IP));
        if (mdcIp != null) {
            return mdcIp;
        }
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            if (request != null) {
                return RequestLoggingFilter.extractClientIp(request);
            }
        }
        return null;
    }

    private static Long extractLongProperty(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            Object val = method.invoke(target);
            if (val instanceof Number num) {
                return num.longValue();
            }
            if (val instanceof String str) {
                return parseLong(str);
            }
        } catch (ReflectiveOperationException ignored) {
            // Principal type may not expose this getter
        }
        return null;
    }

    private static String extractStringProperty(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            Object val = method.invoke(target);
            return val != null ? String.valueOf(val) : null;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static String safeLogValue(String value) {
        if (value == null) {
            return "-";
        }
        return value.replace('\r', ' ').replace('\n', ' ');
    }

    private record ActorInfo(Long actorId, String actorEmail, String actorRole) {
    }
}
