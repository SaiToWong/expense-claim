package com.ac002.expense.security;

import org.springframework.security.access.AccessDeniedException;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable authenticated user identity passed from controllers into services and audit logs.
 */
public record UserContext(String userId, String displayName, Set<UserRole> roles) {

    public UserContext {
        Objects.requireNonNull(userId, "userId must not be null");
        if (userId.isBlank()) {
            throw new IllegalArgumentException("userId must not be blank");
        }
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("At least one role is required");
        }
        if (displayName == null || displayName.isBlank()) {
            displayName = userId;
        }
    }

    public boolean hasRole(UserRole role) {
        return roles.contains(role);
    }

    public void requireRole(UserRole role) {
        if (!hasRole(role)) {
            throw new AccessDeniedException("Role " + role + " is required for this operation");
        }
    }

    public void requireAnyRole(UserRole... requiredRoles) {
        if (requiredRoles == null || requiredRoles.length == 0) {
            throw new IllegalArgumentException("At least one required role must be specified");
        }
        for (UserRole role : requiredRoles) {
            if (hasRole(role)) {
                return;
            }
        }
        throw new AccessDeniedException(
                "One of roles " + EnumSet.copyOf(Set.of(requiredRoles)) + " is required for this operation");
    }

    /** Stable actor id for audit trails and entity attribution. */
    public String actorId() {
        return userId;
    }
}
