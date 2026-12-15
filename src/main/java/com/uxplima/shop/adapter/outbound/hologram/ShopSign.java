package com.uxplima.shop.adapter.outbound.hologram;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopOffer;

public record ShopSign(PlayerShop shop, Optional<ShopOffer> first, String owner, List<String> lines) {

    public ShopSign {
        Objects.requireNonNull(shop, "shop");
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(owner, "owner");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }
}
