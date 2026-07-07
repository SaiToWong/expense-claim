package com.ac002.expense.dto;

import java.time.OffsetDateTime;

public record CompleteClaimResponse(Long claimId, String claimNo, String status, Long version, OffsetDateTime completedAt) {}
