package com.uxplima.shop.adapter.outbound.currency;

import java.util.Optional;

import org.bukkit.Material;

public interface Items {

    Optional<Material> byName(String name);

    static Items ofServer() {
        return name -> Optional.ofNullable(Material.matchMaterial(name));
    }
}
