package com.surojit.mcpgateway.toolserver.domain;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Formats for every id in the synthetic world. The gateway's argument check (check 4)
 * enforces the same patterns, so a malformed id fails here first and there second.
 */
public final class Ids {

    public static final Pattern ORDER = Pattern.compile("ORD-\\d{4}");
    public static final Pattern DRIVER = Pattern.compile("DRV-\\d{3}");
    public static final Pattern ROUTE = Pattern.compile("RTE-\\d{3}");
    public static final Pattern STORE = Pattern.compile("STR-\\d{2}");

    private Ids() {
    }

    static String require(String value, Pattern pattern, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        if (!pattern.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " '" + value + "' must match " + pattern.pattern());
        }
        return value;
    }
}
