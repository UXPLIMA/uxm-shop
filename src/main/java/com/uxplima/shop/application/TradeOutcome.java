package com.uxplima.shop.application;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Quote;

public sealed interface TradeOutcome {

    record Done(Quote quote, String material, int items) implements TradeOutcome {

        public Done {
            Objects.requireNonNull(quote, "quote");
            Objects.requireNonNull(material, "material");
        }

        public Done(Quote quote, String material) {
            this(quote, material, quote.quantity());
        }
    }

    record UnknownLine() implements TradeOutcome {}

    record WrongDirection() implements TradeOutcome {}

    record NoPermission(String node) implements TradeOutcome {}

    record ConditionFailed(String reason) implements TradeOutcome {}

    record Blacklisted(String material) implements TradeOutcome {}

    record OutOfStock(long available) implements TradeOutcome {}

    record QuotaReached(int cap, Duration until) implements TradeOutcome {}

    record CannotAfford(Money price, Money balance) implements TradeOutcome {}

    record OwnerCannotAfford(Money price) implements TradeOutcome {}

    record OwnShop() implements TradeOutcome {}

    record NothingToTrade(MatchMode match) implements TradeOutcome {}

    record NoRoom() implements TradeOutcome {}

    record CurrencyNotReady(CurrencyId currency) implements TradeOutcome {}

    record RolledBack(String step) implements TradeOutcome {}
}
