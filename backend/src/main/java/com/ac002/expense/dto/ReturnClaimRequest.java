package com.ac002.expense.dto;

import jakarta.validation.constraints.NotBlank;

public record ReturnClaimRequest(Long expectedVersion, @NotBlank String reason) {}
