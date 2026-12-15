package com.uxplima.shop.application;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.StockKey;
import com.uxplima.shop.application.port.TradeCounters;
import com.uxplima.shop.application.port.TradeLedger;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.PlayerQuota;
import com.uxplima.shop.domain.ServerStock;
import com.uxplima.shop.domain.StockCount;
import com.uxplima.shop.domain.StockLimits;

public final class StockKeeper {

    public record Availability(boolean limited, boolean perPlayer, long left, int cap, Duration until) {

        public Availability {
            Objects.requireNonNull(until, "until");
        }

        public static Availability unlimited() {
            return new Availability(false, false, Long.MAX_VALUE, 0, Duration.ZERO);
        }

        public boolean allows(long quantity) {
            return !limited || left >= quantity;
        }
    }

    private final TradeCounters counters;
    private final Supplier<Instant> clock;

    public StockKeeper(TradeCounters counters, Supplier<Instant> clock) {
        this.counters = Objects.requireNonNull(counters, "counters");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Availability availableOf(UUID player, CatalogueLine line, Direction direction) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(line, "line");
        StockLimits limits = line.stockFor(direction);
        if (!limits.counts()) {
            return Availability.unlimited();
        }
        Availability server = fromServer(line, direction, limits.server());
        Availability perPlayer = fromPlayer(player, line, direction, limits.perPlayer());
        if (!server.limited()) {
            return perPlayer;
        }
        if (!perPlayer.limited()) {
            return server;
        }
        return server.left() <= perPlayer.left() ? server : perPlayer;
    }

    public List<TradeLedger.CounterUpdate> updatesFor(
            UUID player, CatalogueLine line, Direction direction, int quantity) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(line, "line");
        StockLimits limits = line.stockFor(direction);
        Instant now = clock.get();
        List<TradeLedger.CounterUpdate> updates = new ArrayList<>(2);
        limits.server().ifPresent(stock -> {
            StockKey key = StockKey.ofServer(line.section(), line.id(), direction);
            updates.add(new TradeLedger.CounterUpdate(
                    key, settledServer(key, stock, now).taking(quantity)));
        });
        limits.perPlayer().ifPresent(quota -> {
            StockKey key = StockKey.ofPlayer(player, line.section(), line.id(), direction);
            updates.add(new TradeLedger.CounterUpdate(
                    key, settledPlayer(key, quota, now).taking(quantity)));
        });
        return List.copyOf(updates);
    }

    private Availability fromServer(CatalogueLine line, Direction direction, Optional<ServerStock> stock) {
        if (stock.isEmpty()) {
            return Availability.unlimited();
        }
        ServerStock written = stock.get();
        Instant now = clock.get();
        StockKey key = StockKey.ofServer(line.section(), line.id(), direction);
        StockCount count = settledServer(key, written, now);
        return new Availability(
                true, false, count.leftOf(written.capacity()), written.capacity(), count.remainingAt(now));
    }

    private Availability fromPlayer(UUID player, CatalogueLine line, Direction direction, Optional<PlayerQuota> quota) {
        if (quota.isEmpty()) {
            return Availability.unlimited();
        }
        PlayerQuota written = quota.get();
        Instant now = clock.get();
        StockKey key = StockKey.ofPlayer(player, line.section(), line.id(), direction);
        StockCount count = settledPlayer(key, written, now);
        return new Availability(true, true, count.leftOf(written.cap()), written.cap(), count.remainingAt(now));
    }

    private StockCount settledServer(StockKey key, ServerStock stock, Instant now) {
        return counters.find(key)
                .orElseGet(() -> StockCount.fresh(now, stock.every()))
                .refilled(now, stock.every(), stock.refill());
    }

    private StockCount settledPlayer(StockKey key, PlayerQuota quota, Instant now) {
        return counters.find(key)
                .orElseGet(() -> StockCount.fresh(now, quota.every()))
                .resetIfDue(now, quota.every());
    }
}
