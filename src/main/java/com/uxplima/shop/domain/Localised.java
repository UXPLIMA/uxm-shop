package com.uxplima.shop.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record Localised(Map<String, List<String>> byLanguage) {

    public static final String ANY = "";

    public Localised {
        Objects.requireNonNull(byLanguage, "byLanguage");
        Map<String, List<String>> copied = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : byLanguage.entrySet()) {
            copied.put(entry.getKey().toLowerCase(Locale.ROOT), List.copyOf(entry.getValue()));
        }
        byLanguage = Collections.unmodifiableMap(copied);
    }

    public static Localised of(String text) {
        return new Localised(Map.of(ANY, List.of(text)));
    }

    public static Localised ofLines(List<String> lines) {
        return new Localised(Map.of(ANY, List.copyOf(lines)));
    }

    public static Localised empty() {
        return new Localised(Map.of());
    }

    public List<String> lines(String language) {
        Objects.requireNonNull(language, "language");
        String tag = language.toLowerCase(Locale.ROOT).replace('_', '-');
        List<String> exact = byLanguage.get(tag);
        if (exact != null) {
            return exact;
        }
        int dash = tag.indexOf('-');
        if (dash > 0) {
            List<String> broad = byLanguage.get(tag.substring(0, dash));
            if (broad != null) {
                return broad;
            }
        }
        List<String> plain = byLanguage.get(ANY);
        if (plain != null) {
            return plain;
        }
        for (List<String> written : byLanguage.values()) {
            return written;
        }
        return List.of();
    }

    public String line(String language) {
        List<String> lines = lines(language);
        return lines.isEmpty() ? "" : lines.get(0);
    }

    public boolean isEmpty() {
        return byLanguage.isEmpty();
    }

    public List<String> languages() {
        return new ArrayList<>(byLanguage.keySet());
    }
}
