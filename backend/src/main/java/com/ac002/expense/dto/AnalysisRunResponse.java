package com.ac002.expense.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record AnalysisRunResponse(Long analysisRunId, Long claimId, String analysisType, String triggeredBy, OffsetDateTime triggeredAt, Map<String, Object> rawResult, Integer suggestionCount, List<FieldSuggestionResponse> fieldSuggestions) {}
