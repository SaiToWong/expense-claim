package com.ac002.expense.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record FieldSuggestionResponse(Long suggestionId, Long claimId, Long analysisRunId, String fieldKey, Object suggestedValue, String sourceSnippet, BigDecimal confidence, Long sourceAttachmentId, Integer sourcePage, String createdBy, OffsetDateTime createdAt) {}
