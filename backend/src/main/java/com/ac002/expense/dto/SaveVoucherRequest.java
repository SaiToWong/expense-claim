package com.ac002.expense.dto;

import java.util.List;
import java.util.Map;

public record SaveVoucherRequest(Long expectedVersion, Map<String, Object> header, List<VoucherLineInput> lines) {}
