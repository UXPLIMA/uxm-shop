package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

public final class Pricing {

    private Pricing() {}

    public static Quote quote(
            Direction direction,
            Money base,
            DynamicPrice dynamic,
            BigDecimal rank,
            BigDecimal modifier,
            Optional<Money> floor,
            Optional<Money> ceiling,
            BigDecimal taxRate,
            int quantity,
            int decimals) {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(dynamic, "dynamic");
        Objects.requireNonNull(taxRate, "taxRate");
        if (quantity < 1) {
            throw new IllegalArgumentException("a quote covers at least one item, got: " + quantity);
        }
        Money unit = held(unitPrice(direction, base, dynamic, rank, modifier, decimals), floor, ceiling);
        Money subtotal = unit.times(quantity);
        return new Quote(direction, unit, quantity, subtotal, subtotal.percent(taxRate));
    }

    private static Money unitPrice(
            Direction direction, Money base, DynamicPrice dynamic, BigDecimal rank, BigDecimal modifier, int decimals) {
        RoundingMode rounding = direction == Direction.BUY ? RoundingMode.UP : RoundingMode.DOWN;
        BigDecimal factor = dynamic.multiplier()
                .multiply(Objects.requireNonNull(rank, "rank"))
                .multiply(Objects.requireNonNull(modifier, "modifier"));
        return base.scaled(factor, decimals, rounding);
    }

    private static Money held(Money price, Optional<Money> floor, Optional<Money> ceiling) {
        Objects.requireNonNull(floor, "floor");
        Objects.requireNonNull(ceiling, "ceiling");
        Money held = price;
        if (floor.isPresent()) {
            held = held.atLeast(floor.get());
        }
        if (ceiling.isPresent()) {
            held = held.atMost(ceiling.get());
        }
        return held;
    }
}
