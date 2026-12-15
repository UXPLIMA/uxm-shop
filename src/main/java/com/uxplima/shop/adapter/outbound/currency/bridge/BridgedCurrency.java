package com.uxplima.shop.adapter.outbound.currency.bridge;

import java.util.Objects;

import com.uxplima.shop.adapter.outbound.currency.CurrencySpec;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.EconomyProviders;
import com.uxplima.uxmlib.condition.wallet.PlayerArguments;

public final class BridgedCurrency implements Currency {

    private final CurrencyId id;
    private final BridgedWallet wallet;
    private final String pool;
    private final boolean paysOffline;
    private final boolean isWhole;

    public BridgedCurrency(CurrencySpec.OfEconomy spec, EconomyProviders providers, System.Logger log) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(providers, "providers");
        Objects.requireNonNull(log, "log");
        this.id = spec.id();
        this.wallet = new BridgedWallet(spec.binding(), providers, PlayerArguments.ofServer(), log);
        this.pool = spec.pool();
        this.paysOffline = spec.paysOffline();
        this.isWhole = spec.isWhole();
    }

    public BridgedCurrency(CurrencyId id, BridgedWallet wallet, String pool, boolean paysOffline, boolean isWhole) {
        this.id = Objects.requireNonNull(id, "id");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.paysOffline = paysOffline;
        this.isWhole = isWhole;
    }

    @Override
    public CurrencyId id() {
        return id;
    }

    @Override
    public boolean isReady() {
        return wallet.reaches(pool);
    }

    @Override
    public boolean paysOffline() {
        return paysOffline;
    }

    @Override
    public boolean isWhole() {
        return isWhole;
    }

    @Override
    public Money balanceOf(java.util.UUID player) {
        Objects.requireNonNull(player, "player");
        return new Money(id, wallet.balanceExact(player, pool));
    }

    @Override
    public boolean take(java.util.UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        return wallet.withdrawExact(player, pool, amount.amount());
    }

    @Override
    public boolean give(java.util.UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        return wallet.depositExact(player, pool, amount.amount());
    }
}
