package com.uxplima.shop.domain;

import java.time.Duration;
import java.util.Objects;

public record ServerStock(int capacity, int refill, Duration every) {

    public ServerStock {
        Objects.requireNonNull(every, "every");
        if (capacity < 1) {
            throw new IllegalArgumentException("a server stock holds at least one, got: " + capacity);
        }
        if (refill < 0) {
            throw new IllegalArgumentException("a refill must not be negative, got: " + refill);
        }
        if (every.isNegative() || every.isZero()) {
            throw new IllegalArgumentException("a refill interval must be longer than nothing");
        }
    }
}
