package com.uxplima.shop.domain;

import java.util.Objects;
import java.util.Optional;

public record ShopOffer(
        long id,
        ShopId shop,
        StoredItem item,
        Optional<Money> buy,
        Optional<Money> sell,
        CurrencyId currency,
        MatchMode match,
        long stock,
        long wanted) {

    public ShopOffer {
        Objects.requireNonNull(shop, "shop");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(buy, "buy");
        Objects.requireNonNull(sell, "sell");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(match, "match");
        if (stock < 0) {
            throw new IllegalArgumentException("a stock must not be negative, got: " + stock);
        }
        if (wanted < 0) {
            throw new IllegalArgumentException("a wanted count must not be negative, got: " + wanted);
        }
        if (buy.isEmpty() && sell.isEmpty()) {
            throw new IllegalArgumentException("an offer that neither buys nor sells is not an offer");
        }
        for (Optional<Money> price : java.util.List.of(buy, sell)) {
            if (price.isPresent() && !price.get().currency().equals(currency)) {
                throw new IllegalArgumentException("an offer prices in one currency");
            }
        }
        if (buy.isPresent() && sell.isPresent() && sell.get().isMoreThan(buy.get())) {
            throw new IllegalArgumentException("an offer that pays more than it charges is free money");
        }
    }

    public Optional<Money> priceFor(Direction direction) {
        return direction == Direction.BUY ? buy : sell;
    }

    public long availableFor(Direction direction) {
        return direction == Direction.BUY ? stock : wanted;
    }

    public ShopOffer after(Direction direction, long quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("a quantity must not be negative, got: " + quantity);
        }
        if (quantity > availableFor(direction)) {
            throw new IllegalArgumentException("the offer holds less than " + quantity);
        }
        return direction == Direction.BUY
                ? new ShopOffer(id, shop, item, buy, sell, currency, match, stock - quantity, wanted + quantity)
                : new ShopOffer(id, shop, item, buy, sell, currency, match, stock + quantity, wanted - quantity);
    }

    public ShopOffer restockedBy(long quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("a restock must not be negative, got: " + quantity);
        }
        return new ShopOffer(id, shop, item, buy, sell, currency, match, stock + quantity, wanted);
    }

    public ShopOffer withdrawnBy(long quantity) {
        if (quantity < 0 || quantity > stock) {
            throw new IllegalArgumentException("the offer holds less than " + quantity);
        }
        return new ShopOffer(id, shop, item, buy, sell, currency, match, stock - quantity, wanted);
    }

    public ShopOffer pricedAt(Optional<Money> newBuy, Optional<Money> newSell, CurrencyId newCurrency) {
        return new ShopOffer(id, shop, item, newBuy, newSell, newCurrency, match, stock, wanted);
    }

    public ShopOffer wanting(long newWanted) {
        return new ShopOffer(id, shop, item, buy, sell, currency, match, stock, newWanted);
    }
}
