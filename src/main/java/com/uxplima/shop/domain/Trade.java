package com.uxplima.shop.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record Trade(
        long id,
        Instant at,
        UUID player,
        Optional<UUID> counterparty,
        Direction direction,
        TradeSubject subject,
        String material,
        int quantity,
        Money amount) {

    public static final long UNWRITTEN = 0L;

    public Trade {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(counterparty, "counterparty");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(amount, "amount");
        if (quantity < 1) {
            throw new IllegalArgumentException("a trade moves at least one item, got: " + quantity);
        }
    }

    public static Trade of(
            Instant at,
            UUID player,
            Optional<UUID> counterparty,
            Direction direction,
            TradeSubject subject,
            String material,
            int quantity,
            Money amount) {
        return new Trade(UNWRITTEN, at, player, counterparty, direction, subject, material, quantity, amount);
    }
}
