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

import com.uxplima.uxmlib.scheduler.Scheduler;

public final class GlobalCall {

    private static final Duration LIMIT = Duration.ofSeconds(5);

    private GlobalCall() {}

    public static <T> Optional<T> on(Scheduler scheduler, Supplier<T> work) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(work, "work");

        if (Bukkit.isPrimaryThread()) {
            return Optional.ofNullable(work.get());
        }

        CompletableFuture<T> answer = new CompletableFuture<>();
        scheduler.global(() -> {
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
