package com.uxplima.shop.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.Money;

final class Rows {

    static final String NOTHING = "";

    private Rows() {}

    static String textOf(Optional<Money> money) {
        return money.map(amount -> amount.amount().toPlainString()).orElse(NOTHING);
    }

    static Optional<Money> moneyFrom(String written, CurrencyId currency) {
        return written.isEmpty() ? Optional.empty() : Optional.of(new Money(currency, new BigDecimal(written)));
    }

    static Money amountFrom(ResultSet row, String amountColumn, String currencyColumn) throws SQLException {
        return new Money(new CurrencyId(row.getString(currencyColumn)), new BigDecimal(row.getString(amountColumn)));
    }

    static String idText(Optional<UUID> id) {
        return id.map(UUID::toString).orElse(NOTHING);
    }

    static Optional<UUID> idFrom(String written) {
        return written.isEmpty() ? Optional.empty() : Optional.of(UUID.fromString(written));
    }

    static String textOf(Direction direction) {
        return direction == Direction.BUY ? "buy" : "sell";
    }

    static Direction directionFrom(String written) {
        return "buy".equals(written) ? Direction.BUY : Direction.SELL;
    }

    static int flag(boolean on) {
        return on ? 1 : 0;
    }

    static boolean flagFrom(int written) {
        return written != 0;
    }
}
