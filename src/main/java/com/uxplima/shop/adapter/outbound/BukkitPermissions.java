package com.uxplima.shop.adapter.outbound;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.application.port.Permissions;

public final class BukkitPermissions implements Permissions {

    private final OnlinePlayers players;

    public BukkitPermissions(OnlinePlayers players) {
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public boolean has(UUID player, String node) {
        Objects.requireNonNull(node, "node");
        return players.byId(player).map(online -> online.hasPermission(node)).orElse(false);
    }

    @Override
    public Set<String> heldOf(UUID player, Collection<String> candidates) {
        Objects.requireNonNull(candidates, "candidates");
        Optional<Player> online = players.byId(player);
        if (online.isEmpty()) {
            return Set.of();
        }
        Set<String> held = new LinkedHashSet<>();
        for (String node : candidates) {
            if (online.get().hasPermission(node)) {
                held.add(node);
            }
        }
        return Set.copyOf(held);
    }

    @Override
    public int numberUnder(UUID player, String prefix, int fallback) {
        Objects.requireNonNull(prefix, "prefix");
        Optional<Player> online = players.byId(player);
        if (online.isEmpty()) {
            return fallback;
        }
        String start = prefix.endsWith(".") ? prefix : prefix + ".";
        int best = Integer.MIN_VALUE;
        for (PermissionAttachmentInfo held : online.get().getEffectivePermissions()) {
            if (!held.getValue() || !held.getPermission().startsWith(start)) {
                continue;
            }
            String tail = held.getPermission().substring(start.length());
            if ("*".equals(tail)) {
                return Integer.MAX_VALUE;
            }
            best = Math.max(best, numberOf(tail));
        }
        return best == Integer.MIN_VALUE ? fallback : best;
    }

    private static int numberOf(String tail) {
        try {
            return Integer.parseInt(tail);
        } catch (NumberFormatException notANumber) {
            return Integer.MIN_VALUE;
        }
    }
}
