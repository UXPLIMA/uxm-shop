package com.uxplima.shop.application;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Catalogues;
import com.uxplima.shop.application.port.Currencies;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.Signatures;
import com.uxplima.shop.application.port.TradeActions;
import com.uxplima.shop.application.port.TradeConditions;
import com.uxplima.shop.application.port.TradeLedger;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Quote;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.Trade;
import com.uxplima.shop.domain.TradeSubject;

public final class CatalogueTrade {

    private final Catalogues catalogues;
    private final Prices prices;
    private final StockKeeper stock;
    private final Currencies currencies;
    private final Inventories inventories;
    private final Permissions permissions;
    private final TradeConditions conditions;
    private final TradeActions actions;
    private final TradeLedger ledger;
    private final Signatures signatures;
    private final Supplier<Rules> rules;
    private final Supplier<Instant> clock;

    public CatalogueTrade(
            Catalogues catalogues,
            Prices prices,
            StockKeeper stock,
            Currencies currencies,
            Inventories inventories,
            Permissions permissions,
            TradeConditions conditions,
            TradeActions actions,
            TradeLedger ledger,
            Signatures signatures,
            Supplier<Rules> rules,
            Supplier<Instant> clock) {
        this.catalogues = Objects.requireNonNull(catalogues, "catalogues");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.conditions = Objects.requireNonNull(conditions, "conditions");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.signatures = Objects.requireNonNull(signatures, "signatures");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public TradeOutcome run(UUID player, SectionId section, LineId line, Direction direction, int quantity) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(direction, "direction");
        if (quantity < 1) {
            throw new IllegalArgumentException("a trade moves at least one item, got: " + quantity);
        }
        Optional<CatalogueLine> found = catalogues.current().line(section, line);
        if (found.isEmpty()) {
            return new TradeOutcome.UnknownLine();
        }
        return run(player, found.get(), direction, quantity);
    }

    public TradeOutcome run(UUID player, CatalogueLine line, Direction direction, int quantity) {
        Optional<TradeOutcome> refused = refusal(player, line, direction, quantity);
        if (refused.isPresent()) {
            return refused.get();
        }
        Optional<Currency> money = currencies.byId(line.currency());
        if (money.isEmpty()) {
            return new TradeOutcome.CurrencyNotReady(line.currency());
        }
        Optional<Quote> quote = prices.quote(player, line, direction, quantity);
        if (quote.isEmpty()) {
            return new TradeOutcome.WrongDirection();
        }
        return direction == Direction.BUY
                ? buy(player, line, quote.get(), money.get(), quantity)
                : sell(player, line, quote.get(), money.get(), quantity);
    }

    private Optional<TradeOutcome> refusal(UUID player, CatalogueLine line, Direction direction, int quantity) {
        if (!line.kind().isTradable() || !line.allows(direction)) {
            return Optional.of(new TradeOutcome.WrongDirection());
        }
        Optional<String> node = line.permission();
        if (node.isPresent() && !permissions.has(player, node.get())) {
            return Optional.of(new TradeOutcome.NoPermission(node.get()));
        }
        Optional<String> perSection =
                catalogues.current().section(line.section()).flatMap(section -> section.permissionFor(direction));
        if (perSection.isPresent() && !permissions.has(player, perSection.get())) {
            return Optional.of(new TradeOutcome.NoPermission(perSection.get()));
        }
        String material = materialOf(line);
        Rules current = rules.get();
        if (current.isBlacklisted(material) && !permissions.has(player, current.bypassNodeFor(material))) {
            return Optional.of(new TradeOutcome.Blacklisted(material));
        }
        if (!conditions.passes(player, line.conditions())) {
            return Optional.of(new TradeOutcome.ConditionFailed(
                    conditions.reasonFor(player, line.conditions()).orElse("")));
        }
        StockKeeper.Availability available = stock.availableOf(player, line, direction);
        return available.allows(quantity) ? Optional.empty() : Optional.of(outOfAllowance(available));
    }

    private TradeOutcome outOfAllowance(StockKeeper.Availability available) {
        return available.perPlayer()
                ? new TradeOutcome.QuotaReached(available.cap(), available.until())
                : new TradeOutcome.OutOfStock(available.left());
    }

    private TradeOutcome buy(UUID player, CatalogueLine line, Quote quote, Currency money, int quantity) {
        Money balance = money.balanceOf(player);
        if (!balance.isAtLeast(quote.paid())) {
            return new TradeOutcome.CannotAfford(quote.paid(), balance);
        }
        Optional<ItemDefinition> item = line.sold();
        int stacks = item.map(definition -> definition.amount() * quantity).orElse(0);
        if (item.isPresent() && !inventories.hasRoomFor(player, item.get(), stacks)) {
            return new TradeOutcome.NoRoom();
        }
        if (!money.take(player, quote.paid())) {
            return new TradeOutcome.RolledBack("payment");
        }
        if (item.isPresent() && !inventories.give(player, item.get(), stacks)) {
            money.give(player, quote.paid());
            return new TradeOutcome.RolledBack("delivery");
        }
        commit(player, line, quote, Direction.BUY, quantity);
        runActions(player, line, quote, quantity);
        return new TradeOutcome.Done(quote, materialOf(line), item.isPresent() ? stacks : quantity);
    }

    private TradeOutcome sell(UUID player, CatalogueLine line, Quote quote, Currency money, int quantity) {
        Optional<ItemDefinition> item = line.sold();
        if (item.isEmpty()) {
            return new TradeOutcome.WrongDirection();
        }
        int stacks = item.get().amount() * quantity;
        if (inventories.count(player, signatureOf(line), line.match()) < stacks) {
            return new TradeOutcome.NothingToTrade(line.match());
        }
        if (!inventories.take(player, signatureOf(line), line.match(), stacks)) {
            return new TradeOutcome.NothingToTrade(line.match());
        }
        if (!money.give(player, quote.received())) {
            inventories.give(player, item.get(), stacks);
            return new TradeOutcome.RolledBack("payment");
        }
        commit(player, line, quote, Direction.SELL, quantity);
        return new TradeOutcome.Done(quote, materialOf(line), stacks);
    }

    private void commit(UUID player, CatalogueLine line, Quote quote, Direction direction, int quantity) {
        Trade trade = Trade.of(
                clock.get(),
                player,
                Optional.empty(),
                direction,
                new TradeSubject.OfCatalogue(line.section(), line.id()),
                materialOf(line),
                quantity,
                direction == Direction.BUY ? quote.paid() : quote.received());
        ledger.commitCatalogue(
                trade, stock.updatesFor(player, line, direction, quantity), prices.movedBy(line, direction, quantity));
    }

    private void runActions(UUID player, CatalogueLine line, Quote quote, int quantity) {
        if (line.actions().isEmpty()) {
            return;
        }
        actions.run(
                player,
                line.actions(),
                Map.of(
                        "line", line.id().value(),
                        "section", line.section().value(),
                        "quantity", Integer.toString(quantity),
                        "price", quote.paid().amount().toPlainString(),
                        "currency", quote.currency().value()));
    }

    private static String materialOf(CatalogueLine line) {
        return line.sold().orElse(line.icon()).material();
    }

    private com.uxplima.shop.domain.ItemSignature signatureOf(CatalogueLine line) {
        return signatures.of(line.sold().orElse(line.icon()));
    }

    public List<String> rankNodes() {
        return prices.rankNodes();
    }
}
