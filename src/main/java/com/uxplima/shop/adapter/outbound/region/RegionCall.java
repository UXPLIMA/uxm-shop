package com.uxplima.shop.adapter.outbound.region;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.scheduler.Scheduler;

public final class RegionCall {

    private static final Duration LIMIT = Duration.ofSeconds(5);

    private RegionCall() {}

    public static <T> Optional<T> on(Scheduler scheduler, Player player, Supplier<T> work) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(work, "work");

        if (Bukkit.isOwnedByCurrentRegion(player)) {
            return Optional.ofNullable(work.get());
        }

        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.entity(player, () -> {
            try {
                answer.complete(work.get());
            } catch (RuntimeException failure) {
                answer.completeExceptionally(failure);
            }
        });
        try {
            return Optional.ofNullable(answer.get(LIMIT.toMillis(), TimeUnit.MILLISECONDS));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (TimeoutException | ExecutionException failure) {
            return Optional.empty();
        }
    }
}
