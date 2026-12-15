package com.uxplima.shop.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Catalogue(List<Section> sections) {

    public Catalogue {
        Objects.requireNonNull(sections, "sections");
        List<Section> sorted = new ArrayList<>(sections);
        sorted.sort((left, right) -> Integer.compare(left.order(), right.order()));
        Map<SectionId, Section> seen = new LinkedHashMap<>();
        for (Section section : sorted) {
            if (seen.put(section.id(), section) != null) {
                throw new IllegalArgumentException("there are two sections called " + section.id());
            }
        }
        sections = List.copyOf(sorted);
    }

    public static Catalogue empty() {
        return new Catalogue(List.of());
    }

    public Optional<Section> section(SectionId id) {
        Objects.requireNonNull(id, "id");
        for (Section section : sections) {
            if (section.id().equals(id)) {
                return Optional.of(section);
            }
        }
        return Optional.empty();
    }

    public Optional<CatalogueLine> line(SectionId section, LineId line) {
        return section(section).flatMap(found -> found.line(line));
    }

    public List<CatalogueLine> tradable() {
        List<CatalogueLine> found = new ArrayList<>();
        for (Section section : sections) {
            found.addAll(section.tradable());
        }
        return List.copyOf(found);
    }

    public Optional<PriceBand> bandOf(CatalogueLine line) {
        Objects.requireNonNull(line, "line");
        if (line.band().isPresent()) {
            return line.band();
        }
        return section(line.section()).flatMap(Section::band);
    }

    public boolean isEmpty() {
        return sections.isEmpty();
    }
}
