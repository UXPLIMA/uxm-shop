package com.uxplima.shop.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record StockCount(int used, Instant windowEndsAt) {

    public StockCount {
        Objects.requireNonNull(windowEndsAt, "windowEndsAt");
        if (used < 0) {
            throw new IllegalArgumentException("a count must not be negative, got: " + used);
        }
    }

    public static StockCount fresh(Instant now, Duration every) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(every, "every");
        return new StockCount(0, now.plus(every));
    }

    public StockCount refilled(Instant now, Duration every, int refill) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(every, "every");
        if (refill < 0) {
            throw new IllegalArgumentException("a refill must not be negative, got: " + refill);
        }
        long windows = windowsPassed(now, every);
        if (windows == 0) {
            return this;
        }
        long back = Math.min((long) used, (long) refill * windows);
        return new StockCount((int) (used - back), windowEndsAt.plus(every.multipliedBy(windows)));
    }

    public StockCount resetIfDue(Instant now, Duration every) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(every, "every");
        long windows = windowsPassed(now, every);
        return windows == 0 ? this : new StockCount(0, windowEndsAt.plus(every.multipliedBy(windows)));
    }

    public StockCount taking(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("a quantity must not be negative, got: " + quantity);
        }
        return new StockCount(used + quantity, windowEndsAt);
    }

    public int leftOf(int cap) {
        return Math.max(0, cap - used);
    }

    public Duration remainingAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return now.isAfter(windowEndsAt) ? Duration.ZERO : Duration.between(now, windowEndsAt);
    }

    private long windowsPassed(Instant now, Duration every) {
        if (now.isBefore(windowEndsAt)) {
            return 0;
        }
        return Duration.between(windowEndsAt, now).dividedBy(every) + 1;
    }
}
