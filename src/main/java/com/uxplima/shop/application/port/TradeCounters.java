package com.uxplima.shop.application.port;

import java.util.Optional;

import com.uxplima.shop.domain.StockCount;

public interface TradeCounters {

    Optional<StockCount> find(StockKey key);

    void clear(StockKey key);
}
