package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.shop.domain.ShopId;

public interface Shops {

    Optional<PlayerShop> byId(ShopId id);

    Optional<PlayerShop> at(ShopBlock block);

    List<PlayerShop> ownedBy(UUID owner);

    int countOwnedBy(UUID owner);

    List<PlayerShop> all();

    void save(PlayerShop shop);

    void delete(ShopId id);
}
