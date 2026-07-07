package com.ac002.expense.dto;

import java.time.OffsetDateTime;

public record ClaimQueueItemResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        String applicantName,
        String payeeName,
        String currency,
        Object amount,
        String purpose,
        OffsetDateTime submittedAt,
        OffsetDateTime approvedAt,
        OffsetDateTime updatedAt
) {}
