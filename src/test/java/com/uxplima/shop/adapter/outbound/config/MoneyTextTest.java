package com.uxplima.shop.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import org.junit.jupiter.api.Test;

class MoneyTextTest {

    private static final CurrencyId COINS = new CurrencyId("coins");
    private static final MoneyText TEXT = new MoneyText(
            Map.of(), new CurrencyDisplay("{amount} coins", "{amount} coin", 2, true, ",", ".", false, List.of()));

    @Test
    void aWholeAmountDropsItsFractionOfZeros() {
        assertThat(TEXT.of(Money.of(COINS, "10"))).isEqualTo("10 coins");
    }

    @Test
    void aFractionKeepsEveryPlaceOfTheCurrency() {
        assertThat(TEXT.of(Money.of(COINS, "15631.2"))).isEqualTo("15,631.20 coins");
        assertThat(TEXT.of(Money.of(COINS, "60.12"))).isEqualTo("60.12 coins");
    }
}
