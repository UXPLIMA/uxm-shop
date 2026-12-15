package com.uxplima.shop.application.port;

import java.util.List;
import java.util.UUID;

public interface TradeConditions {

    boolean passes(UUID player, List<String> conditions);

    java.util.Optional<String> reasonFor(UUID player, List<String> conditions);
}
