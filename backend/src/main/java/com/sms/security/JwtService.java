package com.sms.security;

import com.sms.domain.entity.Permission;
import com.sms.domain.entity.Role;
import com.sms.domain.entity.User;
import com.sms.domain.enums.UserType;
import com.sms.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:604800000}") long expirationMs) {
        this.signingKey = buildSigningKey(secret);
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User must not be null");
        }
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);

        UserType userType = user.getUserType();
        String userTypeCode = userType != null ? userType.getCode() : "";
        String roleLabel = userType != null ? userType.getLabel() : "";
        List<String> permissions = extractPermissionNames(user.getRole());

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("ut", userTypeCode)
                .claim("role", roleLabel)
                .claim("perms", permissions)
                .claim("pv", CustomUserDetails.extractPasswordPrefix(user.getPassword()))
                .claim("tv", user.getTokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Missing authentication token");
        }
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            throw new UnauthorizedException("TOKEN_EXPIRED", "Authentication token has expired");
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("INVALID_TOKEN", "Invalid authentication token");
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private static List<String> extractPermissionNames(Role role) {
        if (role == null || role.getPermissions() == null) {
            return Collections.emptyList();
        }
        return role.getPermissions().stream()
                .map(Permission::getName)
                .filter(name -> name != null)
                .map(Enum::name)
                .sorted()
                .toList();
    }

    private static SecretKey buildSigningKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("app.jwt.secret must not be blank");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (RuntimeException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            byte[] utf8Bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (utf8Bytes.length >= 32) {
                keyBytes = utf8Bytes;
            }
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
