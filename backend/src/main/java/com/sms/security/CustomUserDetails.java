package com.sms.security;

import com.sms.domain.entity.Permission;
import com.sms.domain.entity.Role;
import com.sms.domain.entity.User;
import com.sms.domain.enums.UserType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class CustomUserDetails implements UserDetails {

    private static final int PASSWORD_PREFIX_LENGTH = 12;

    private final Long userId;
    private final String email;
    private final String password;
    private final UserType userType;
    private final String roleName;
    private final int tokenVersion;
    private final String passwordHashPrefix;
    private final boolean active;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        Objects.requireNonNull(user, "user must not be null");
        this.userId = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.userType = user.getUserType();
        this.roleName = resolveRoleName(user);
        this.tokenVersion = user.getTokenVersion();
        this.passwordHashPrefix = extractPasswordPrefix(user.getPassword());
        this.active = user.isActive();
        this.authorities = buildAuthorities(this.roleName, user.getRole());
    }

    public static String extractPasswordPrefix(String encodedPassword) {
        if (encodedPassword == null) {
            return "";
        }
        return encodedPassword.substring(0, Math.min(PASSWORD_PREFIX_LENGTH, encodedPassword.length()));
    }

    private static String resolveRoleName(User user) {
        Role role = user.getRole();
        if (role != null && role.getName() != null) {
            return role.getName().name();
        }
        if (user.getUserType() != null) {
            return user.getUserType().toRoleName().name();
        }
        return "";
    }

    private static List<GrantedAuthority> buildAuthorities(String roleName, Role role) {
        List<GrantedAuthority> granted = new ArrayList<>();
        if (roleName != null && !roleName.isBlank()) {
            granted.add(new SimpleGrantedAuthority(roleName));
        }
        if (role != null && role.getPermissions() != null) {
            for (Permission permission : role.getPermissions()) {
                if (permission != null && permission.getName() != null) {
                    granted.add(new SimpleGrantedAuthority(permission.getName().getAuthority()));
                }
            }
        }
        return List.copyOf(granted);
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public UserType getUserType() {
        return userType;
    }

    public String getRoleName() {
        return roleName;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public String getPasswordHashPrefix() {
        return passwordHashPrefix;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
