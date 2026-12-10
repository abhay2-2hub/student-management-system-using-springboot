package com.sms.audit;

import com.sms.domain.enums.AuditStatus;
import com.sms.exception.ForbiddenOperationException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.Principal;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

@Aspect
@Component
public class AuditLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditLoggingAspect.class);
    private static final String REDACTED = "[REDACTED]";
    private static final int MAX_DEPTH = 3;
    private static final int MAX_COLLECTION_ITEMS = 20;
    private static final int MAX_STRING_LENGTH = 500;

    private final AuditService auditService;

    public AuditLoggingAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @Around("@annotation(audited)")
    public Object aroundAudited(ProceedingJoinPoint joinPoint, Audited audited) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.toShortString();
        String resourceType = resolveResourceType(joinPoint, signature, audited);
        Object[] args = joinPoint.getArgs();
        String initialResourceId = extractResourceIdFromArgs(signature, args);

        long startNanos = System.nanoTime();
        log.info("Audit entry method={} action={} resourceType={}", methodName, audited.action(), resourceType);

        try {
            Object result = joinPoint.proceed();
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            String resolvedResourceId = extractResourceIdFromResult(result);
            if (resolvedResourceId == null) {
                resolvedResourceId = initialResourceId;
            }
            String details = "method=" + methodName + ", durationMs=" + durationMs;
            log.info(
                    "Audit success method={} action={} resourceType={} resourceId={} durationMs={}",
                    methodName,
                    audited.action(),
                    resourceType,
                    resolvedResourceId,
                    durationMs
            );
            safeRecord(audited, AuditStatus.SUCCESS, resourceType, resolvedResourceId, details);
            return result;
        } catch (Throwable ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            AuditStatus failureStatus = (ex instanceof AccessDeniedException || ex instanceof ForbiddenOperationException)
                    ? AuditStatus.DENIED
                    : AuditStatus.FAILURE;
            String errorMessage = ex.getMessage() != null ? ex.getMessage() : "";
            String details = "method=" + methodName
                    + ", durationMs=" + durationMs
                    + ", error=" + ex.getClass().getSimpleName()
                    + (errorMessage.isBlank() ? "" : ": " + errorMessage);

            log.warn(
                    "Audit failure method={} action={} status={} resourceType={} resourceId={} durationMs={} error={}",
                    methodName,
                    audited.action(),
                    failureStatus,
                    resourceType,
                    initialResourceId,
                    durationMs,
                    ex.getClass().getSimpleName()
            );
            safeRecord(audited, failureStatus, resourceType, initialResourceId, details);
            throw ex;
        }
    }

    @Around("execution(* com.sms.controller..*(..))")
    public Object traceControllerCall(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!log.isDebugEnabled()) {
            return joinPoint.proceed();
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.toShortString();
        String formattedArgs = formatArguments(signature.getParameterNames(), joinPoint.getArgs());
        long startNanos = System.nanoTime();

        log.debug("Controller -> {} args={}", methodName, formattedArgs);
        try {
            Object result = joinPoint.proceed();
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.debug("Controller <- {} ({} ms)", methodName, durationMs);
            return result;
        } catch (Throwable ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            log.debug("Controller !! {} ({} ms) threw {}: {}", methodName, durationMs, ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }

    private void safeRecord(
            Audited audited,
            AuditStatus status,
            String resourceType,
            String resourceId,
            String details
    ) {
        try {
            auditService.record(audited.action(), status, resourceType, resourceId, details);
        } catch (Exception auditEx) {
            log.error(
                    "Failed to persist audit record for action={} status={} resourceType={}",
                    audited.action(),
                    status,
                    resourceType,
                    auditEx
            );
        }
    }

    private static String resolveResourceType(ProceedingJoinPoint joinPoint, MethodSignature signature, Audited audited) {
        if (audited.resourceType() != null && !audited.resourceType().isBlank()) {
            return audited.resourceType().trim();
        }
        Class<?> targetClass = joinPoint.getTarget() != null
                ? joinPoint.getTarget().getClass()
                : signature.getDeclaringType();
        return targetClass != null ? targetClass.getSimpleName() : "";
    }

    private static String extractResourceIdFromArgs(MethodSignature signature, Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        String[] paramNames = signature.getParameterNames();
        for (int i = 0; i < args.length; i++) {
            String paramName = (paramNames != null && i < paramNames.length) ? paramNames[i] : null;
            Object arg = args[i];
            if (arg == null || paramName == null) {
                continue;
            }
            if ("id".equalsIgnoreCase(paramName) || paramName.endsWith("Id")) {
                if (arg instanceof Number || arg instanceof String || arg instanceof UUID) {
                    return String.valueOf(arg);
                }
            }
        }
        return null;
    }

    private static String extractResourceIdFromResult(Object result) {
        if (result == null) {
            return null;
        }
        Object target = result;
        if (target instanceof ResponseEntity<?> responseEntity) {
            target = responseEntity.getBody();
            if (target == null) {
                return null;
            }
        }
        if (target instanceof Number || target instanceof UUID) {
            return String.valueOf(target);
        }
        if (target instanceof Map<?, ?> map && map.get("id") != null) {
            return String.valueOf(map.get("id"));
        }
        try {
            Method getId = target.getClass().getMethod("getId");
            Object id = getId.invoke(target);
            if (id != null) {
                return String.valueOf(id);
            }
        } catch (ReflectiveOperationException ignored) {
            // Try record-style id() accessor next
        }
        try {
            Method idAccessor = target.getClass().getMethod("id");
            Object id = idAccessor.invoke(target);
            if (id != null) {
                return String.valueOf(id);
            }
        } catch (ReflectiveOperationException ignored) {
            // No id accessor available
        }
        return null;
    }

    static String formatArguments(String[] paramNames, Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            String name = (paramNames != null && i < paramNames.length) ? paramNames[i] : ("arg" + i);
            sb.append(name).append("=");
            if (isSensitiveFieldName(name)) {
                sb.append(REDACTED);
            } else {
                sb.append(redactValue(args[i], 0, visited));
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private static String redactValue(Object value, int depth, Set<Object> visited) {
        if (value == null) {
            return "null";
        }
        if (value instanceof CharSequence str) {
            return truncate(str.toString(), MAX_STRING_LENGTH);
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof Character
                || value instanceof Enum<?> || value instanceof UUID || value instanceof Temporal) {
            return String.valueOf(value);
        }
        if (value instanceof MultipartFile file) {
            return "MultipartFile(name=" + file.getOriginalFilename() + ", size=" + file.getSize() + ")";
        }
        if (value instanceof ServletRequest || value instanceof ServletResponse
                || value instanceof InputStream || value instanceof OutputStream
                || value instanceof BindingResult || value instanceof Authentication
                || value instanceof Principal) {
            return "<" + value.getClass().getSimpleName() + ">";
        }
        if (depth >= MAX_DEPTH) {
            return "<" + value.getClass().getSimpleName() + ">";
        }
        if (!visited.add(value)) {
            return "<circular:" + value.getClass().getSimpleName() + ">";
        }

        try {
            if (value instanceof Map<?, ?> map) {
                StringBuilder sb = new StringBuilder("{");
                int count = 0;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (count >= MAX_COLLECTION_ITEMS) {
                        sb.append(", ...");
                        break;
                    }
                    if (count > 0) {
                        sb.append(", ");
                    }
                    String keyStr = String.valueOf(entry.getKey());
                    sb.append(keyStr).append("=");
                    if (isSensitiveFieldName(keyStr)) {
                        sb.append(REDACTED);
                    } else {
                        sb.append(redactValue(entry.getValue(), depth + 1, visited));
                    }
                    count++;
                }
                sb.append("}");
                return sb.toString();
            }

            if (value instanceof Collection<?> collection) {
                StringBuilder sb = new StringBuilder("[");
                int count = 0;
                for (Object item : collection) {
                    if (count >= MAX_COLLECTION_ITEMS) {
                        sb.append(", ...");
                        break;
                    }
                    if (count > 0) {
                        sb.append(", ");
                    }
                    sb.append(redactValue(item, depth + 1, visited));
                    count++;
                }
                sb.append("]");
                return sb.toString();
            }

            if (value.getClass().isArray()) {
                int len = Array.getLength(value);
                StringBuilder sb = new StringBuilder("[");
                int limit = Math.min(len, MAX_COLLECTION_ITEMS);
                for (int i = 0; i < limit; i++) {
                    if (i > 0) {
                        sb.append(", ");
                    }
                    sb.append(redactValue(Array.get(value, i), depth + 1, visited));
                }
                if (len > MAX_COLLECTION_ITEMS) {
                    sb.append(", ...");
                }
                sb.append("]");
                return sb.toString();
            }

            if (value.getClass().getPackageName().startsWith("com.sms")) {
                return formatObjectFields(value, depth, visited);
            }

            return "<" + value.getClass().getSimpleName() + ">";
        } finally {
            visited.remove(value);
        }
    }

    private static String formatObjectFields(Object target, int depth, Set<Object> visited) {
        Class<?> clazz = target.getClass();
        List<Field> fields = new ArrayList<>();
        while (clazz != null && clazz != Object.class) {
            Collections.addAll(fields, clazz.getDeclaredFields());
            clazz = clazz.getSuperclass();
        }

        StringBuilder sb = new StringBuilder(target.getClass().getSimpleName()).append("{");
        boolean first = true;
        for (Field field : fields) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            if (!first) {
                sb.append(", ");
            }
            first = false;
            String fieldName = field.getName();
            sb.append(fieldName).append("=");
            if (isSensitiveFieldName(fieldName)) {
                sb.append(REDACTED);
                continue;
            }
            try {
                field.setAccessible(true);
                Object fieldValue = field.get(target);
                sb.append(redactValue(fieldValue, depth + 1, visited));
            } catch (Exception ex) {
                sb.append("<inaccessible>");
            }
        }
        sb.append("}");
        return sb.toString();
    }

    static boolean isSensitiveFieldName(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("password") || lower.contains("token");
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "...";
    }
}
