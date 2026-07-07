package com.ac002.expense.dto;

import java.util.Map;

public record SaveVoucherResponse(
        Long claimId,
        String claimNo,
        String status,
        Long version,
        Map<String, Object> voucher,
        ValidationSummary validationSummary
) {}
