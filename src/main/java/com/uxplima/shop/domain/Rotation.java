package com.uxplima.shop.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

public record Rotation(int size, Duration every) {

    public Rotation {
        Objects.requireNonNull(every, "every");
        if (size < 1) {
            throw new IllegalArgumentException("a rotation shows at least one line, got: " + size);
        }
        if (every.isNegative() || every.isZero()) {
            throw new IllegalArgumentException("a rotation window must be longer than nothing");
        }
    }

    public long windowAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return Math.floorDiv(now.toEpochMilli(), every.toMillis());
    }

    public Instant endOfWindowAt(Instant now) {
        return Instant.ofEpochMilli((windowAt(now) + 1) * every.toMillis());
    }

    public List<CatalogueLine> choose(List<CatalogueLine> pool, RandomGenerator random) {
        Objects.requireNonNull(pool, "pool");
        Objects.requireNonNull(random, "random");
        if (pool.size() <= size) {
            return List.copyOf(pool);
        }
        List<CatalogueLine> left = new ArrayList<>(pool);
        List<CatalogueLine> chosen = new ArrayList<>(size);
        for (int taken = 0; taken < size; taken++) {
            chosen.add(left.remove(random.nextInt(left.size())));
        }
        chosen.sort((left1, right) -> Integer.compare(left1.order(), right.order()));
        return List.copyOf(chosen);
    }
}
