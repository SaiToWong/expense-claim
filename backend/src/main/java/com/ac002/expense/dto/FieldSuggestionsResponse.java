package com.ac002.expense.dto;

import java.util.List;

public record FieldSuggestionsResponse(Long claimId, Long analysisRunId, Integer suggestionCount, List<FieldSuggestionResponse> fieldSuggestions) {}
