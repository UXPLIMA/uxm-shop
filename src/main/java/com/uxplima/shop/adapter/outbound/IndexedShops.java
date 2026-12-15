package com.uxplima.shop.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.shop.domain.ShopId;

public final class IndexedShops implements Shops {

    private final Set<String> blocks = ConcurrentHashMap.newKeySet();

    private final Shops shops;

    public IndexedShops(Shops shops) {
        this.shops = Objects.requireNonNull(shops, "shops");
    }

    public void index() {
        Set<String> found = ConcurrentHashMap.newKeySet();
        for (PlayerShop shop : shops.all()) {
            found.add(shop.block().key());
        }
        blocks.retainAll(found);
        blocks.addAll(found);
    }

    public boolean hasShopAt(ShopBlock block) {
        Objects.requireNonNull(block, "block");
        return blocks.contains(block.key());
    }

    public int size() {
        return blocks.size();
    }

    @Override
    public Optional<PlayerShop> byId(ShopId id) {
        return shops.byId(id);
    }

    @Override
    public Optional<PlayerShop> at(ShopBlock block) {
        return shops.at(block);
    }

    @Override
    public List<PlayerShop> ownedBy(UUID owner) {
        return shops.ownedBy(owner);
    }

    @Override
    public int countOwnedBy(UUID owner) {
        return shops.countOwnedBy(owner);
    }

    @Override
    public List<PlayerShop> all() {
        return shops.all();
    }

    @Override
    public void save(PlayerShop shop) {
        shops.save(shop);
        blocks.add(shop.block().key());
    }

    @Override
    public void delete(ShopId id) {
        Optional<PlayerShop> going = shops.byId(id);
        shops.delete(id);
        going.ifPresent(shop -> blocks.remove(shop.block().key()));
    }
}
