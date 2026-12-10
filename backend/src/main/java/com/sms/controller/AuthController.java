package com.sms.controller;

import com.sms.dto.request.LoginRequest;
import com.sms.dto.request.ProfileUpdateRequest;
import com.sms.dto.response.AuthResponse;
import com.sms.dto.response.MeResponse;
import com.sms.dto.response.ProfileUpdateResponse;
import com.sms.service.AuthService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody(required = false) LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(Authentication authentication) {
        authService.logout(authentication);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('PERM_PROFILE_SELF')")
    public ResponseEntity<MeResponse> getMe(Authentication authentication) {
        return ResponseEntity.ok(authService.getMe(authentication));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAuthority('PERM_PROFILE_SELF')")
    public ResponseEntity<ProfileUpdateResponse> updateProfile(
            Authentication authentication,
            @RequestBody(required = false) ProfileUpdateRequest request) {
        return ResponseEntity.ok(authService.updateProfile(authentication, request));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "framework", "Spring Boot"
        ));
    }
}
