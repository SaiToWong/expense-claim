package com.ac002.expense.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Resolves the authenticated {@link UserContext} from Spring Security's {@link SecurityContextHolder}.
 */
@Component
public class UserContextProvider {

    public Optional<UserContext> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        if (authentication instanceof UserContextAuthentication userAuth) {
            return Optional.of(userAuth.userContext());
        }
        if (authentication.getPrincipal() instanceof UserContext userContext) {
            return Optional.of(userContext);
        }
        return Optional.empty();
    }

    public UserContext requireCurrentUser() {
        return currentUser().orElseThrow(() -> new AccessDeniedException("Authentication required"));
    }
}
