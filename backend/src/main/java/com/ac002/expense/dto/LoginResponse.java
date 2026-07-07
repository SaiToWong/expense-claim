package com.ac002.expense.dto;

public record LoginResponse(
        String token,
        String username,
        String role,
        String displayName
) {}
