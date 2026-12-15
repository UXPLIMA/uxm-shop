package com.uxplima.shop.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Catalogues;
import com.uxplima.shop.application.port.DynamicPrices;
import com.uxplima.shop.application.port.MoneyPlaces;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.PriceModifiers;
import com.uxplima.shop.application.port.TradeLedger;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.DynamicPrice;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PriceBand;
import com.uxplima.shop.domain.PriceModifier;
import com.uxplima.shop.domain.Pricing;
import com.uxplima.shop.domain.Quote;
import com.uxplima.shop.domain.RankBonus;
import com.uxplima.shop.domain.ShopOffer;

public final class Prices {

    private final Catalogues catalogues;
    private final DynamicPrices dynamic;
    private final PriceModifiers modifiers;
    private final Permissions permissions;
    private final MoneyPlaces places;
    private final Supplier<Rules> rules;
    private final Supplier<Instant> clock;

    public Prices(
            Catalogues catalogues,
            DynamicPrices dynamic,
            PriceModifiers modifiers,
            Permissions permissions,
            MoneyPlaces places,
            Supplier<Rules> rules,
            Supplier<Instant> clock) {
        this.catalogues = Objects.requireNonNull(catalogues, "catalogues");
        this.dynamic = Objects.requireNonNull(dynamic, "dynamic");
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.places = Objects.requireNonNull(places, "places");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Optional<Quote> quote(UUID player, CatalogueLine line, Direction direction, int quantity) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(direction, "direction");
        Optional<Money> base = line.priceFor(direction);
        if (base.isEmpty()) {
            return Optional.empty();
        }
        Rules current = rules.get();
        return Optional.of(Pricing.quote(
                direction,
                base.get(),
                effectivePriceOf(line),
                rankFactor(player, direction),
                PriceModifier.narrowestOf(modifiers.of(player), line.section(), line.id()),
                line.floor(),
                line.ceiling(),
                taxFor(player, direction, current.catalogueTax(), current),
                quantity,
                places.decimalsOf(line.currency())));
    }

    public Optional<Quote> quote(UUID visitor, ShopOffer offer, Direction direction, int quantity) {
        Objects.requireNonNull(visitor, "visitor");
        Objects.requireNonNull(offer, "offer");
        Optional<Money> base = offer.priceFor(direction);
        if (base.isEmpty()) {
            return Optional.empty();
        }
        Rules current = rules.get();
        BigDecimal tax = permissions.has(visitor, current.taxBypass()) ? BigDecimal.ZERO : current.shopTax();
        return Optional.of(Pricing.quote(
                direction,
                base.get(),
                DynamicPrice.base(),
                BigDecimal.ONE,
                BigDecimal.ONE,
                Optional.empty(),
                Optional.empty(),
                tax,
                quantity,
                places.decimalsOf(offer.currency())));
    }

    public DynamicPrice effectivePriceOf(CatalogueLine line) {
        Optional<PriceBand> band = catalogues.current().bandOf(line);
        if (band.isEmpty()) {
            return DynamicPrice.base();
        }
        DynamicPrices.Held held =
                dynamic.find(line.section(), line.id()).orElseGet(() -> DynamicPrices.Held.base(clock.get()));
        return held.price().normalised(band.get(), windowsSince(held.normalisedAt(), band.get()));
    }

    public Optional<TradeLedger.PriceUpdate> movedBy(CatalogueLine line, Direction direction, long quantity) {
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(direction, "direction");
        Optional<PriceBand> band = catalogues.current().bandOf(line);
        if (band.isEmpty() || !band.get().moves()) {
            return Optional.empty();
        }
        DynamicPrice moved = effectivePriceOf(line).afterTrade(band.get(), direction, quantity);
        return Optional.of(
                new TradeLedger.PriceUpdate(line.section(), line.id(), new DynamicPrices.Held(moved, clock.get())));
    }

    public List<String> rankNodes() {
        List<String> nodes = new ArrayList<>();
        for (RankBonus bonus : rules.get().ranks()) {
            nodes.add(bonus.permission());
        }
        return List.copyOf(nodes);
    }

    private BigDecimal rankFactor(UUID player, Direction direction) {
        Rules current = rules.get();
        if (current.ranks().isEmpty()) {
            return BigDecimal.ONE;
        }
        return RankBonus.bestOf(current.ranks(), permissions.heldOf(player, rankNodes()), direction);
    }

    private BigDecimal taxFor(UUID player, Direction direction, BigDecimal rate, Rules current) {
        if (direction != Direction.SELL || rate.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return permissions.has(player, current.taxBypass()) ? BigDecimal.ZERO : rate;
    }

    private long windowsSince(Instant since, PriceBand band) {
        Duration passed = Duration.between(since, clock.get());
        if (passed.isNegative() || passed.isZero()) {
            return 0;
        }
        return passed.dividedBy(band.normalisationInterval());
    }
}
