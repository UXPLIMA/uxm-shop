package com.uxplima.shop.adapter.outbound.currency;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.shop.application.port.Currencies;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.condition.Wallet;
import org.jspecify.annotations.Nullable;

public final class CurrencyWallet implements Wallet {

    private final Currencies currencies;

    public CurrencyWallet(Currencies currencies) {
        this.currencies = Objects.requireNonNull(currencies, "currencies");
    }

    @Override
    public double balance(@Nullable Player player, String currency) {
        Objects.requireNonNull(currency, "currency");
        if (player == null) {
            return 0;
        }
        return find(currency)
                .map(found -> found.balanceOf(player.getUniqueId()).amount().doubleValue())
                .orElse(0d);
    }

    @Override
    public boolean withdraw(@Nullable Player player, String currency, double amount) {
        return move(player, currency, amount, Currency::take);
    }

    @Override
    public boolean deposit(@Nullable Player player, String currency, double amount) {
        return move(player, currency, amount, Currency::give);
    }

    private boolean move(@Nullable Player player, String currency, double amount, Movement movement) {
        Objects.requireNonNull(currency, "currency");
        if (amount <= 0) {
            return player != null;
        }
        if (player == null) {
            return false;
        }
        Optional<Currency> found = find(currency);
        if (found.isEmpty()) {
            return false;
        }
        Currency using = found.get();
        Optional<Money> sum = amountIn(using, amount);
        return sum.isPresent() && movement.move(using, player.getUniqueId(), sum.get());
    }

    private static Optional<Money> amountIn(Currency currency, double amount) {
        BigDecimal sum = BigDecimal.valueOf(amount);
        if (currency.isWhole() && sum.stripTrailingZeros().scale() > 0) {
            return Optional.empty();
        }
        return Optional.of(new Money(currency.id(), sum));
    }

    private Optional<Currency> find(String currency) {
        if (currency.isEmpty()) {
            Currency preferred = currencies.preferred();
            return preferred.isReady() ? Optional.of(preferred) : Optional.empty();
        }
        CurrencyId id;
        try {
            id = new CurrencyId(currency);
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
        return currencies.byId(id);
    }

    @FunctionalInterface
    private interface Movement {
        boolean move(Currency currency, java.util.UUID player, Money amount);
    }
}
