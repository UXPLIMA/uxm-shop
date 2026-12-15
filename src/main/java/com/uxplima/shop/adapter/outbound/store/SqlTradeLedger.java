package com.uxplima.shop.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.TradeLedger;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.Trade;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlTradeLedger implements TradeLedger {

    private static final List<String> COUNTER_KEYS = List.of("section", "line", "direction", "player");

    private static final List<String> COUNTER_COLUMNS =
            List.of("section", "line", "direction", "player", "used", "window_ends_at");

    private static final List<String> PRICE_KEYS = List.of("section", "line");

    private static final List<String> PRICE_COLUMNS = List.of("section", "line", "multiplier", "normalised_at");

    private final StorageSettings storage;

    private final Database database;
    private final Dialect dialect;

    public SqlTradeLedger(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.database = Objects.requireNonNull(database, "database");
        this.dialect = database.dialect();
    }

    @Override
    public Trade commitCatalogue(Trade trade, List<CounterUpdate> counters, Optional<PriceUpdate> price) {
        Objects.requireNonNull(trade, "trade");
        Objects.requireNonNull(counters, "counters");
        Objects.requireNonNull(price, "price");
        return database.transaction(tx -> {
            for (CounterUpdate update : counters) {
                tx.update(dialect.upsert(storage.table("counter"), COUNTER_KEYS, COUNTER_COLUMNS), bind -> {
                    Keys.bind(bind, update.key());
                    bind.setInt(5, update.count().used());
                    bind.setLong(6, update.count().windowEndsAt().toEpochMilli());
                });
            }
            price.ifPresent(update ->
                    tx.update(dialect.upsert(storage.table("price"), PRICE_KEYS, PRICE_COLUMNS), bind -> {
                        bind.setString(1, update.section().value());
                        bind.setString(2, update.line().value());
                        bind.setString(3, update.held().price().multiplier().toPlainString());
                        bind.setLong(4, update.held().normalisedAt().toEpochMilli());
                    }));
            return write(tx, trade);
        });
    }

    @Override
    public Trade commitShop(Trade trade, ShopOffer offer) {
        Objects.requireNonNull(trade, "trade");
        Objects.requireNonNull(offer, "offer");
        return database.transaction(tx -> {
            tx.update(
                    dialect.upsert(storage.table("offer"), OfferRows.KEY_COLUMNS, OfferRows.ALL_COLUMNS),
                    bind -> OfferRows.bind(bind, offer));
            return write(tx, trade);
        });
    }

    private Trade write(TxSql tx, Trade trade) {
        long id = Sequences.next(tx, storage.table("sequence"), Sequences.TRADE);
        tx.update(
                "INSERT INTO " + storage.table("trade") + " (id, at_ms, player, counterparty, direction, subject_kind,"
                        + " subject_first, subject_last, material, quantity, amount, currency, reported)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)",
                bind -> {
                    bind.setLong(1, id);
                    bind.setLong(2, trade.at().toEpochMilli());
                    bind.setString(3, trade.player().toString());
                    bind.setString(4, Rows.idText(trade.counterparty()));
                    bind.setString(5, Rows.textOf(trade.direction()));
                    bind.setString(6, trade.subject().kind());
                    bind.setString(7, trade.subject().first());
                    bind.setString(8, trade.subject().second());
                    bind.setString(9, trade.material());
                    bind.setInt(10, trade.quantity());
                    bind.setString(11, trade.amount().amount().toPlainString());
                    bind.setString(12, trade.amount().currency().value());
                });
        return new Trade(
                id,
                trade.at(),
                trade.player(),
                trade.counterparty(),
                trade.direction(),
                trade.subject(),
                trade.material(),
                trade.quantity(),
                trade.amount());
    }
}
