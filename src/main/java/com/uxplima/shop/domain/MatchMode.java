package com.uxplima.shop.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public sealed interface MatchMode {

    boolean matches(ItemSignature line, ItemSignature offered);

    String name();

    int strictness();

    record MaterialOnly() implements MatchMode {

        @Override
        public boolean matches(ItemSignature line, ItemSignature offered) {
            return line.material().equals(offered.material());
        }

        @Override
        public String name() {
            return "material";
        }

        @Override
        public int strictness() {
            return 0;
        }
    }

    record MaterialAndName() implements MatchMode {

        @Override
        public boolean matches(ItemSignature line, ItemSignature offered) {
            return line.material().equals(offered.material())
                    && line.field(MetaField.NAME).equals(offered.field(MetaField.NAME));
        }

        @Override
        public String name() {
            return "material-and-name";
        }

        @Override
        public int strictness() {
            return 1;
        }
    }

    record FullMeta() implements MatchMode {

        @Override
        public boolean matches(ItemSignature line, ItemSignature offered) {
            return line.material().equals(offered.material()) && line.fields().equals(offered.fields());
        }

        @Override
        public String name() {
            return "full-meta";
        }

        @Override
        public int strictness() {
            return 3;
        }
    }

    record FullMetaIgnoring(Set<String> ignored) implements MatchMode {

        public FullMetaIgnoring {
            Objects.requireNonNull(ignored, "ignored");
            Set<String> lowered = new TreeSet<>();
            for (String field : ignored) {
                lowered.add(field.toLowerCase(Locale.ROOT));
            }
            if (lowered.isEmpty()) {
                throw new IllegalArgumentException("an ignoring match mode names no field to ignore");
            }
            ignored = Set.copyOf(lowered);
        }

        @Override
        public boolean matches(ItemSignature line, ItemSignature offered) {
            return line.material().equals(offered.material())
                    && line.without(ignored)
                            .fields()
                            .equals(offered.without(ignored).fields());
        }

        @Override
        public String name() {
            return "full-meta-ignoring";
        }

        @Override
        public int strictness() {
            return 2;
        }

        public String written() {
            return String.join(", ", new TreeSet<>(ignored));
        }
    }

    static MatchMode materialOnly() {
        return new MaterialOnly();
    }

    default String toText() {
        return this instanceof FullMetaIgnoring ignoring ? name() + ":" + ignoring.written() : name();
    }

    static MatchMode parse(String written) {
        Objects.requireNonNull(written, "written");
        String trimmed = written.trim().toLowerCase(Locale.ROOT);
        int colon = trimmed.indexOf(':');
        String name = colon < 0 ? trimmed : trimmed.substring(0, colon);
        return switch (name) {
            case "", "material" -> new MaterialOnly();
            case "material-and-name" -> new MaterialAndName();
            case "full-meta" -> new FullMeta();
            case "full-meta-ignoring" -> ignoring(trimmed, colon);
            default -> throw new IllegalArgumentException("no such match mode: " + written);
        };
    }

    private static MatchMode ignoring(String written, int colon) {
        if (colon < 0) {
            throw new IllegalArgumentException("full-meta-ignoring names the fields it ignores");
        }
        Set<String> fields = new TreeSet<>();
        for (String field : written.substring(colon + 1).split(",", -1)) {
            String name = field.trim();
            if (name.isEmpty()) {
                continue;
            }
            if (!MetaField.exists(name)) {
                throw new IllegalArgumentException("the item field " + name + " is not one this plugin reads");
            }
            fields.add(name);
        }
        return new FullMetaIgnoring(fields);
    }
}
