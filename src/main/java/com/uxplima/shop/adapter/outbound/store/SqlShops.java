package com.uxplima.shop.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.RowMapper;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlShops implements Shops {

    private static final String COLUMNS =
            "id, owner, world, x, y, z, sells_to_players, buys_from_players," + " tells_owner, admin, created_at";

    private static final List<String> KEY_COLUMNS = List.of("id");

    private static final List<String> ALL_COLUMNS = List.of(
            "id",
            "owner",
            "world",
            "x",
            "y",
            "z",
            "sells_to_players",
            "buys_from_players",
            "tells_owner",
            "admin",
            "created_at");

    private final StorageSettings storage;

    private final Sql sql;
    private final Dialect dialect;

    public SqlShops(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.dialect = database.dialect();
    }

    @Override
    public Optional<PlayerShop> byId(ShopId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + COLUMNS + " FROM " + storage.table("shop") + " WHERE id = ?",
                bind -> bind.setString(1, id.toString()),
                mapper());
    }

    @Override
    public Optional<PlayerShop> at(ShopBlock block) {
        Objects.requireNonNull(block, "block");
        return sql.queryFirst(
                "SELECT " + COLUMNS + " FROM " + storage.table("shop")
                        + " WHERE world = ? AND x = ? AND y = ? AND z = ?",
                bind -> {
                    bind.setString(1, block.world());
                    bind.setInt(2, block.x());
                    bind.setInt(3, block.y());
                    bind.setInt(4, block.z());
                },
                mapper());
    }

    @Override
    public List<PlayerShop> ownedBy(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + storage.table("shop") + " WHERE owner = ? ORDER BY created_at",
                bind -> bind.setString(1, owner.toString()),
                mapper());
    }

    @Override
    public int countOwnedBy(UUID owner) {
        return sql.queryFirst(
                        "SELECT COUNT(*) AS held FROM " + storage.table("shop") + " WHERE owner = ?",
                        bind -> bind.setString(1, owner.toString()),
                        row -> row.getInt("held"))
                .orElse(0);
    }

    @Override
    public List<PlayerShop> all() {
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + storage.table("shop") + " ORDER BY created_at", bind -> {}, mapper());
    }

    @Override
    public void save(PlayerShop shop) {
        Objects.requireNonNull(shop, "shop");
        sql.update(dialect.upsert(storage.table("shop"), KEY_COLUMNS, ALL_COLUMNS), bind -> {
            bind.setString(1, shop.id().toString());
            bind.setString(2, shop.owner().toString());
            bind.setString(3, shop.block().world());
            bind.setInt(4, shop.block().x());
            bind.setInt(5, shop.block().y());
            bind.setInt(6, shop.block().z());
            bind.setInt(7, Rows.flag(shop.sellsToPlayers()));
            bind.setInt(8, Rows.flag(shop.buysFromPlayers()));
            bind.setInt(9, Rows.flag(shop.tellsOwner()));
            bind.setInt(10, Rows.flag(shop.admin()));
            bind.setLong(11, shop.createdAt().toEpochMilli());
        });
    }

    @Override
    public void delete(ShopId id) {
        Objects.requireNonNull(id, "id");
        sql.update(
                "DELETE FROM " + storage.table("offer") + " WHERE shop_id = ?",
                bind -> bind.setString(1, id.toString()));
        sql.update(
                "DELETE FROM " + storage.table("staff") + " WHERE shop_id = ?",
                bind -> bind.setString(1, id.toString()));
        sql.update("DELETE FROM " + storage.table("shop") + " WHERE id = ?", bind -> bind.setString(1, id.toString()));
    }

    private static RowMapper<PlayerShop> mapper() {
        return row -> new PlayerShop(
                ShopId.of(row.getString("id")),
                UUID.fromString(row.getString("owner")),
                new ShopBlock(row.getString("world"), row.getInt("x"), row.getInt("y"), row.getInt("z")),
                Rows.flagFrom(row.getInt("sells_to_players")),
                Rows.flagFrom(row.getInt("buys_from_players")),
                Rows.flagFrom(row.getInt("tells_owner")),
                Rows.flagFrom(row.getInt("admin")),
                Instant.ofEpochMilli(row.getLong("created_at")));
    }
}
