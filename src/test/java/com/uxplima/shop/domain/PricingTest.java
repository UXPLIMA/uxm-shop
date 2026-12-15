package com.uxplima.shop.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PricingTest {

    private static final CurrencyId COINS = new CurrencyId("coins");
    private static final PriceBand BAND = new PriceBand(
            new BigDecimal("0.01"),
            new BigDecimal("1.5"),
            new BigDecimal("0.5"),
            new BigDecimal("0.5"),
            Duration.ofMinutes(30));

    private static Money coins(String amount) {
        return Money.of(COINS, amount);
    }

    @Test
    void buyingRaisesThePriceAndSellingLowersItInsideTheBand() {
        DynamicPrice bought = DynamicPrice.base().afterTrade(BAND, Direction.BUY, 10);
        DynamicPrice sold = DynamicPrice.base().afterTrade(BAND, Direction.SELL, 10);

        assertThat(bought.multiplier()).isEqualByComparingTo("1.1");
        assertThat(sold.multiplier()).isEqualByComparingTo("0.9");
        assertThat(DynamicPrice.base().afterTrade(BAND, Direction.BUY, 1000).multiplier())
                .isEqualByComparingTo("1.5");
        assertThat(DynamicPrice.base().afterTrade(BAND, Direction.SELL, 1000).multiplier())
                .isEqualByComparingTo("0.5");
    }

    @Test
    void aPriceDriftsBackTowardsItsBase() {
        DynamicPrice high = new DynamicPrice(new BigDecimal("1.4"));

        assertThat(high.normalised(BAND, 1).multiplier()).isEqualByComparingTo("1.2");
        assertThat(high.normalised(BAND, 2).multiplier()).isEqualByComparingTo("1.1");
        assertThat(high.normalised(BAND, 0)).isEqualTo(high);
        assertThat(high.normalised(BAND, 100_000).isAtBase()).isTrue();
    }

    @Test
    void aBandMustHaveAFloorAboveNothing() {
        assertThatThrownBy(() -> new PriceBand(
                        BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PriceBand(
                        BigDecimal.ONE,
                        new BigDecimal("0.4"),
                        new BigDecimal("0.5"),
                        BigDecimal.ZERO,
                        Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(PriceBand.standard().moves()).isTrue();
    }

    @Test
    void aQuoteRoundsInTheHouseFavourAndTaxesTheSubtotal() {
        DynamicPrice dynamic = new DynamicPrice(new BigDecimal("1.005"));

        Quote buy = Pricing.quote(
                Direction.BUY,
                coins("10"),
                dynamic,
                BigDecimal.ONE,
                BigDecimal.ONE,
                Optional.empty(),
                Optional.empty(),
                BigDecimal.ZERO,
                3,
                2);
        Quote sell = Pricing.quote(
                Direction.SELL,
                coins("10"),
                dynamic,
                BigDecimal.ONE,
                BigDecimal.ONE,
                Optional.empty(),
                Optional.empty(),
                new BigDecimal("10"),
                3,
                2);

        assertThat(buy.unit()).isEqualTo(coins("10.05"));
        assertThat(buy.paid()).isEqualTo(coins("30.15"));
        assertThat(sell.unit()).isEqualTo(coins("10.05"));
        assertThat(sell.tax()).isEqualTo(coins("3.015"));
        assertThat(sell.received()).isEqualTo(coins("27.135"));
        assertThat(sell.isTaxed()).isTrue();
    }

    @Test
    void theFloorAndCeilingHoldTheUnitPrice() {
        Quote floored = Pricing.quote(
                Direction.SELL,
                coins("1"),
                DynamicPrice.base(),
                new BigDecimal("0.5"),
                BigDecimal.ONE,
                Optional.of(coins("0.8")),
                Optional.empty(),
                BigDecimal.ZERO,
                1,
                2);
        Quote capped = Pricing.quote(
                Direction.BUY,
                coins("1"),
                DynamicPrice.base(),
                new BigDecimal("3"),
                BigDecimal.ONE,
                Optional.empty(),
                Optional.of(coins("2")),
                BigDecimal.ZERO,
                1,
                2);

        assertThat(floored.unit()).isEqualTo(coins("0.8"));
        assertThat(capped.unit()).isEqualTo(coins("2"));
    }

    @Test
    void theBestRankBonusWinsInEachDirection() {
        List<RankBonus> bonuses = List.of(
                new RankBonus("shop.vip", new BigDecimal("0.9"), new BigDecimal("1.1")),
                new RankBonus("shop.mvp", new BigDecimal("0.8"), new BigDecimal("1.05")));
        Set<String> both = Set.of("shop.vip", "shop.mvp");

        assertThat(RankBonus.bestOf(bonuses, both, Direction.BUY)).isEqualByComparingTo("0.8");
        assertThat(RankBonus.bestOf(bonuses, both, Direction.SELL)).isEqualByComparingTo("1.1");
        assertThat(RankBonus.bestOf(bonuses, Set.of(), Direction.BUY)).isEqualByComparingTo("1");
    }

    @Test
    void theNarrowestModifierWins() {
        SectionId ores = new SectionId("ores");
        LineId diamond = new LineId("diamond");
        List<PriceModifier> held = List.of(
                PriceModifier.forEverything(new BigDecimal("2")),
                PriceModifier.forSection(ores, new BigDecimal("1.5")),
                PriceModifier.forLine(ores, diamond, new BigDecimal("1.2")));

        assertThat(PriceModifier.narrowestOf(held, ores, diamond)).isEqualByComparingTo("1.2");
        assertThat(PriceModifier.narrowestOf(held, ores, new LineId("coal"))).isEqualByComparingTo("1.5");
        assertThat(PriceModifier.narrowestOf(held, new SectionId("wood"), diamond))
                .isEqualByComparingTo("2");
        assertThat(PriceModifier.narrowestOf(List.of(), ores, diamond)).isEqualByComparingTo("1");
    }

    @Test
    void stockRefillsPerWindowPassed() {
        Instant start = Instant.parse("2026-01-01T00:00:00Z");
        Duration hour = Duration.ofHours(1);
        StockCount count = StockCount.fresh(start, hour).taking(50);

        assertThat(count.leftOf(64)).isEqualTo(14);
        assertThat(count.refilled(start.plus(Duration.ofMinutes(30)), hour, 16)).isEqualTo(count);
        StockCount refilled = count.refilled(start.plus(Duration.ofMinutes(150)), hour, 16);
        assertThat(refilled.used()).isEqualTo(18);
        assertThat(refilled.windowEndsAt()).isEqualTo(start.plus(Duration.ofHours(3)));
        assertThat(count.resetIfDue(start.plus(hour), hour).used()).isZero();
        assertThat(count.remainingAt(start.plus(Duration.ofMinutes(45)))).isEqualTo(Duration.ofMinutes(15));
    }
}
