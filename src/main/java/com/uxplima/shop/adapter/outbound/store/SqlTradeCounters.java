package com.uxplima.shop.adapter.outbound.store;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.StockKey;
import com.uxplima.shop.application.port.TradeCounters;
import com.uxplima.shop.domain.StockCount;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlTradeCounters implements TradeCounters {

    private final StorageSettings storage;

    private final Sql sql;

    public SqlTradeCounters(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
    }

    @Override
    public Optional<StockCount> find(StockKey key) {
        Objects.requireNonNull(key, "key");
        return sql.queryFirst(
                "SELECT used, window_ends_at FROM " + storage.table("counter")
                        + " WHERE section = ? AND line = ? AND direction = ? AND player = ?",
                bind -> Keys.bind(bind, key),
                row -> new StockCount(row.getInt("used"), Instant.ofEpochMilli(row.getLong("window_ends_at"))));
    }

    @Override
    public void clear(StockKey key) {
        Objects.requireNonNull(key, "key");
        sql.update(
                "DELETE FROM " + storage.table("counter")
                        + " WHERE section = ? AND line = ? AND direction = ? AND player = ?",
                bind -> Keys.bind(bind, key));
    }
}
