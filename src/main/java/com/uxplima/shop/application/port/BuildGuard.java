package com.uxplima.shop.application.port;

import java.util.UUID;

import com.uxplima.shop.domain.ShopBlock;

public interface BuildGuard {

    boolean mayOpenAt(UUID player, ShopBlock block);

    static BuildGuard open() {
        return (player, block) -> true;
    }
}
