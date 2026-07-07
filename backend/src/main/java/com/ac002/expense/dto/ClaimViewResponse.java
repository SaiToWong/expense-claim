package com.ac002.expense.dto;

import java.util.List;
import java.util.Map;

public record ClaimViewResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        Map<String, Object> draft,
        String returnComment,
        ValidationSummary validationSummary,
        WorkflowPermissionsResponse permissions,
        List<ActionLogItemResponse> actionHistory
) {}
