package com.uxplima.shop.domain;

import java.util.Objects;
import java.util.Optional;

public record StockLimits(Optional<ServerStock> server, Optional<PlayerQuota> perPlayer) {

    public StockLimits {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(perPlayer, "perPlayer");
    }

    public static StockLimits none() {
        return new StockLimits(Optional.empty(), Optional.empty());
    }

    public static StockLimits ofServer(ServerStock stock) {
        return new StockLimits(Optional.of(stock), Optional.empty());
    }

    public static StockLimits ofPlayer(PlayerQuota quota) {
        return new StockLimits(Optional.empty(), Optional.of(quota));
    }

    public boolean counts() {
        return server.isPresent() || perPlayer.isPresent();
    }
}
