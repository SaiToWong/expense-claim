package com.ac002.expense.dto;

public record VoucherLineInput(
        String accountCode,
        String costCenter,
        String taxCode,
        String description,
        Object amount
) {}
