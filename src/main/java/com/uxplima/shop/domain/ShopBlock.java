package com.uxplima.shop.domain;

import java.util.Objects;

public record ShopBlock(String world, int x, int y, int z) {

    public ShopBlock {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a shop block names no world");
        }
    }

    public String key() {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
