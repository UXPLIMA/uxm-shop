package com.uxplima.shop.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ProfitReport(List<Row> rows) {

    public record Row(String material, CurrencyId currency, long sold, long bought, Money earned, Money spent) {

        public Row {
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(earned, "earned");
            Objects.requireNonNull(spent, "spent");
        }

        public Money net() {
            return earned.isAtLeast(spent) ? earned.minus(spent) : Money.zero(currency);
        }

        public Money loss() {
            return spent.isMoreThan(earned) ? spent.minus(earned) : Money.zero(currency);
        }

        public boolean atALoss() {
            return spent.isMoreThan(earned);
        }
    }

    public ProfitReport {
        Objects.requireNonNull(rows, "rows");
        rows = List.copyOf(rows);
    }

    public static ProfitReport empty() {
        return new ProfitReport(List.of());
    }

    public static ProfitReport of(List<Trade> trades) {
        Objects.requireNonNull(trades, "trades");
        Map<String, Row> byKey = new LinkedHashMap<>();
        for (Trade trade : trades) {
            String key = trade.material() + "/" + trade.amount().currency();
            Row row = byKey.get(key);
            if (row == null) {
                CurrencyId currency = trade.amount().currency();
                row = new Row(trade.material(), currency, 0, 0, Money.zero(currency), Money.zero(currency));
            }
            byKey.put(key, add(row, trade));
        }
        List<Row> rows = new ArrayList<>(byKey.values());
        rows.sort(Comparator.comparing(Row::material)
                .thenComparing(row -> row.currency().value()));
        return new ProfitReport(rows);
    }

    private static Row add(Row row, Trade trade) {
        if (trade.direction() == Direction.BUY) {
            return new Row(
                    row.material(),
                    row.currency(),
                    row.sold() + trade.quantity(),
                    row.bought(),
                    row.earned().plus(trade.amount()),
                    row.spent());
        }
        return new Row(
                row.material(),
                row.currency(),
                row.sold(),
                row.bought() + trade.quantity(),
                row.earned(),
                row.spent().plus(trade.amount()));
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }
}
