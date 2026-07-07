package com.ac002.expense.util;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Resolves draft/voucher field values that may be stored under alias keys.
 */
public final class DraftFieldReader {
    private DraftFieldReader() {}

    public static String firstString(Map<String, Object> map, String... keys) {
        Object value = firstValue(map, keys);
        return value == null ? "" : String.valueOf(value).trim();
    }

    public static Object firstValue(Map<String, Object> map, String... keys) {
        if (map == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (key == null) continue;
            Object value = map.get(key);
            if (value != null && !String.valueOf(value).trim().isBlank()) {
                return value;
            }
        }
        return null;
    }

    public static String trimString(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    public static BigDecimal toDecimal(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value).replace(",", "").trim();
        if (text.isBlank()) return null;
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
