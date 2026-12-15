package com.uxplima.shop.adapter.outbound.store;

import java.sql.PreparedStatement;
import java.sql.SQLException;

import com.uxplima.shop.application.port.StockKey;

final class Keys {

    private Keys() {}

    static void bind(PreparedStatement statement, StockKey key) throws SQLException {
        statement.setString(1, key.section().value());
        statement.setString(2, key.line().value());
        statement.setString(3, Rows.textOf(key.direction()));
        statement.setString(4, Rows.idText(key.player()));
    }
}
