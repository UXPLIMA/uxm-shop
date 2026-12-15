package com.uxplima.shop.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.TradeLog;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ProfitReport;
import com.uxplima.shop.domain.Trade;

public final class Reports {

    public static final int PAGE = 10;

    private static final int REPORT_ROWS = 5000;

    private final TradeLog log;

    public Reports(TradeLog log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public List<Trade> pageFor(UUID player, Optional<Direction> direction, int page) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(direction, "direction");
        if (page < 1) {
            throw new IllegalArgumentException("a page starts at one, got: " + page);
        }
        return log.byPlayer(player, direction, PAGE, (page - 1) * PAGE);
    }

    public ProfitReport profitsOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return ProfitReport.of(log.againstShopsOf(owner, REPORT_ROWS));
    }

    public void clearProfitsOf(UUID owner) {
        log.clearReportOf(owner);
    }

    public int prune(int days) {
        return log.deleteOlderThan(days);
    }
}
