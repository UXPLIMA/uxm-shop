package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;

public record DynamicPrice(BigDecimal multiplier) {

    private static final int PLACES = 6;

    private static final int SETTLED_AFTER = 4096;

    private static final MathContext MATHS = new MathContext(20, RoundingMode.HALF_UP);

    private static final BigDecimal ONE = BigDecimal.ONE;

    public DynamicPrice {
        Objects.requireNonNull(multiplier, "multiplier");
        if (multiplier.signum() <= 0) {
            throw new IllegalArgumentException("a multiplier of nothing makes an item free, got: " + multiplier);
        }
    }

    public static DynamicPrice base() {
        return new DynamicPrice(ONE);
    }

    public DynamicPrice afterTrade(PriceBand band, Direction direction, long quantity) {
        Objects.requireNonNull(band, "band");
        Objects.requireNonNull(direction, "direction");
        if (quantity < 0) {
            throw new IllegalArgumentException("a quantity must not be negative, got: " + quantity);
        }
        if (!band.moves() || quantity == 0) {
            return clampedTo(band);
        }
        BigDecimal move = band.movePerTrade().multiply(BigDecimal.valueOf(quantity));
        BigDecimal moved = direction == Direction.BUY ? multiplier.add(move) : multiplier.subtract(move);
        return new DynamicPrice(clamp(moved, band)).rounded();
    }

    public DynamicPrice normalised(PriceBand band, long intervals) {
        Objects.requireNonNull(band, "band");
        if (intervals < 0) {
            throw new IllegalArgumentException("an interval count must not be negative, got: " + intervals);
        }
        BigDecimal rate = band.normalisation();
        if (intervals == 0 || rate.signum() == 0 || isAtBase()) {
            return clampedTo(band);
        }
        BigDecimal left = ONE.subtract(rate);
        if (left.signum() <= 0 || intervals > SETTLED_AFTER) {
            return new DynamicPrice(clamp(ONE, band));
        }
        BigDecimal away = multiplier.subtract(ONE);
        BigDecimal remaining = away.multiply(left.pow((int) intervals, MATHS));
        return new DynamicPrice(clamp(ONE.add(remaining), band)).rounded();
    }

    public DynamicPrice clampedTo(PriceBand band) {
        BigDecimal held = clamp(multiplier, band);
        return held.compareTo(multiplier) == 0 ? this : new DynamicPrice(held);
    }

    public Money applyTo(Money base, int decimals, RoundingMode rounding) {
        Objects.requireNonNull(base, "base");
        return base.scaled(multiplier, decimals, rounding);
    }

    public boolean isAtBase() {
        return multiplier.compareTo(ONE) == 0;
    }

    private DynamicPrice rounded() {
        return new DynamicPrice(
                multiplier.setScale(PLACES, RoundingMode.HALF_UP).stripTrailingZeros());
    }

    private static BigDecimal clamp(BigDecimal value, PriceBand band) {
        if (value.compareTo(band.ceiling()) > 0) {
            return band.ceiling();
        }
        return value.compareTo(band.floor()) < 0 ? band.floor() : value;
    }
}
