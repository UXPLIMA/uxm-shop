package com.uxplima.shop.adapter.outbound.store;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.DynamicPrices;
import com.uxplima.shop.domain.DynamicPrice;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlDynamicPrices implements DynamicPrices {

    private final StorageSettings storage;

    private final Sql sql;

    public SqlDynamicPrices(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
    }

    @Override
    public Optional<Held> find(SectionId section, LineId line) {
        Objects.requireNonNull(section, "section");
        Objects.requireNonNull(line, "line");
        return sql.queryFirst(
                "SELECT multiplier, normalised_at FROM " + storage.table("price") + " WHERE section = ? AND line = ?",
                bind -> {
                    bind.setString(1, section.value());
                    bind.setString(2, line.value());
                },
                row -> new Held(
                        new DynamicPrice(new BigDecimal(row.getString("multiplier"))),
                        Instant.ofEpochMilli(row.getLong("normalised_at"))));
    }

    @Override
    public void reset(SectionId section, LineId line) {
        sql.update("DELETE FROM " + storage.table("price") + " WHERE section = ? AND line = ?", bind -> {
            bind.setString(1, section.value());
            bind.setString(2, line.value());
        });
    }
}
