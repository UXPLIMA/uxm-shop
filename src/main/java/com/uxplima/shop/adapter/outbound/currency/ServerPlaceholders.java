package com.uxplima.shop.adapter.outbound.currency;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;

import com.uxplima.shop.adapter.outbound.region.GlobalCall;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ServerPlaceholders implements PlaceholderCurrency.Reader {

    private static final String PLUGIN = "PlaceholderAPI";

    private final Scheduler scheduler;

    public ServerPlaceholders(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public boolean isReady() {
        return Bukkit.getPluginManager().getPlugin(PLUGIN) != null;
    }

    @Override
    public Optional<String> read(UUID player, String placeholder) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(placeholder, "placeholder");
        if (!isReady()) {
            return Optional.empty();
        }
        return GlobalCall.on(scheduler, () -> Answered.of(player, placeholder));
    }

    private static final class Answered {

        private Answered() {}

        private static String of(UUID player, String placeholder) {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(Bukkit.getOfflinePlayer(player), placeholder);
        }
    }
}
