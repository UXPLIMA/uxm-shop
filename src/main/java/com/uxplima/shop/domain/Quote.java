package com.uxplima.shop.domain;

import java.util.Objects;

public record Quote(Direction direction, Money unit, int quantity, Money subtotal, Money tax) {

    public Quote {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(subtotal, "subtotal");
        Objects.requireNonNull(tax, "tax");
        if (quantity < 1) {
            throw new IllegalArgumentException("a quote covers at least one item, got: " + quantity);
        }
        if (!unit.currency().equals(subtotal.currency()) || !unit.currency().equals(tax.currency())) {
            throw new IllegalArgumentException("a quote is written in one currency");
        }
        if (tax.isMoreThan(subtotal)) {
            throw new IllegalArgumentException("a tax larger than the price would owe the payer money");
        }
    }

    public CurrencyId currency() {
        return unit.currency();
    }

    public Money paid() {
        return subtotal;
    }

    public Money received() {
        return subtotal.minus(tax);
    }

    public boolean isTaxed() {
        return tax.isPositive();
    }
}
