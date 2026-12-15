package com.uxplima.shop.application.port;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;

public record StockKey(SectionId section, LineId line, Direction direction, Optional<UUID> player) {

    public StockKey {
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(player, "player");
    }

    public static StockKey ofServer(SectionId section, LineId line, Direction direction) {
        return new StockKey(section, line, direction, Optional.empty());
    }

    public static StockKey ofPlayer(UUID player, SectionId section, LineId line, Direction direction) {
        return new StockKey(section, line, direction, Optional.of(player));
    }
}
