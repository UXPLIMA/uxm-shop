package com.uxplima.shop.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Section(
        SectionId id,
        int order,
        String menu,
        ItemDefinition icon,
        Localised name,
        Localised description,
        Optional<String> permission,
        Optional<String> buyPermission,
        Optional<String> sellPermission,
        Optional<PriceBand> band,
        Optional<Rotation> rotation,
        List<CatalogueLine> lines) {

    public Section {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(buyPermission, "buyPermission");
        Objects.requireNonNull(sellPermission, "sellPermission");
        Objects.requireNonNull(band, "band");
        Objects.requireNonNull(rotation, "rotation");
        Objects.requireNonNull(lines, "lines");
        if (menu.isBlank()) {
            throw new IllegalArgumentException("the section " + id + " names no menu");
        }
        List<CatalogueLine> sorted = new ArrayList<>(lines);
        sorted.sort((left, right) -> Integer.compare(left.order(), right.order()));
        Map<LineId, CatalogueLine> seen = new LinkedHashMap<>();
        for (CatalogueLine line : sorted) {
            if (!line.section().equals(id)) {
                throw new IllegalArgumentException("the line " + line.id() + " is filed under the wrong section");
            }
            if (seen.put(line.id(), line) != null) {
                throw new IllegalArgumentException("the section " + id + " has two lines called " + line.id());
            }
        }
        lines = List.copyOf(sorted);
    }

    public Optional<String> permissionFor(Direction direction) {
        return direction == Direction.BUY ? buyPermission : sellPermission;
    }

    public Optional<CatalogueLine> line(LineId lineId) {
        Objects.requireNonNull(lineId, "lineId");
        for (CatalogueLine line : lines) {
            if (line.id().equals(lineId)) {
                return Optional.of(line);
            }
        }
        return Optional.empty();
    }

    public List<CatalogueLine> tradable() {
        List<CatalogueLine> found = new ArrayList<>();
        for (CatalogueLine line : lines) {
            if (line.kind().isTradable()) {
                found.add(line);
            }
        }
        return List.copyOf(found);
    }
}
