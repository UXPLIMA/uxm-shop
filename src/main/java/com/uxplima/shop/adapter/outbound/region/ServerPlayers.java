package com.uxplima.shop.adapter.outbound.region;

import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import com.uxplima.shop.application.port.KnownPlayers;

public final class ServerPlayers implements KnownPlayers {

    @Override
    public Optional<UUID> byName(String name) {
        if (name.isBlank()) {
            return Optional.empty();
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return Optional.of(online.getUniqueId());
        }
        OfflinePlayer known = Bukkit.getOfflinePlayerIfCached(name);
        return Optional.ofNullable(known).map(OfflinePlayer::getUniqueId);
    }

    @Override
    public Optional<String> nameOf(UUID id) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            return Optional.of(online.getName());
        }
        return Optional.ofNullable(Bukkit.getOfflinePlayer(id).getName());
    }
}
