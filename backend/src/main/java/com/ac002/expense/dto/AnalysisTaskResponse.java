package com.ac002.expense.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record AnalysisTaskResponse(Long taskId, Long claimId, String requestId, List<Long> attachmentIds, String status, String triggeredBy, OffsetDateTime acceptedAt, OffsetDateTime startedAt, OffsetDateTime finishedAt, Long analysisRunId, Map<String, Object> resultSummary, String errorMessage) {}
