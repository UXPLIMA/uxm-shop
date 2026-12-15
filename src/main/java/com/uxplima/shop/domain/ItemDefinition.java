package com.uxplima.shop.domain;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public record ItemDefinition(String material, int amount, Map<String, String> meta) {

    public ItemDefinition {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(meta, "meta");
        material = material.toLowerCase(Locale.ROOT).trim();
        if (material.isBlank()) {
            throw new IllegalArgumentException("an item definition names no material");
        }
        if (amount < 1) {
            throw new IllegalArgumentException("an item definition hands over at least one, got: " + amount);
        }
        for (String field : meta.keySet()) {
            if (!MetaField.exists(field)) {
                throw new IllegalArgumentException("the item field " + field + " is not one this plugin reads");
            }
        }
        meta = Map.copyOf(new TreeMap<>(meta));
    }

    public static ItemDefinition of(String material, int amount) {
        return new ItemDefinition(material, amount, Map.of());
    }

    public String field(String name) {
        return meta.getOrDefault(name, "");
    }

    public ItemDefinition withAmount(int wanted) {
        return new ItemDefinition(material, wanted, meta);
    }
}
