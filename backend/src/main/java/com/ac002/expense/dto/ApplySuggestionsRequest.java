package com.ac002.expense.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record ApplySuggestionsRequest(Long expectedVersion, @NotBlank String applyMode, List<String> acceptedFieldKeys) {}
