package com.uxplima.shop.adapter.outbound;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.BuildGuard;
import com.uxplima.shop.domain.ShopBlock;

public final class InteractionGuard implements BuildGuard {

    private final Map<UUID, Touch> lastTouch = new ConcurrentHashMap<>();

    private final Supplier<Instant> clock;
    private final Duration remembered;

    public InteractionGuard(Supplier<Instant> clock, Duration remembered) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.remembered = Objects.requireNonNull(remembered, "remembered");
        if (remembered.isNegative() || remembered.isZero()) {
            throw new IllegalArgumentException("a touch is remembered for longer than nothing");
        }
    }

    public void touched(UUID player, ShopBlock block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        lastTouch.put(player, new Touch(block, clock.get()));
    }

    public void forget(UUID player) {
        lastTouch.remove(player);
    }

    @Override
    public boolean mayOpenAt(UUID player, ShopBlock block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        Touch touch = lastTouch.get(player);
        if (touch == null || !touch.block().equals(block)) {
            return false;
        }
        return Duration.between(touch.at(), clock.get()).compareTo(remembered) <= 0;
    }

    private record Touch(ShopBlock block, Instant at) {}
}
