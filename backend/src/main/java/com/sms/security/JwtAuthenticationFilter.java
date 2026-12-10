package com.sms.security;

import com.sms.domain.entity.User;
import com.sms.exception.UnauthorizedException;
import com.sms.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        boolean mdcPopulated = false;

        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                mdcPopulated = authenticateToken(token, request);
            }
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            if (mdcPopulated) {
                MDC.remove("userId");
                MDC.remove("userEmail");
                MDC.remove("userRole");
            }
        }
    }

    private boolean authenticateToken(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtService.parseAndValidate(token);
            Long userId = extractLongClaim(claims, "uid");
            String passwordPrefix = claims.get("pv", String.class);
            Integer tokenVersion = extractIntClaim(claims, "tv");

            if (userId == null || passwordPrefix == null || tokenVersion == null) {
                SecurityContextHolder.clearContext();
                log.debug("JWT missing required identity claims");
                return false;
            }

            User user = userRepository.findById(userId).orElse(null);
            if (user == null || !user.isActive()) {
                SecurityContextHolder.clearContext();
                log.debug("JWT rejected: user {} not found or inactive", userId);
                return false;
            }

            String currentPrefix = CustomUserDetails.extractPasswordPrefix(user.getPassword());
            if (!Objects.equals(passwordPrefix, currentPrefix)) {
                SecurityContextHolder.clearContext();
                log.debug("JWT rejected: password prefix mismatch for user {}", userId);
                return false;
            }

            if (tokenVersion != user.getTokenVersion()) {
                SecurityContextHolder.clearContext();
                log.debug("JWT rejected: token version mismatch for user {}", userId);
                return false;
            }

            CustomUserDetails userDetails = new CustomUserDetails(user);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            MDC.put("userId", String.valueOf(userDetails.getUserId()));
            MDC.put("userEmail", userDetails.getEmail());
            MDC.put("userRole", userDetails.getRoleName());
            return true;
        } catch (UnauthorizedException ex) {
            SecurityContextHolder.clearContext();
            log.debug("JWT validation failed: {}", ex.getMessage());
            return false;
        } catch (RuntimeException ex) {
            SecurityContextHolder.clearContext();
            log.warn("Unexpected error during JWT authentication: {}", ex.getMessage());
            return false;
        }
    }

    private static Long extractLongClaim(Claims claims, String name) {
        Object value = claims.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private static Integer extractIntClaim(Claims claims, String name) {
        Object value = claims.get(name);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return null;
    }
}
