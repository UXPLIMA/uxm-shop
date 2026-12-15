package com.uxplima.shop.application;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.StoredItem;

public final class SellItems {

    public record Result(List<Sold> sold, List<ItemSignature> refused, Map<CurrencyId, Money> totals) {

        public record Sold(CatalogueLine line, int quantity, Money earned) {}

        public boolean isEmpty() {
            return sold.isEmpty();
        }

        public int items() {
            int count = 0;
            for (Sold one : sold) {
                count += one.quantity();
            }
            return count;
        }
    }

    private final CatalogueMatcher matcher;
    private final CatalogueTrade trade;
    private final Inventories inventories;
    private final Supplier<Rules> rules;

    public SellItems(CatalogueMatcher matcher, CatalogueTrade trade, Inventories inventories, Supplier<Rules> rules) {
        this.matcher = Objects.requireNonNull(matcher, "matcher");
        this.trade = Objects.requireNonNull(trade, "trade");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public Result sellHand(UUID player) {
        Optional<StoredItem> held = inventories.inHand(player);
        return held.isEmpty() ? empty() : sell(player, List.of(held.get().signature()));
    }

    public Result sellEverything(UUID player) {
        List<ItemSignature> distinct = new ArrayList<>();
        for (StoredItem item : inventories.contentsOf(player)) {
            if (!distinct.contains(item.signature())) {
                distinct.add(item.signature());
            }
        }
        return sell(player, distinct);
    }

    public Result sell(UUID player, List<ItemSignature> offered) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(offered, "offered");
        List<Result.Sold> sold = new ArrayList<>();
        List<ItemSignature> refused = new ArrayList<>();
        Map<CurrencyId, Money> totals = new LinkedHashMap<>();
        int left = rules.get().sellAllLimit();

        for (ItemSignature item : offered) {
            Optional<CatalogueLine> line = matcher.lineFor(item, Direction.SELL);
            if (line.isEmpty()) {
                refused.add(item);
                continue;
            }
            int wanted =
                    Math.min(left, inventories.count(player, item, line.get().match()));
            int stack = line.get().sold().orElseThrow().amount();
            int lots = wanted / stack;
            if (lots < 1) {
                refused.add(item);
                continue;
            }
            TradeOutcome outcome = trade.run(player, line.get(), Direction.SELL, lots);
            if (!(outcome instanceof TradeOutcome.Done done)) {
                refused.add(item);
                continue;
            }
            left -= lots * stack;
            sold.add(new Result.Sold(line.get(), lots * stack, done.quote().received()));
            totals.merge(done.quote().currency(), done.quote().received(), Money::plus);
            if (left <= 0) {
                break;
            }
        }
        return new Result(List.copyOf(sold), List.copyOf(refused), Map.copyOf(totals));
    }

    private static Result empty() {
        return new Result(List.of(), List.of(), Map.of());
    }
}
