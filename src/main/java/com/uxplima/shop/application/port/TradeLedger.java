package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.StockCount;
import com.uxplima.shop.domain.Trade;

public interface TradeLedger {

    record CounterUpdate(StockKey key, StockCount count) {

        public CounterUpdate {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(count, "count");
        }
    }

    record PriceUpdate(SectionId section, LineId line, DynamicPrices.Held held) {

        public PriceUpdate {
            Objects.requireNonNull(section, "section");
            Objects.requireNonNull(line, "line");
            Objects.requireNonNull(held, "held");
        }
    }

    Trade commitCatalogue(Trade trade, List<CounterUpdate> counters, Optional<PriceUpdate> price);

    Trade commitShop(Trade trade, ShopOffer offer);
}
