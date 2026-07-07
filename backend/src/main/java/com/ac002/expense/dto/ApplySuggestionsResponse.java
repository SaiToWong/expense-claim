package com.ac002.expense.dto;

import java.util.List;
import java.util.Map;

public record ApplySuggestionsResponse(Map<String, Object> draft, Long nextVersion, List<Map<String, Object>> applied, List<Map<String, Object>> skipped) {}
