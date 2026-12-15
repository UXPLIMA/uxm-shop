package com.uxplima.shop.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.shop.application.port.ShopStaff;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlShopStaff implements ShopStaff {

    private static final List<String> KEY_COLUMNS = List.of("shop_id", "player");

    private final StorageSettings storage;

    private final Sql sql;
    private final Dialect dialect;

    public SqlShopStaff(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.dialect = database.dialect();
    }

    @Override
    public List<UUID> membersOf(ShopId shop) {
        Objects.requireNonNull(shop, "shop");
        return sql.query(
                "SELECT player FROM " + storage.table("staff") + " WHERE shop_id = ?",
                bind -> bind.setString(1, shop.toString()),
                row -> UUID.fromString(row.getString("player")));
    }

    @Override
    public boolean isStaff(ShopId shop, UUID player) {
        Objects.requireNonNull(shop, "shop");
        Objects.requireNonNull(player, "player");
        return sql.queryFirst(
                        "SELECT 1 AS found FROM " + storage.table("staff") + " WHERE shop_id = ? AND player = ?",
                        bind -> {
                            bind.setString(1, shop.toString());
                            bind.setString(2, player.toString());
                        },
                        row -> row.getInt("found"))
                .isPresent();
    }

    @Override
    public void add(ShopId shop, UUID player) {
        sql.update(dialect.upsert(storage.table("staff"), KEY_COLUMNS, KEY_COLUMNS), bind -> {
            bind.setString(1, shop.toString());
            bind.setString(2, player.toString());
        });
    }

    @Override
    public void remove(ShopId shop, UUID player) {
        sql.update("DELETE FROM " + storage.table("staff") + " WHERE shop_id = ? AND player = ?", bind -> {
            bind.setString(1, shop.toString());
            bind.setString(2, player.toString());
        });
    }
}
