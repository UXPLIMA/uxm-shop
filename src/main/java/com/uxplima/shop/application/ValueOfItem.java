package com.uxplima.shop.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.Quote;

public final class ValueOfItem {

    public record Worth(CatalogueLine line, Optional<Quote> buy, Optional<Quote> sell, int carried) {}

    private final CatalogueMatcher matcher;
    private final Prices prices;
    private final Inventories inventories;

    public ValueOfItem(CatalogueMatcher matcher, Prices prices, Inventories inventories) {
        this.matcher = Objects.requireNonNull(matcher, "matcher");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    public Optional<Worth> ofHand(UUID player) {
        Objects.requireNonNull(player, "player");
        return inventories.inHand(player).flatMap(held -> of(player, held.signature()));
    }

    public Optional<Worth> of(UUID player, ItemSignature item) {
        Optional<CatalogueLine> selling = matcher.lineFor(item, Direction.SELL);
        Optional<CatalogueLine> buying = matcher.lineFor(item, Direction.BUY);
        Optional<CatalogueLine> line = selling.isPresent() ? selling : buying;
        if (line.isEmpty()) {
            return Optional.empty();
        }
        CatalogueLine found = line.get();
        return Optional.of(new Worth(
                found,
                prices.quote(player, found, Direction.BUY, 1),
                prices.quote(player, found, Direction.SELL, 1),
                inventories.count(player, item, found.match())));
    }
}
