package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record RankBonus(String permission, BigDecimal buy, BigDecimal sell) {

    public RankBonus {
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(buy, "buy");
        Objects.requireNonNull(sell, "sell");
        if (permission.isBlank()) {
            throw new IllegalArgumentException("a rank bonus names no permission");
        }
        if (buy.signum() <= 0 || sell.signum() <= 0) {
            throw new IllegalArgumentException("a rank multiplier of nothing makes an item free");
        }
    }

    public BigDecimal factorFor(Direction direction) {
        return direction == Direction.BUY ? buy : sell;
    }

    public static BigDecimal bestOf(List<RankBonus> bonuses, Set<String> held, Direction direction) {
        Objects.requireNonNull(bonuses, "bonuses");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(direction, "direction");
        BigDecimal best = BigDecimal.ONE;
        for (RankBonus bonus : bonuses) {
            if (!held.contains(bonus.permission())) {
                continue;
            }
            BigDecimal factor = bonus.factorFor(direction);
            boolean better = direction == Direction.BUY ? factor.compareTo(best) < 0 : factor.compareTo(best) > 0;
            if (better) {
                best = factor;
            }
        }
        return best;
    }
}
