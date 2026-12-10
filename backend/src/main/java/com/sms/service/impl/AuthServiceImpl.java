package com.sms.service.impl;

import com.sms.audit.AuditService;
import com.sms.domain.entity.Role;
import com.sms.domain.entity.Staff;
import com.sms.domain.entity.Student;
import com.sms.domain.entity.User;
import com.sms.domain.enums.AuditAction;
import com.sms.domain.enums.AuditStatus;
import com.sms.domain.enums.UserType;
import com.sms.dto.request.LoginRequest;
import com.sms.dto.request.ProfileUpdateRequest;
import com.sms.dto.response.AuthResponse;
import com.sms.dto.response.MeResponse;
import com.sms.dto.response.ProfileUpdateResponse;
import com.sms.exception.BadRequestException;
import com.sms.exception.UnauthorizedException;
import com.sms.mapper.EntityMapper;
import com.sms.repository.StaffRepository;
import com.sms.repository.StudentRepository;
import com.sms.repository.UserRepository;
import com.sms.security.CustomUserDetails;
import com.sms.security.JwtService;
import com.sms.service.AuthService;
import java.time.LocalDateTime;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private static final String RESOURCE_USER = "USER";

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EntityMapper entityMapper;
    private final AuditService auditService;

    public AuthServiceImpl(
            UserRepository userRepository,
            StaffRepository staffRepository,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EntityMapper entityMapper,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.staffRepository = staffRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.entityMapper = entityMapper;
        this.auditService = auditService;
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new BadRequestException("Email and password are required.");
        }

        String normalizedEmail = request.email().trim();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);

        if (user == null) {
            auditService.recordSecurityEvent(
                    null,
                    normalizedEmail,
                    null,
                    AuditAction.LOGIN_FAILURE,
                    AuditStatus.FAILURE,
                    RESOURCE_USER,
                    null,
                    "Invalid email or password",
                    null
            );
            throw new UnauthorizedException("Invalid email or password.");
        }

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPassword())) {
            String reason = !user.isActive() ? "Account is inactive" : "Invalid password";
            auditService.recordSecurityEvent(
                    user.getId(),
                    user.getEmail(),
                    resolveRoleName(user),
                    AuditAction.LOGIN_FAILURE,
                    AuditStatus.FAILURE,
                    RESOURCE_USER,
                    String.valueOf(user.getId()),
                    reason,
                    null
            );
            throw new UnauthorizedException("Invalid email or password.");
        }

        user.setLastLogin(LocalDateTime.now());
        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser);

        auditService.recordSecurityEvent(
                savedUser.getId(),
                savedUser.getEmail(),
                resolveRoleName(savedUser),
                AuditAction.LOGIN_SUCCESS,
                AuditStatus.SUCCESS,
                RESOURCE_USER,
                String.valueOf(savedUser.getId()),
                "User logged in",
                null
        );

        return new AuthResponse(token, entityMapper.toUserDto(savedUser));
    }

    @Override
    public void logout(Authentication authentication) {
        User user = resolveCurrentUser(authentication);
        user.setTokenVersion(user.getTokenVersion() + 1);
        User savedUser = userRepository.save(user);

        auditService.recordSecurityEvent(
                savedUser.getId(),
                savedUser.getEmail(),
                resolveRoleName(savedUser),
                AuditAction.LOGOUT,
                AuditStatus.SUCCESS,
                RESOURCE_USER,
                String.valueOf(savedUser.getId()),
                "User logged out",
                null
        );
    }

    @Override
    @Transactional(readOnly = true)
    public MeResponse getMe(Authentication authentication) {
        User user = resolveCurrentUser(authentication);
        UserType userType = user.getUserType();

        Staff staff = userType == UserType.STAFF
                ? staffRepository.findByAdminId(user.getId()).orElse(null)
                : null;
        Student student = userType == UserType.STUDENT
                ? studentRepository.findByAdminId(user.getId()).orElse(null)
                : null;

        return entityMapper.toMeResponse(user, staff, student);
    }

    @Override
    public ProfileUpdateResponse updateProfile(Authentication authentication, ProfileUpdateRequest request) {
        User user = resolveCurrentUser(authentication);

        if (request != null) {
            if (!isBlank(request.firstName())) {
                user.setFirstName(request.firstName().trim());
            }
            if (!isBlank(request.lastName())) {
                user.setLastName(request.lastName().trim());
            }
            if (!isBlank(request.password())) {
                user.setPassword(passwordEncoder.encode(request.password()));
                user.setTokenVersion(user.getTokenVersion() + 1);
            }
        }

        User savedUser = userRepository.save(user);

        if (request != null && request.address() != null) {
            String trimmedAddress = request.address().trim();
            if (savedUser.getUserType() == UserType.STAFF) {
                Staff staff = staffRepository.findByAdminId(savedUser.getId())
                        .orElseGet(() -> new Staff(savedUser, ""));
                staff.setAddress(trimmedAddress);
                staffRepository.save(staff);
            } else if (savedUser.getUserType() == UserType.STUDENT) {
                studentRepository.findByAdminId(savedUser.getId()).ifPresent(student -> {
                    student.setAddress(trimmedAddress);
                    studentRepository.save(student);
                });
            }
        }

        String newToken = jwtService.generateToken(savedUser);

        auditService.recordSecurityEvent(
                savedUser.getId(),
                savedUser.getEmail(),
                resolveRoleName(savedUser),
                AuditAction.PROFILE_UPDATE,
                AuditStatus.SUCCESS,
                RESOURCE_USER,
                String.valueOf(savedUser.getId()),
                "Profile updated",
                null
        );

        return new ProfileUpdateResponse("Profile updated.", newToken, entityMapper.toUserDto(savedUser));
    }

    private User resolveCurrentUser(Authentication authentication) {
        Authentication effectiveAuth = authentication != null
                ? authentication
                : SecurityContextHolder.getContext().getAuthentication();

        if (effectiveAuth == null
                || !effectiveAuth.isAuthenticated()
                || effectiveAuth instanceof AnonymousAuthenticationToken) {
            throw new UnauthorizedException("Authentication required.");
        }

        Object principal = effectiveAuth.getPrincipal();
        User user;
        if (principal instanceof CustomUserDetails details) {
            user = userRepository.findById(details.getUserId()).orElse(null);
        } else if (principal instanceof User principalUser) {
            user = userRepository.findById(principalUser.getId()).orElse(null);
        } else {
            user = userRepository.findByEmailIgnoreCase(effectiveAuth.getName()).orElse(null);
        }

        if (user == null || !user.isActive()) {
            throw new UnauthorizedException("Authentication required.");
        }
        return user;
    }

    private static String resolveRoleName(User user) {
        Role role = user.getRole();
        if (role != null && role.getName() != null) {
            return role.getName().name();
        }
        if (user.getUserType() != null) {
            return user.getUserType().toRoleName().name();
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
