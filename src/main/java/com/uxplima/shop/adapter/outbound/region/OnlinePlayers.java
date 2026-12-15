package com.uxplima.shop.adapter.outbound.region;

import java.util.Optional;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public interface OnlinePlayers {

    Optional<Player> byId(UUID id);

    static OnlinePlayers ofServer() {
        return id -> Optional.ofNullable(Bukkit.getPlayer(id));
    }
}
