package com.uxplima.shop.adapter.outbound.store;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.MetaField;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.StoredItem;
import com.uxplima.uxmlib.storage.sql.RowMapper;

final class OfferRows {

    static final String COLUMNS = "id, shop_id, material, item_name, item_bytes, signature, buy_price,"
            + " sell_price, currency, match_mode, stock, wanted";

    static final List<String> KEY_COLUMNS = List.of("id");

    static final List<String> ALL_COLUMNS = List.of(
            "id",
            "shop_id",
            "material",
            "item_name",
            "item_bytes",
            "signature",
            "buy_price",
            "sell_price",
            "currency",
            "match_mode",
            "stock",
            "wanted");

    private OfferRows() {}

    static void bind(PreparedStatement bind, ShopOffer offer) throws SQLException {
        ItemSignature signature = offer.item().signature();
        bind.setLong(1, offer.id());
        bind.setString(2, offer.shop().toString());
        bind.setString(3, signature.material());
        bind.setString(4, signature.field(MetaField.NAME));
        bind.setString(5, offer.item().encoded());
        bind.setString(6, SignatureText.write(signature));
        bind.setString(7, Rows.textOf(offer.buy()));
        bind.setString(8, Rows.textOf(offer.sell()));
        bind.setString(9, offer.currency().value());
        bind.setString(10, offer.match().toText());
        bind.setLong(11, offer.stock());
        bind.setLong(12, offer.wanted());
    }

    static RowMapper<ShopOffer> mapper() {
        return row -> {
            CurrencyId currency = new CurrencyId(row.getString("currency"));
            return new ShopOffer(
                    row.getLong("id"),
                    ShopId.of(row.getString("shop_id")),
                    new StoredItem(row.getString("item_bytes"), SignatureText.read(row.getString("signature"))),
                    Rows.moneyFrom(row.getString("buy_price"), currency),
                    Rows.moneyFrom(row.getString("sell_price"), currency),
                    currency,
                    MatchMode.parse(row.getString("match_mode")),
                    row.getLong("stock"),
                    row.getLong("wanted"));
        };
    }
}
