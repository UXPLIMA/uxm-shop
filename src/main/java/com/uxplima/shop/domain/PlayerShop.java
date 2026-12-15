package com.uxplima.shop.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PlayerShop(
        ShopId id,
        UUID owner,
        ShopBlock block,
        boolean sellsToPlayers,
        boolean buysFromPlayers,
        boolean tellsOwner,
        boolean admin,
        Instant createdAt) {

    public PlayerShop {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static PlayerShop opened(ShopId id, UUID owner, ShopBlock block, Instant now) {
        return new PlayerShop(id, owner, block, true, true, true, false, now);
    }

    public static PlayerShop opened(ShopId id, UUID owner, ShopBlock block, boolean admin, Instant now) {
        return new PlayerShop(id, owner, block, true, true, !admin, admin, now);
    }

    public boolean allows(Direction direction) {
        return direction == Direction.BUY ? sellsToPlayers : buysFromPlayers;
    }

    public PlayerShop withSellsToPlayers(boolean allowed) {
        return new PlayerShop(id, owner, block, allowed, buysFromPlayers, tellsOwner, admin, createdAt);
    }

    public PlayerShop withBuysFromPlayers(boolean allowed) {
        return new PlayerShop(id, owner, block, sellsToPlayers, allowed, tellsOwner, admin, createdAt);
    }

    public PlayerShop withTellsOwner(boolean told) {
        return new PlayerShop(id, owner, block, sellsToPlayers, buysFromPlayers, told, admin, createdAt);
    }

    public PlayerShop movedTo(ShopBlock where) {
        return new PlayerShop(id, owner, where, sellsToPlayers, buysFromPlayers, tellsOwner, admin, createdAt);
    }

    public boolean isOwnedBy(UUID player) {
        return owner.equals(Objects.requireNonNull(player, "player"));
    }
}
