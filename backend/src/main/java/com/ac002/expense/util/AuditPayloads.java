package com.ac002.expense.util;

import com.ac002.expense.dto.ValidationSummary;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AuditPayloads {
    private AuditPayloads() {
    }

    public static Map<String, Object> validation(ValidationSummary summary) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("hasErrors", summary.hasErrors());
        payload.put("errorCount", summary.errors().size());
        payload.put("warningCount", summary.warnings() == null ? 0 : summary.warnings().size());
        if (!summary.errors().isEmpty()) {
            payload.put("errors", List.copyOf(summary.errors()));
        }
        if (summary.warnings() != null && !summary.warnings().isEmpty()) {
            payload.put("warnings", List.copyOf(summary.warnings()));
        }
        return payload;
    }
}
