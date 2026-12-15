package com.uxplima.shop.adapter.outbound.config;

import java.util.List;
import java.util.Objects;

public record CurrencyDisplay(
        String format,
        String formatOne,
        int decimals,
        boolean trim,
        String thousands,
        String point,
        boolean shortForm,
        List<String> suffixes) {

    public CurrencyDisplay {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(formatOne, "formatOne");
        Objects.requireNonNull(thousands, "thousands");
        Objects.requireNonNull(point, "point");
        suffixes = List.copyOf(Objects.requireNonNull(suffixes, "suffixes"));
        if (decimals < 0) {
            throw new IllegalArgumentException("decimals must not be less than nothing, got: " + decimals);
        }
        if (point.isEmpty() && decimals > 0) {
            throw new IllegalArgumentException("a fraction needs something before it");
        }
    }

    public CurrencyDisplay(
            String format,
            int decimals,
            boolean trim,
            String thousands,
            String point,
            boolean shortForm,
            List<String> suffixes) {
        this(format, format, decimals, trim, thousands, point, shortForm, suffixes);
    }

    public static CurrencyDisplay plain() {
        return new CurrencyDisplay("{amount} {currency}", 2, true, ",", ".", false, List.of("k", "M", "B", "T"));
    }
}
