package com.gilatest.ecommerce.util;

import com.gilatest.ecommerce.exception.BusinessException;

import java.math.BigDecimal;
import java.util.Locale;

public final class ProductCsvParser {

    private ProductCsvParser() {
    }

    public static String parseCategory(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException("category is required");
        }
        return value.trim();
    }

    public static BigDecimal parsePrice(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(field + " is required");
        }

        String normalized = value.trim()
                .replace("$", "")
                .replace(",", "")
                .toLowerCase(Locale.ROOT);

        if ("free".equals(normalized)) {
            return BigDecimal.ZERO;
        }

        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            throw new BusinessException("Invalid decimal for " + field + ": " + value);
        }
    }

    public static BigDecimal parseOptionalDecimal(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parsePrice(value, field);
    }

    public static Integer parseStock(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(field + " is required");
        }

        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException("Invalid integer for " + field + ": " + value);
        }
    }
}
