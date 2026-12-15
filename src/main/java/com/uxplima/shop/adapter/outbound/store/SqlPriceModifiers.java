package com.uxplima.shop.adapter.outbound.store;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.PriceModifiers;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.PriceModifier;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlPriceModifiers implements PriceModifiers {

    private static final List<String> KEY_COLUMNS = List.of("player", "level", "section", "line");

    private static final List<String> COLUMNS = List.of("player", "level", "section", "line", "factor");

    private final StorageSettings storage;

    private final Sql sql;
    private final Dialect dialect;

    public SqlPriceModifiers(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.dialect = database.dialect();
    }

    @Override
    public List<PriceModifier> of(UUID player) {
        Objects.requireNonNull(player, "player");
        return sql.query(
                "SELECT level, section, line, factor FROM " + storage.table("modifier") + " WHERE player = ?",
                bind -> bind.setString(1, player.toString()),
                row -> {
                    PriceModifier.Level level = PriceModifier.Level.valueOf(row.getString("level"));
                    String section = row.getString("section");
                    String line = row.getString("line");
                    return new PriceModifier(
                            level,
                            section.isEmpty() ? Optional.empty() : Optional.of(new SectionId(section)),
                            line.isEmpty() ? Optional.empty() : Optional.of(new LineId(line)),
                            new BigDecimal(row.getString("factor")));
                });
    }

    @Override
    public void set(UUID player, PriceModifier modifier) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(modifier, "modifier");
        sql.update(dialect.upsert(storage.table("modifier"), KEY_COLUMNS, COLUMNS), bind -> {
            bind.setString(1, player.toString());
            bind.setString(2, modifier.level().name());
            bind.setString(3, modifier.section().map(SectionId::value).orElse(Rows.NOTHING));
            bind.setString(4, modifier.line().map(LineId::value).orElse(Rows.NOTHING));
            bind.setString(5, modifier.factor().toPlainString());
        });
    }

    @Override
    public void clear(UUID player) {
        sql.update(
                "DELETE FROM " + storage.table("modifier") + " WHERE player = ?",
                bind -> bind.setString(1, player.toString()));
    }
}
