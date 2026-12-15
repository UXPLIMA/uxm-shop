package com.uxplima.shop.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record CatalogueLine(
        SectionId section,
        LineId id,
        int order,
        LineKind kind,
        ItemDefinition icon,
        Localised name,
        Localised description,
        Optional<Money> buy,
        Optional<Money> sell,
        CurrencyId currency,
        MatchMode match,
        StockLimits buyStock,
        StockLimits sellStock,
        Optional<PriceBand> band,
        Optional<Money> floor,
        Optional<Money> ceiling,
        Optional<String> permission,
        List<String> conditions,
        List<String> actions) {

    public CatalogueLine {
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(buy, "buy");
        Objects.requireNonNull(sell, "sell");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(buyStock, "buyStock");
        Objects.requireNonNull(sellStock, "sellStock");
        Objects.requireNonNull(band, "band");
        Objects.requireNonNull(floor, "floor");
        Objects.requireNonNull(ceiling, "ceiling");
        Objects.requireNonNull(permission, "permission");
        conditions = List.copyOf(Objects.requireNonNull(conditions, "conditions"));
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        if (kind.isTradable() && buy.isEmpty() && sell.isEmpty()) {
            throw new IllegalArgumentException("the line " + id + " names neither a buy price nor a sell price");
        }
        if (kind instanceof LineKind.Command && sell.isPresent()) {
            throw new IllegalArgumentException("the line " + id + " runs a command, so it cannot be sold back");
        }
        for (Optional<Money> price : List.of(buy, sell)) {
            if (price.isPresent() && !price.get().currency().equals(currency)) {
                throw new IllegalArgumentException("the line " + id + " prices in two currencies");
            }
        }
        if (buy.isPresent() && sell.isPresent() && sell.get().isMoreThan(buy.get())) {
            throw new IllegalArgumentException("the line " + id + " pays more than it charges, which is free money");
        }
    }

    public boolean canBuy() {
        return buy.isPresent();
    }

    public boolean canSell() {
        return sell.isPresent();
    }

    public boolean allows(Direction direction) {
        return direction == Direction.BUY ? canBuy() : canSell();
    }

    public Optional<Money> priceFor(Direction direction) {
        return direction == Direction.BUY ? buy : sell;
    }

    public StockLimits stockFor(Direction direction) {
        return direction == Direction.BUY ? buyStock : sellStock;
    }

    public Optional<ItemDefinition> sold() {
        return kind instanceof LineKind.Product product ? Optional.of(product.sold()) : Optional.empty();
    }
}
