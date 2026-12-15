package com.uxplima.shop.adapter.outbound.store;

import java.util.Objects;

import com.uxplima.uxmlib.storage.sql.TxSql;

final class Sequences {

    static final String OFFER = "offer";
    static final String TRADE = "trade";

    private Sequences() {}

    static long next(TxSql sql, String table, String name) {
        Objects.requireNonNull(sql, "sql");
        Objects.requireNonNull(name, "name");
        long current = sql.queryFirst(
                        "SELECT value FROM " + table + " WHERE name = ?",
                        bind -> bind.setString(1, name),
                        row -> row.getLong("value"))
                .orElse(0L);
        long next = current + 1;
        int changed = sql.update("UPDATE " + table + " SET value = ? WHERE name = ? AND value = ?", bind -> {
            bind.setLong(1, next);
            bind.setString(2, name);
            bind.setLong(3, current);
        });
        if (changed == 0) {
            sql.update("INSERT INTO " + table + " (name, value) VALUES (?, ?)", bind -> {
                bind.setString(1, name);
                bind.setLong(2, next);
            });
        }
        return next;
    }
}
