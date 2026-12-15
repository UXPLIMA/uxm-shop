package com.uxplima.shop.adapter.outbound.content;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.Localised;
import com.uxplima.shop.domain.MetaField;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.common.Durations;
import org.spongepowered.configurate.ConfigurationNode;

final class Nodes {

    static final String ANY_KEY = "any";

    private Nodes() {}

    static String text(ConfigurationNode node, String key, String fallback) {
        return Objects.requireNonNullElse(node.node(key).getString(fallback), fallback)
                .trim();
    }

    static Optional<String> optionalText(ConfigurationNode node, String key) {
        String written = text(node, key, "");
        return written.isEmpty() ? Optional.empty() : Optional.of(written);
    }

    static Optional<Money> money(ConfigurationNode node, String key, CurrencyId currency) {
        ConfigurationNode at = node.node(key);
        if (at.virtual() || at.empty()) {
            return Optional.empty();
        }
        String written = String.valueOf(at.raw()).trim();
        if (written.isEmpty() || "false".equalsIgnoreCase(written)) {
            return Optional.empty();
        }
        return Optional.of(new Money(currency, new BigDecimal(written)));
    }

    static BigDecimal decimal(ConfigurationNode node, String key, String fallback) {
        return new BigDecimal(text(node, key, fallback));
    }

    static Duration duration(ConfigurationNode node, String key, String fallback) {
        return Durations.parse(text(node, key, fallback));
    }

    static List<String> lines(ConfigurationNode node) {
        if (node.virtual()) {
            return List.of();
        }
        if (!node.isList()) {
            String one = node.getString("");
            return one == null || one.isEmpty() ? List.of() : List.of(one);
        }
        List<String> written = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String line = child.getString();
            if (line != null) {
                written.add(line);
            }
        }
        return List.copyOf(written);
    }

    static Localised localised(ConfigurationNode node) {
        if (node.virtual()) {
            return Localised.empty();
        }
        if (!node.isMap()) {
            return Localised.ofLines(lines(node));
        }
        Map<String, List<String>> byLanguage = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            String language = String.valueOf(entry.getKey());
            byLanguage.put(ANY_KEY.equalsIgnoreCase(language) ? Localised.ANY : language, lines(entry.getValue()));
        }
        return new Localised(byLanguage);
    }

    static ItemDefinition item(ConfigurationNode node, String key) {
        ConfigurationNode at = node.node(key);
        if (at.virtual()) {
            throw new IllegalArgumentException("no item is written under " + key);
        }
        if (!at.isMap()) {
            return ItemDefinition.of(String.valueOf(at.raw()), 1);
        }
        Map<String, String> meta = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                at.childrenMap().entrySet()) {
            String field = String.valueOf(entry.getKey());
            if ("material".equals(field) || "amount".equals(field)) {
                continue;
            }
            if (!MetaField.exists(field)) {
                throw new IllegalArgumentException("the item field " + field + " is not one this plugin reads");
            }
            meta.put(field, written(entry.getValue()));
        }
        return new ItemDefinition(text(at, "material", ""), at.node("amount").getInt(1), meta);
    }

    private static String written(ConfigurationNode node) {
        if (node.isList()) {
            return String.join("\n", lines(node));
        }
        if (!node.isMap()) {
            return String.valueOf(node.raw());
        }
        List<String> pairs = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            pairs.add(entry.getKey() + "=" + entry.getValue().raw());
        }
        pairs.sort(String::compareTo);
        return String.join(";", pairs);
    }
}
