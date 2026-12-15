package com.uxplima.shop.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Currencies;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.application.port.OwnerNotices;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.ShopWatcher;
import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.application.port.TradeLedger;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.Quote;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.Trade;
import com.uxplima.shop.domain.TradeSubject;

public final class ShopTrade {

    private final Shops shops;
    private final Offers offers;
    private final Prices prices;
    private final Currencies currencies;
    private final Inventories inventories;
    private final Permissions permissions;
    private final TradeLedger ledger;
    private final OwnerNotices notices;
    private final ShopWatcher watcher;
    private final Supplier<Rules> rules;
    private final Supplier<Instant> clock;

    public ShopTrade(
            Shops shops,
            Offers offers,
            Prices prices,
            Currencies currencies,
            Inventories inventories,
            Permissions permissions,
            TradeLedger ledger,
            OwnerNotices notices,
            ShopWatcher watcher,
            Supplier<Rules> rules,
            Supplier<Instant> clock) {
        this.shops = Objects.requireNonNull(shops, "shops");
        this.offers = Objects.requireNonNull(offers, "offers");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.notices = Objects.requireNonNull(notices, "notices");
        this.watcher = Objects.requireNonNull(watcher, "watcher");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public TradeOutcome run(UUID visitor, long offerId, Direction direction, int quantity) {
        Objects.requireNonNull(visitor, "visitor");
        Objects.requireNonNull(direction, "direction");
        if (quantity < 1) {
            throw new IllegalArgumentException("a trade moves at least one item, got: " + quantity);
        }
        Optional<ShopOffer> found = offers.byId(offerId);
        if (found.isEmpty()) {
            return new TradeOutcome.UnknownLine();
        }
        ShopOffer offer = found.get();
        Optional<PlayerShop> shop = shops.byId(offer.shop());
        if (shop.isEmpty()) {
            return new TradeOutcome.UnknownLine();
        }
        if (shop.get().isOwnedBy(visitor)) {
            return new TradeOutcome.OwnShop();
        }
        if (!shop.get().allows(direction) || offer.priceFor(direction).isEmpty()) {
            return new TradeOutcome.WrongDirection();
        }
        String material = offer.item().signature().material();
        Rules current = rules.get();
        if (current.isBlacklisted(material) && !permissions.has(visitor, current.bypassNodeFor(material))) {
            return new TradeOutcome.Blacklisted(material);
        }
        if (!shop.get().admin() && offer.availableFor(direction) < quantity) {
            return new TradeOutcome.OutOfStock(offer.availableFor(direction));
        }
        Optional<Currency> money = currencies.byId(offer.currency());
        if (money.isEmpty()) {
            return new TradeOutcome.CurrencyNotReady(offer.currency());
        }
        Optional<Quote> quote = prices.quote(visitor, offer, direction, quantity);
        if (quote.isEmpty()) {
            return new TradeOutcome.WrongDirection();
        }
        return direction == Direction.BUY
                ? buy(visitor, shop.get(), offer, quote.get(), money.get(), quantity)
                : sell(visitor, shop.get(), offer, quote.get(), money.get(), quantity);
    }

    private TradeOutcome buy(
            UUID visitor, PlayerShop shop, ShopOffer offer, Quote quote, Currency money, int quantity) {
        Money balance = money.balanceOf(visitor);
        if (!balance.isAtLeast(quote.paid())) {
            return new TradeOutcome.CannotAfford(quote.paid(), balance);
        }
        if (!inventories.hasRoomForStored(visitor, offer.item(), quantity)) {
            return new TradeOutcome.NoRoom();
        }
        if (!money.take(visitor, quote.paid())) {
            return new TradeOutcome.RolledBack("payment");
        }
        if (!shop.admin() && !money.give(shop.owner(), quote.received())) {
            money.give(visitor, quote.paid());
            return new TradeOutcome.RolledBack("owner-payment");
        }
        if (!inventories.giveStored(visitor, offer.item(), quantity)) {
            if (!shop.admin()) {
                money.take(shop.owner(), quote.received());
            }
            money.give(visitor, quote.paid());
            return new TradeOutcome.RolledBack("delivery");
        }
        commit(visitor, shop, offer, quote, Direction.BUY, quantity);
        return new TradeOutcome.Done(quote, offer.item().signature().material());
    }

    private TradeOutcome sell(
            UUID visitor, PlayerShop shop, ShopOffer offer, Quote quote, Currency money, int quantity) {
        if (!shop.admin() && !money.balanceOf(shop.owner()).isAtLeast(quote.paid())) {
            return new TradeOutcome.OwnerCannotAfford(quote.paid());
        }
        if (inventories.count(visitor, offer.item().signature(), offer.match()) < quantity) {
            return new TradeOutcome.NothingToTrade(offer.match());
        }
        if (!inventories.takeStored(visitor, offer.item(), offer.match(), quantity)) {
            return new TradeOutcome.NothingToTrade(offer.match());
        }
        if (!shop.admin() && !money.take(shop.owner(), quote.paid())) {
            inventories.giveStored(visitor, offer.item(), quantity);
            return new TradeOutcome.RolledBack("owner-payment");
        }
        if (!money.give(visitor, quote.received())) {
            if (!shop.admin()) {
                money.give(shop.owner(), quote.paid());
            }
            inventories.giveStored(visitor, offer.item(), quantity);
            return new TradeOutcome.RolledBack("payment");
        }
        commit(visitor, shop, offer, quote, Direction.SELL, quantity);
        return new TradeOutcome.Done(quote, offer.item().signature().material());
    }

    private void commit(
            UUID visitor, PlayerShop shop, ShopOffer offer, Quote quote, Direction direction, int quantity) {
        Trade trade = Trade.of(
                clock.get(),
                visitor,
                Optional.of(shop.owner()),
                direction,
                new TradeSubject.OfShop(shop.id(), offer.id()),
                offer.item().signature().material(),
                quantity,
                direction == Direction.BUY ? quote.received() : quote.paid());
        ledger.commitShop(trade, shop.admin() ? offer : offer.after(direction, quantity));
        watcher.changed(shop.id());
        if (shop.tellsOwner()) {
            notices.tell(
                    shop.owner(),
                    visitor,
                    offer.item().signature().material(),
                    quantity,
                    direction == Direction.BUY ? quote.received() : quote.paid(),
                    direction == Direction.BUY);
        }
    }
}
