package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

public record PriceBand(
        BigDecimal movePerTrade,
        BigDecimal ceiling,
        BigDecimal floor,
        BigDecimal normalisation,
        Duration normalisationInterval) {

    private static final BigDecimal ONE = BigDecimal.ONE;

    public PriceBand {
        Objects.requireNonNull(movePerTrade, "movePerTrade");
        Objects.requireNonNull(ceiling, "ceiling");
        Objects.requireNonNull(floor, "floor");
        Objects.requireNonNull(normalisation, "normalisation");
        Objects.requireNonNull(normalisationInterval, "normalisationInterval");
        if (movePerTrade.signum() < 0) {
            throw new IllegalArgumentException("a band moves forward or not at all, got: " + movePerTrade);
        }
        if (floor.signum() <= 0) {
            throw new IllegalArgumentException("a floor of nothing makes an item free, got: " + floor);
        }
        if (ceiling.compareTo(floor) < 0) {
            throw new IllegalArgumentException("the ceiling " + ceiling + " is under the floor " + floor);
        }
        if (normalisation.signum() < 0 || normalisation.compareTo(ONE) > 0) {
            throw new IllegalArgumentException("a normalisation is between 0 and 1, got: " + normalisation);
        }
        if (normalisationInterval.isNegative() || normalisationInterval.isZero()) {
            throw new IllegalArgumentException("a normalisation interval must be longer than nothing");
        }
    }

    public static PriceBand standard() {
        return new PriceBand(
                new BigDecimal("0.001"),
                new BigDecimal("2.0"),
                new BigDecimal("0.5"),
                new BigDecimal("0.05"),
                Duration.ofMinutes(30));
    }

    public boolean moves() {
        return movePerTrade.signum() > 0;
    }
}
