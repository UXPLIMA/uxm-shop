package com.uxplima.shop.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.shop.application.port.DynamicPrices;
import com.uxplima.shop.application.port.PriceModifiers;
import com.uxplima.shop.application.port.StockKey;
import com.uxplima.shop.application.port.TradeCounters;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.PriceModifier;
import com.uxplima.shop.domain.SectionId;

public final class OperatorPrices {

    private final PriceModifiers modifiers;
    private final DynamicPrices prices;
    private final TradeCounters counters;

    public OperatorPrices(PriceModifiers modifiers, DynamicPrices prices, TradeCounters counters) {
        this.modifiers = Objects.requireNonNull(modifiers, "modifiers");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.counters = Objects.requireNonNull(counters, "counters");
    }

    public void modifyEverything(UUID player, BigDecimal factor) {
        modifiers.set(player, PriceModifier.forEverything(factor));
    }

    public void modifySection(UUID player, SectionId section, BigDecimal factor) {
        modifiers.set(player, PriceModifier.forSection(section, factor));
    }

    public void modifyLine(UUID player, SectionId section, LineId line, BigDecimal factor) {
        modifiers.set(player, PriceModifier.forLine(section, line, factor));
    }

    public void clearModifiers(UUID player) {
        modifiers.clear(player);
    }

    public void resetPrice(SectionId section, LineId line) {
        prices.reset(section, line);
    }

    public void resetServerStock(SectionId section, LineId line, Direction direction) {
        counters.clear(StockKey.ofServer(section, line, direction));
    }

    public void resetQuota(UUID player, SectionId section, LineId line, Direction direction) {
        counters.clear(StockKey.ofPlayer(player, section, line, direction));
    }
}
