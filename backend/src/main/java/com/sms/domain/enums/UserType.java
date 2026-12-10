package com.sms.domain.enums;

import java.util.Arrays;

public enum UserType {
    HOD("1", "HOD"),
    STAFF("2", "Staff"),
    STUDENT("3", "Student");

    private final String code;
    private final String label;

    UserType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public RoleName toRoleName() {
        return switch (this) {
            case HOD -> RoleName.ROLE_HOD;
            case STAFF -> RoleName.ROLE_STAFF;
            case STUDENT -> RoleName.ROLE_STUDENT;
        };
    }

    public static UserType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("UserType code cannot be null or blank");
        }
        String trimmed = code.trim();
        return Arrays.stream(values())
                .filter(type -> type.code.equals(trimmed) || type.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown UserType code: " + code));
    }
}
