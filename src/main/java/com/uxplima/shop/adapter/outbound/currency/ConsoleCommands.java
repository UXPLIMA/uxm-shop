package com.uxplima.shop.adapter.outbound.currency;

import java.util.Objects;

import org.bukkit.Bukkit;

import com.uxplima.shop.adapter.outbound.region.GlobalCall;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ConsoleCommands implements PlaceholderCurrency.Console {

    private final Scheduler scheduler;

    public ConsoleCommands(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public boolean run(String line) {
        Objects.requireNonNull(line, "line");
        return GlobalCall.on(scheduler, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line))
                .orElse(false);
    }
}
