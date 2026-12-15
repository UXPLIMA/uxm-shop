package com.uxplima.shop.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(CurrencyId currency, BigDecimal amount) implements Comparable<Money> {

    public Money {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("amount must not be negative, got: " + amount);
        }
        amount = amount.stripTrailingZeros();
        if (amount.scale() < 0) {
            amount = amount.setScale(0, RoundingMode.UNNECESSARY);
        }
    }

    public static Money of(CurrencyId currency, String amount) {
        return new Money(currency, new BigDecimal(amount));
    }

    public static Money zero(CurrencyId currency) {
        return new Money(currency, BigDecimal.ZERO);
    }

    public Money plus(Money other) {
        return new Money(currency, amount.add(sameCurrency(other).amount));
    }

    public Money minus(Money other) {
        BigDecimal left = amount.subtract(sameCurrency(other).amount);
        if (left.signum() < 0) {
            throw new IllegalArgumentException("result must not be negative: " + amount + " minus " + other.amount);
        }
        return new Money(currency, left);
    }

    public Money times(long factor) {
        if (factor < 0) {
            throw new IllegalArgumentException("factor must not be negative, got: " + factor);
        }
        return new Money(currency, amount.multiply(BigDecimal.valueOf(factor)));
    }

    public Money dividedBy(long parts) {
        if (parts < 1) {
            throw new IllegalArgumentException("parts must be at least one, got: " + parts);
        }
        return new Money(currency, amount.divide(BigDecimal.valueOf(parts), amount.scale() + 4, RoundingMode.DOWN));
    }

    public Money percent(BigDecimal rate) {
        Objects.requireNonNull(rate, "rate");
        if (rate.signum() < 0) {
            throw new IllegalArgumentException("rate must not be negative, got: " + rate);
        }
        BigDecimal hundred = BigDecimal.valueOf(100);
        return new Money(currency, amount.multiply(rate).divide(hundred, amount.scale() + 4, RoundingMode.DOWN));
    }

    public Money scaled(BigDecimal factor, int decimals, RoundingMode rounding) {
        Objects.requireNonNull(factor, "factor");
        Objects.requireNonNull(rounding, "rounding");
        if (factor.signum() < 0) {
            throw new IllegalArgumentException("factor must not be negative, got: " + factor);
        }
        if (decimals < 0) {
            throw new IllegalArgumentException("decimals must not be negative, got: " + decimals);
        }
        return new Money(currency, amount.multiply(factor).setScale(decimals, rounding));
    }

    public Money atLeast(Money floor) {
        return isAtLeast(sameCurrency(floor)) ? this : floor;
    }

    public Money atMost(Money ceiling) {
        return sameCurrency(ceiling).isAtLeast(this) ? this : ceiling;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isAtLeast(Money other) {
        return compareTo(other) >= 0;
    }

    public boolean isMoreThan(Money other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(Money other) {
        return amount.compareTo(sameCurrency(other).amount);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Money money && currency.equals(money.currency) && amount.compareTo(money.amount) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency, amount.stripTrailingZeros().toPlainString());
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currency;
    }

    private Money sameCurrency(Money other) {
        Objects.requireNonNull(other, "other");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("cannot mix " + currency + " and " + other.currency);
        }
        return other;
    }
}
