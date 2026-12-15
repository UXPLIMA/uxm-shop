package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

public record PriceModifier(
        PriceModifier.Level level, Optional<SectionId> section, Optional<LineId> line, BigDecimal factor) {

    public enum Level {
        LINE,
        SECTION,
        GLOBAL
    }

    public PriceModifier {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(factor, "factor");
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("a modifier of nothing makes an item free, got: " + factor);
        }
        if (level == Level.LINE && (section.isEmpty() || line.isEmpty())) {
            throw new IllegalArgumentException("a line modifier names a section and a line");
        }
        if (level == Level.SECTION && (section.isEmpty() || line.isPresent())) {
            throw new IllegalArgumentException("a section modifier names a section and no line");
        }
        if (level == Level.GLOBAL && (section.isPresent() || line.isPresent())) {
            throw new IllegalArgumentException("a global modifier names neither a section nor a line");
        }
    }

    public static PriceModifier forLine(SectionId section, LineId line, BigDecimal factor) {
        return new PriceModifier(Level.LINE, Optional.of(section), Optional.of(line), factor);
    }

    public static PriceModifier forSection(SectionId section, BigDecimal factor) {
        return new PriceModifier(Level.SECTION, Optional.of(section), Optional.empty(), factor);
    }

    public static PriceModifier forEverything(BigDecimal factor) {
        return new PriceModifier(Level.GLOBAL, Optional.empty(), Optional.empty(), factor);
    }

    public boolean covers(SectionId inSection, LineId onLine) {
        return switch (level) {
            case LINE ->
                section.filter(inSection::equals).isPresent()
                        && line.filter(onLine::equals).isPresent();
            case SECTION -> section.filter(inSection::equals).isPresent();
            case GLOBAL -> true;
        };
    }

    public static BigDecimal narrowestOf(Collection<PriceModifier> held, SectionId section, LineId line) {
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(line, "line");
        for (Level level : Level.values()) {
            for (PriceModifier modifier : held) {
                if (modifier.level() == level && modifier.covers(section, line)) {
                    return modifier.factor();
                }
            }
        }
        return BigDecimal.ONE;
    }
}
