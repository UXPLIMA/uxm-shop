package com.uxplima.shop.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Currencies;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.ShopStaff;
import com.uxplima.shop.application.port.ShopWatcher;
import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.StoredItem;

public final class ShopStock {

    private final Shops shops;
    private final Offers offers;
    private final ShopStaff staff;
    private final Currencies currencies;
    private final Inventories inventories;
    private final Permissions permissions;
    private final Supplier<Rules> rules;
    private final ShopWatcher watcher;

    public ShopStock(
            Shops shops,
            Offers offers,
            ShopStaff staff,
            Currencies currencies,
            Inventories inventories,
            Permissions permissions,
            Supplier<Rules> rules,
            ShopWatcher watcher) {
        this.shops = Objects.requireNonNull(shops, "shops");
        this.offers = Objects.requireNonNull(offers, "offers");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.watcher = Objects.requireNonNull(watcher, "watcher");
    }

    public ShopOutcome addOffer(
            UUID actor,
            ShopId id,
            StoredItem item,
            Optional<Money> buy,
            Optional<Money> sell,
            CurrencyId currency,
            MatchMode match,
            long wanted) {
        Optional<PlayerShop> shop = shops.byId(id);
        if (shop.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!shop.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        String material = item.signature().material();
        if (rules.get().isBlacklisted(material)
                && !permissions.has(actor, rules.get().bypassNodeFor(material))) {
            return new ShopOutcome.Blacklisted(material);
        }
        Optional<ShopOutcome> currencyRefusal = refuseCurrency(currency);
        if (currencyRefusal.isPresent()) {
            return currencyRefusal.get();
        }
        int limit = rules.get().offersPerShop();
        if (offers.of(id).size() >= limit) {
            return new ShopOutcome.TooManyOffers(limit);
        }
        ShopOffer added = offers.insert(new ShopOffer(0, id, item, buy, sell, currency, match, 0, wanted));
        watcher.changed(id);
        return new ShopOutcome.OfferSaved(added);
    }

    public ShopOutcome removeOffer(UUID actor, long offerId) {
        Optional<ShopOffer> offer = offers.byId(offerId);
        if (offer.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        Optional<PlayerShop> shop = shops.byId(offer.get().shop());
        if (shop.isEmpty() || !shop.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        if (offer.get().stock() > 0) {
            ShopOutcome given =
                    withdraw(actor, offerId, (int) Math.min(offer.get().stock(), Integer.MAX_VALUE));
            if (!(given instanceof ShopOutcome.OfferSaved)) {
                return given;
            }
        }
        offers.delete(offerId);
        watcher.changed(offer.get().shop());
        return new ShopOutcome.OfferRemoved();
    }

    public ShopOutcome restock(UUID actor, long offerId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("a restock moves at least one item, got: " + quantity);
        }
        Optional<ShopOffer> offer = offers.byId(offerId);
        if (offer.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!mayWork(actor, offer.get().shop())) {
            return new ShopOutcome.NotAllowed();
        }
        ItemSignature item = offer.get().item().signature();
        int carried = inventories.count(actor, item, offer.get().match());
        if (carried < quantity) {
            return new ShopOutcome.NotEnoughItems(carried);
        }
        if (!inventories.takeStored(actor, offer.get().item(), offer.get().match(), quantity)) {
            return new ShopOutcome.NotEnoughItems(carried);
        }
        ShopOffer filled = offer.get().restockedBy(quantity);
        offers.save(filled);
        watcher.changed(filled.shop());
        return new ShopOutcome.OfferSaved(filled);
    }

    public ShopOutcome withdraw(UUID actor, long offerId, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("a withdrawal moves at least one item, got: " + quantity);
        }
        Optional<ShopOffer> offer = offers.byId(offerId);
        if (offer.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        Optional<PlayerShop> shop = shops.byId(offer.get().shop());
        if (shop.isEmpty() || !shop.get().isOwnedBy(actor)) {
            return new ShopOutcome.NotAllowed();
        }
        int taken = (int) Math.min(quantity, offer.get().stock());
        if (taken < 1) {
            return new ShopOutcome.NotEnoughItems(0);
        }
        if (!inventories.hasRoomForStored(actor, offer.get().item(), taken)) {
            return new ShopOutcome.NoRoom();
        }
        if (!inventories.giveStored(actor, offer.get().item(), taken)) {
            return new ShopOutcome.NoRoom();
        }
        ShopOffer emptied = offer.get().withdrawnBy(taken);
        offers.save(emptied);
        watcher.changed(emptied.shop());
        return new ShopOutcome.OfferSaved(emptied);
    }

    public ShopOutcome reprice(
            UUID actor, long offerId, Optional<Money> buy, Optional<Money> sell, CurrencyId currency) {
        Optional<ShopOffer> offer = offers.byId(offerId);
        if (offer.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!mayWork(actor, offer.get().shop())) {
            return new ShopOutcome.NotAllowed();
        }
        Optional<ShopOutcome> refusal = refuseCurrency(currency);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        ShopOffer priced = offer.get().pricedAt(buy, sell, currency);
        offers.save(priced);
        watcher.changed(priced.shop());
        return new ShopOutcome.OfferSaved(priced);
    }

    public ShopOutcome wanting(UUID actor, long offerId, long wanted) {
        Optional<ShopOffer> offer = offers.byId(offerId);
        if (offer.isEmpty()) {
            return new ShopOutcome.Unknown();
        }
        if (!mayWork(actor, offer.get().shop())) {
            return new ShopOutcome.NotAllowed();
        }
        ShopOffer changed = offer.get().wanting(wanted);
        offers.save(changed);
        watcher.changed(changed.shop());
        return new ShopOutcome.OfferSaved(changed);
    }

    public List<ShopOffer> of(ShopId shop) {
        return offers.of(shop);
    }

    public List<ShopOffer> search(ItemSignature item, int limit) {
        List<ShopOffer> narrowed = offers.matching(item, limit * 4);
        List<ShopOffer> found = new java.util.ArrayList<>();
        for (ShopOffer offer : narrowed) {
            if (offer.match().matches(offer.item().signature(), item) && found.size() < limit) {
                found.add(offer);
            }
        }
        return List.copyOf(found);
    }

    private boolean mayWork(UUID actor, ShopId shop) {
        Optional<PlayerShop> found = shops.byId(shop);
        return found.isPresent() && (found.get().isOwnedBy(actor) || staff.isStaff(shop, actor));
    }

    private Optional<ShopOutcome> refuseCurrency(CurrencyId currency) {
        Optional<Currency> found = currencies.byId(currency);
        if (found.isEmpty()) {
            return Optional.of(new ShopOutcome.CurrencyCannotPayAway(currency));
        }
        return found.get().paysOffline()
                ? Optional.empty()
                : Optional.of(new ShopOutcome.CurrencyCannotPayAway(currency));
    }
}
