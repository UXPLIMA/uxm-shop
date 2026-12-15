package com.uxplima.shop.adapter.outbound.store;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.TradeLog;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.Trade;
import com.uxplima.shop.domain.TradeSubject;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.RowMapper;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlTradeLog implements TradeLog {

    private static final String COLUMNS = "id, at_ms, player, counterparty, direction, subject_kind,"
            + " subject_first, subject_last, material, quantity, amount, currency";

    private final StorageSettings storage;

    private final Sql sql;

    public SqlTradeLog(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
    }

    @Override
    public List<Trade> byPlayer(UUID player, Optional<Direction> direction, int limit, int offset) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(direction, "direction");
        String where = direction.isPresent() ? " AND direction = ?" : "";
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + storage.table("trade") + " WHERE player = ?" + where
                        + " ORDER BY at_ms DESC, id DESC LIMIT ? OFFSET ?",
                bind -> {
                    int at = 1;
                    bind.setString(at++, player.toString());
                    if (direction.isPresent()) {
                        bind.setString(at++, Rows.textOf(direction.get()));
                    }
                    bind.setInt(at++, limit);
                    bind.setInt(at, offset);
                },
                mapper());
    }

    @Override
    public List<Trade> againstShopsOf(UUID owner, int limit) {
        Objects.requireNonNull(owner, "owner");
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + storage.table("trade") + " WHERE counterparty = ? AND reported = 0"
                        + " ORDER BY at_ms DESC, id DESC LIMIT ?",
                bind -> {
                    bind.setString(1, owner.toString());
                    bind.setInt(2, limit);
                },
                mapper());
    }

    @Override
    public void clearReportOf(UUID owner) {
        sql.update(
                "UPDATE " + storage.table("trade") + " SET reported = 1 WHERE counterparty = ?",
                bind -> bind.setString(1, owner.toString()));
    }

    @Override
    public int deleteOlderThan(int days) {
        if (days < 1) {
            return 0;
        }
        long before = Instant.now().minus(Duration.ofDays(days)).toEpochMilli();
        return sql.update(
                "DELETE FROM " + storage.table("trade") + " WHERE at_ms < ?", bind -> bind.setLong(1, before));
    }

    private static RowMapper<Trade> mapper() {
        return row -> new Trade(
                row.getLong("id"),
                Instant.ofEpochMilli(row.getLong("at_ms")),
                UUID.fromString(row.getString("player")),
                Rows.idFrom(row.getString("counterparty")),
                Rows.directionFrom(row.getString("direction")),
                subjectOf(row.getString("subject_kind"), row.getString("subject_first"), row.getString("subject_last")),
                row.getString("material"),
                row.getInt("quantity"),
                Rows.amountFrom(row, "amount", "currency"));
    }

    private static TradeSubject subjectOf(String kind, String first, String last) {
        if ("shop".equals(kind)) {
            return new TradeSubject.OfShop(ShopId.of(first), Long.parseLong(last));
        }
        return new TradeSubject.OfCatalogue(new SectionId(first), new LineId(last));
    }
}
