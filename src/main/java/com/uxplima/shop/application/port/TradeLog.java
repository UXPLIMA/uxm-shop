package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.Trade;

public interface TradeLog {

    List<Trade> byPlayer(UUID player, Optional<Direction> direction, int limit, int offset);

    List<Trade> againstShopsOf(UUID owner, int limit);

    void clearReportOf(UUID owner);

    int deleteOlderThan(int days);
}
