package com.uxplima.shop.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class SqlOffers implements Offers {

    private final StorageSettings storage;

    private final Database database;
    private final Sql sql;
    private final Dialect dialect;

    public SqlOffers(Database database, StorageSettings storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.dialect = database.dialect();
    }

    @Override
    public List<ShopOffer> of(ShopId shop) {
        Objects.requireNonNull(shop, "shop");
        return sql.query(
                "SELECT " + OfferRows.COLUMNS + " FROM " + storage.table("offer") + " WHERE shop_id = ? ORDER BY id",
                bind -> bind.setString(1, shop.toString()),
                OfferRows.mapper());
    }

    @Override
    public Optional<ShopOffer> byId(long id) {
        return sql.queryFirst(
                "SELECT " + OfferRows.COLUMNS + " FROM " + storage.table("offer") + " WHERE id = ?",
                bind -> bind.setLong(1, id),
                OfferRows.mapper());
    }

    @Override
    public ShopOffer insert(ShopOffer offer) {
        Objects.requireNonNull(offer, "offer");
        return database.transaction(tx -> {
            ShopOffer written = new ShopOffer(
                    Sequences.next(tx, storage.table("sequence"), Sequences.OFFER),
                    offer.shop(),
                    offer.item(),
                    offer.buy(),
                    offer.sell(),
                    offer.currency(),
                    offer.match(),
                    offer.stock(),
                    offer.wanted());
            tx.update(
                    dialect.upsert(storage.table("offer"), OfferRows.KEY_COLUMNS, OfferRows.ALL_COLUMNS),
                    bind -> OfferRows.bind(bind, written));
            return written;
        });
    }

    @Override
    public void save(ShopOffer offer) {
        Objects.requireNonNull(offer, "offer");
        sql.update(
                dialect.upsert(storage.table("offer"), OfferRows.KEY_COLUMNS, OfferRows.ALL_COLUMNS),
                bind -> OfferRows.bind(bind, offer));
    }

    @Override
    public void delete(long id) {
        sql.update("DELETE FROM " + storage.table("offer") + " WHERE id = ?", bind -> bind.setLong(1, id));
    }

    @Override
    public List<ShopOffer> matching(ItemSignature item, int limit) {
        Objects.requireNonNull(item, "item");
        return sql.query(
                "SELECT " + OfferRows.COLUMNS + " FROM " + storage.table("offer")
                        + " WHERE material = ? ORDER BY id LIMIT ?",
                bind -> {
                    bind.setString(1, item.material());
                    bind.setInt(2, limit);
                },
                OfferRows.mapper());
    }
}
