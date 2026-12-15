package com.uxplima.shop.domain;

import java.time.Duration;
import java.util.Objects;

public record PlayerQuota(int cap, Duration every) {

    public PlayerQuota {
        Objects.requireNonNull(every, "every");
        if (cap < 1) {
            throw new IllegalArgumentException("a player quota allows at least one, got: " + cap);
        }
        if (every.isNegative() || every.isZero()) {
            throw new IllegalArgumentException("a reset interval must be longer than nothing");
        }
    }
}
