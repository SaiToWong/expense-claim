package com.ac002.expense.dto;

import java.time.OffsetDateTime;
import java.util.Map;

public record ApproveClaimResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        OffsetDateTime approvedAt,
        Map<String, Object> approvedSnapshot
) {}
