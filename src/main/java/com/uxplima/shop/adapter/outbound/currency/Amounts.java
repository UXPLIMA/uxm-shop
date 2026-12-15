package com.uxplima.shop.adapter.outbound.currency;

import java.math.BigDecimal;
import java.util.Objects;

import com.uxplima.shop.domain.Money;

final class Amounts {

    static final int NOT_WHOLE = -1;

    private Amounts() {}

    static int whole(Money amount) {
        Objects.requireNonNull(amount, "amount");
        BigDecimal value = amount.amount();
        if (value.stripTrailingZeros().scale() > 0) {
            return NOT_WHOLE;
        }
        try {
            return value.intValueExact();
        } catch (ArithmeticException tooLarge) {
            return NOT_WHOLE;
        }
    }
}
