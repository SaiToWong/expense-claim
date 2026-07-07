package com.ac002.expense.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record ApproverClaimDetailResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        Map<String, Object> submittedSnapshot,
        String returnComment,
        OffsetDateTime submittedAt,
        OffsetDateTime approvedAt,
        ValidationSummary snapshotValidation,
        WorkflowPermissionsResponse permissions,
        List<ActionLogItemResponse> actionHistory
) {}
