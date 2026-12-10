package com.sms.service;

import com.sms.dto.request.LoginRequest;
import com.sms.dto.request.ProfileUpdateRequest;
import com.sms.dto.response.AuthResponse;
import com.sms.dto.response.MeResponse;
import com.sms.dto.response.ProfileUpdateResponse;
import org.springframework.security.core.Authentication;

/**
 * Service contract for authentication and self-profile operations.
 */
public interface AuthService {

    AuthResponse login(LoginRequest request);

    void logout(Authentication authentication);

    MeResponse getMe(Authentication authentication);

    ProfileUpdateResponse updateProfile(Authentication authentication, ProfileUpdateRequest request);
}
