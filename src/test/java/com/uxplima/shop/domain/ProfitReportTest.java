package com.uxplima.shop.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProfitReportTest {

    private static final CurrencyId COINS = new CurrencyId("coins");

    @Test
    void aRowUpOnItsItemHasNoLoss() {
        ProfitReport.Row row = row("2340", "0");

        assertThat(row.loss()).isEqualTo(Money.zero(COINS));
        assertThat(row.net()).isEqualTo(Money.of(COINS, "2340"));
    }

    @Test
    void aRowDownOnItsItemShowsWhatItLost() {
        ProfitReport.Row row = row("100", "250");

        assertThat(row.loss()).isEqualTo(Money.of(COINS, "150"));
        assertThat(row.atALoss()).isTrue();
    }

    private static ProfitReport.Row row(String earned, String spent) {
        return new ProfitReport.Row("diamond", COINS, 9, 0, Money.of(COINS, earned), Money.of(COINS, spent));
    }
}
