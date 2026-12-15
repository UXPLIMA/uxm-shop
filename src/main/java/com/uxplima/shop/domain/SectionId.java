package com.uxplima.shop.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public record SectionId(String value) {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9_-]{1,32}$");

    public SectionId {
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        value = value.toLowerCase(Locale.ROOT);
        if (!ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException("a section id must match " + ALLOWED.pattern() + ", got: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
