package com.uxplima.shop.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public record ItemSignature(String material, Map<String, String> fields) {

    public ItemSignature {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(fields, "fields");
        material = material.toLowerCase(Locale.ROOT);
        if (material.isBlank()) {
            throw new IllegalArgumentException("a signature names no material");
        }
        fields = Map.copyOf(new TreeMap<>(fields));
    }

    public static ItemSignature of(String material) {
        return new ItemSignature(material, Map.of());
    }

    public String field(String name) {
        return fields.getOrDefault(name, "");
    }

    public boolean has(String name) {
        return fields.containsKey(name);
    }

    public ItemSignature without(Set<String> ignored) {
        Objects.requireNonNull(ignored, "ignored");
        if (ignored.isEmpty()) {
            return this;
        }
        Map<String, String> left = new LinkedHashMap<>(fields);
        left.keySet().removeAll(ignored);
        return new ItemSignature(material, left);
    }
}
