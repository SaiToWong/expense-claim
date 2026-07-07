package com.ac002.expense.security;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public enum UserRole {
    APPLICANT,
    APPROVER,
    ACCOUNTS;

    public String authority() {
        return "ROLE_" + name();
    }

    public static UserRole parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Role must not be blank");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }
        return UserRole.valueOf(normalized);
    }

    public static Set<UserRole> parseAll(String rawRoles) {
        if (rawRoles == null || rawRoles.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(rawRoles.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(UserRole::parse)
                .collect(Collectors.toUnmodifiableSet());
    }
}
