package com.uxplima.shop.domain;

import java.util.Objects;

public sealed interface LineKind {

    String name();

    boolean isTradable();

    record Product(ItemDefinition sold) implements LineKind {

        public Product {
            Objects.requireNonNull(sold, "sold");
        }

        @Override
        public String name() {
            return "item";
        }

        @Override
        public boolean isTradable() {
            return true;
        }
    }

    record Command() implements LineKind {

        @Override
        public String name() {
            return "command";
        }

        @Override
        public boolean isTradable() {
            return true;
        }
    }

    record Shortcut(SectionId target) implements LineKind {

        public Shortcut {
            Objects.requireNonNull(target, "target");
        }

        @Override
        public String name() {
            return "shortcut";
        }

        @Override
        public boolean isTradable() {
            return false;
        }
    }

    record Decoration() implements LineKind {

        @Override
        public String name() {
            return "decoration";
        }

        @Override
        public boolean isTradable() {
            return false;
        }
    }

    record Blank() implements LineKind {

        @Override
        public String name() {
            return "blank";
        }

        @Override
        public boolean isTradable() {
            return false;
        }
    }
}
