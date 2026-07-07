package com.ac002.expense.dto;

import java.util.Map;

public record SaveDraftResponse(Long claimId, String claimNo, String status, Long version, Map<String, Object> draft, ValidationSummary validationSummary) {}
