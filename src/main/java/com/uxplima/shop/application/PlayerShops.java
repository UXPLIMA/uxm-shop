package com.uxplima.shop.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.BuildGuard;
import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.ShopStaff;
import com.uxplima.shop.application.port.ShopWatcher;
import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;

public final class PlayerShops {

    private final Shops shops;
    private final Offers offers;
    private final ShopStaff staff;
    private final Permissions permissions;
    private final Inventories inventories;
    private final BuildGuard guard;
    private final Supplier<Rules> rules;
    private final Supplier<Instant> clock;
    private final ShopWatcher watcher;

    public PlayerShops(
            Shops shops,
            Offers offers,
            ShopStaff staff,
            Permissions permissions,
            Inventories inventories,
            BuildGuard guard,
            Supplier<Rules> rules,
            Supplier<Instant> clock,
            ShopWatcher watcher) {
        this.shops = Objects.requireNonNull(shops, "shops");
        this.offers = Objects.requireNonNull(offers, "offers");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.watcher = Objects.requireNonNull(watcher, "watcher");
    }

    public ShopOutcome open(UUID owner, ShopBlock block) {
        return open(owner, block, false);
    }

    public ShopOutcome open(UUID owner, ShopBlock block, boolean admin) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(block, "block");
        if (shops.at(block).isPresent()) {
            return new ShopOutcome.AlreadyAShop();
        }
        if (!guard.mayOpenAt(owner, block)) {
            return new ShopOutcome.NotYourLand();
        }
        Rules current = rules.get();
        int limit = permissions.numberUnder(owner, current.shopLimitPrefix(), current.shopLimitDefault());
        if (!admin && ownShopsOf(owner) >= limit) {
            return new ShopOutcome.TooManyShops(limit);
        }
        PlayerShop opened = PlayerShop.opened(ShopId.fresh(), owner, block, admin, clock.get());
        shops.save(opened);
        watcher.changed(opened.id());
        return new ShopOutcome.Opened(opened);
    }

    public ShopOutcome close(UUID actor, ShopId id) {
        Optional<PlayerShop> found = shops.byId(id);
        if (found.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!found.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        long returned = 0;
        for (ShopOffer offer : offers.of(id)) {
            if (offer.stock() > 0 && inventories.giveStored(actor, offer.item(), (int) Math.min(offer.stock(), 2304))) {
                returned += Math.min(offer.stock(), 2304);
            }
        }
        shops.delete(id);
        watcher.closed(id);
        return new ShopOutcome.Closed(returned);
    }

    public ShopOutcome set(UUID actor, ShopId id, Switch which, boolean on) {
        Optional<PlayerShop> found = shops.byId(id);
        if (found.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!found.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        PlayerShop shop = found.get();
        shops.save(
                switch (which) {
                    case SELLS -> shop.withSellsToPlayers(on);
                    case BUYS -> shop.withBuysFromPlayers(on);
                    case TELLS -> shop.withTellsOwner(on);
                });
        watcher.changed(id);
        return new ShopOutcome.SwitchSet(which, on);
    }

    public enum Switch {
        SELLS,
        BUYS,
        TELLS
    }

    public ShopOutcome addStaff(UUID actor, ShopId id, UUID helper) {
        Optional<PlayerShop> found = shops.byId(id);
        if (found.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!found.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        staff.add(id, helper);
        return new ShopOutcome.StaffAdded(helper);
    }

    public ShopOutcome removeStaff(UUID actor, ShopId id, UUID helper) {
        Optional<PlayerShop> found = shops.byId(id);
        if (found.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!found.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        staff.remove(id, helper);
        return new ShopOutcome.StaffRemoved(helper);
    }

    private int ownShopsOf(UUID owner) {
        int held = 0;
        for (PlayerShop shop : shops.ownedBy(owner)) {
            if (!shop.admin()) {
                held++;
            }
        }
        return held;
    }

    public Optional<PlayerShop> at(ShopBlock block) {
        return shops.at(Objects.requireNonNull(block, "block"));
    }

    public List<PlayerShop> ownedBy(UUID owner) {
        return shops.ownedBy(owner);
    }

    public List<PlayerShop> all() {
        return shops.all();
    }
}
