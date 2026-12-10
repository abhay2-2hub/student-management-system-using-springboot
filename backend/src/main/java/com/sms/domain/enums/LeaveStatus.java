package com.sms.domain.enums;

import java.util.Arrays;

public enum LeaveStatus {
    PENDING(0),
    APPROVED(1),
    REJECTED(2);

    private final int code;

    LeaveStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static LeaveStatus fromCode(int code) {
        return Arrays.stream(values())
                .filter(status -> status.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown LeaveStatus code: " + code));
    }
}
