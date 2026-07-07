package com.ac002.expense.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.stream.Collectors;

public class UserContextAuthentication extends AbstractAuthenticationToken {
    private final UserContext userContext;

    public UserContextAuthentication(UserContext userContext) {
        super(userContext.roles().stream()
                .map(UserRole::authority)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet()));
        this.userContext = userContext;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public UserContext getPrincipal() {
        return userContext;
    }

    public UserContext userContext() {
        return userContext;
    }
}
