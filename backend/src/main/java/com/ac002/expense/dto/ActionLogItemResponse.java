package com.ac002.expense.dto;

import java.time.OffsetDateTime;

public record ActionLogItemResponse(
        Long id,
        String actionType,
        String actor,
        String actionComment,
        Object payload,
        OffsetDateTime createdAt
) {}
