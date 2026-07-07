package com.ac002.expense.dto;

import java.time.OffsetDateTime;

public record SubmitClaimResponse(Long claimId, String claimNo, String status, Long version, Long submittedSnapshotId, OffsetDateTime submittedAt, ValidationSummary validationSummary) {}
