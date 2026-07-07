package com.ac002.expense.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record AccountsClaimDetailResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        Map<String, Object> approvedSnapshot,
        Map<String, Object> voucher,
        OffsetDateTime approvedAt,
        OffsetDateTime completedAt,
        ValidationSummary voucherValidation,
        WorkflowPermissionsResponse permissions,
        List<ActionLogItemResponse> actionHistory
) {}
