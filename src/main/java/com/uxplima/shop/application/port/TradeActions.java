package com.uxplima.shop.application.port;

import java.util.List;
import java.util.UUID;

public interface TradeActions {

    void run(UUID player, List<String> actions, java.util.Map<String, String> placeholders);
}
