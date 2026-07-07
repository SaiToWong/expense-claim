package com.ac002.expense.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record SaveDraftRequest(Long expectedVersion, @NotNull Map<String, Object> draft) {}
