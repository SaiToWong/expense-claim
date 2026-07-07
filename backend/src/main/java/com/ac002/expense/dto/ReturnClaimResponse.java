package com.ac002.expense.dto;

public record ReturnClaimResponse(Long claimId, String claimNo, String status, Long version, String returnComment) {}
