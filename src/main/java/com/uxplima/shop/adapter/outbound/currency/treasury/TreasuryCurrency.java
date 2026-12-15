package com.uxplima.shop.adapter.outbound.currency.treasury;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import me.lokka30.treasury.api.economy.EconomyProvider;
import me.lokka30.treasury.api.economy.account.PlayerAccount;
import me.lokka30.treasury.api.economy.response.EconomySubscriber;
import me.lokka30.treasury.api.economy.transaction.EconomyTransactionInitiator;

public final class TreasuryCurrency implements Currency {

    public static final String PROVIDER = "me.lokka30.treasury.api.economy.EconomyProvider";

    private final CurrencyId id;
    private final String named;
    private final Supplier<Optional<Object>> provider;
    private final Duration waitFor;
    private final System.Logger log;

    public TreasuryCurrency(
            CurrencyId id, String named, Supplier<Optional<Object>> provider, Duration waitFor, System.Logger log) {
        this.id = Objects.requireNonNull(id, "id");
        this.named = Objects.requireNonNull(named, "named").trim();
        this.provider = Objects.requireNonNull(provider, "provider");
        this.waitFor = Objects.requireNonNull(waitFor, "waitFor");
        this.log = Objects.requireNonNull(log, "log");
        if (waitFor.isNegative() || waitFor.isZero()) {
            throw new IllegalArgumentException("the treasury currency " + id + " must wait longer than nothing");
        }
    }

    @Override
    public CurrencyId id() {
        return id;
    }

    @Override
    public boolean isReady() {
        return currency().isPresent();
    }

    @Override
    public boolean paysOffline() {
        return true;
    }

    @Override
    public boolean isWhole() {
        return currency().map(currency -> currency.getPrecision() == 0).orElse(false);
    }

    @Override
    public Money balanceOf(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            Optional<me.lokka30.treasury.api.economy.currency.Currency> currency = currency();
            if (currency.isEmpty()) {
                return Money.zero(id);
            }
            Optional<PlayerAccount> account = account(player);
            if (account.isEmpty()) {
                return Money.zero(id);
            }
            me.lokka30.treasury.api.economy.currency.Currency held = currency.get();
            PlayerAccount owner = account.get();
            BigDecimal has = this.<BigDecimal>answer(subscriber -> owner.retrieveBalance(held, subscriber));
            return has == null ? Money.zero(id) : new Money(id, has);
        } catch (RuntimeException | LinkageError unreachable) {
            log.log(
                    System.Logger.Level.WARNING,
                    "The " + id + " currency could not be read from Treasury.",
                    unreachable);
            return Money.zero(id);
        }
    }

    @Override
    public boolean take(UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        return move(player, amount, true);
    }

    @Override
    public boolean give(UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        return move(player, amount, false);
    }

    private boolean move(UUID player, Money amount, boolean away) {
        try {
            Optional<me.lokka30.treasury.api.economy.currency.Currency> currency = currency();
            if (currency.isEmpty()) {
                return false;
            }
            Optional<PlayerAccount> account = account(player);
            if (account.isEmpty()) {
                return false;
            }
            me.lokka30.treasury.api.economy.currency.Currency held = currency.get();
            PlayerAccount owner = account.get();
            if (away) {
                BigDecimal has = this.<BigDecimal>answer(subscriber -> owner.retrieveBalance(held, subscriber));
                if (has == null || has.compareTo(amount.amount()) < 0) {
                    return false;
                }
            }
            EconomyTransactionInitiator<?> asked =
                    EconomyTransactionInitiator.createInitiator(EconomyTransactionInitiator.Type.PLAYER, player);
            if (away) {
                this.<BigDecimal>answer(subscriber -> owner.withdrawBalance(amount.amount(), asked, held, subscriber));
            } else {
                this.<BigDecimal>answer(subscriber -> owner.depositBalance(amount.amount(), asked, held, subscriber));
            }
            return true;
        } catch (RuntimeException | LinkageError unreachable) {
            return refuse("The " + id + " currency could not move money through Treasury.", unreachable);
        }
    }

    private Optional<PlayerAccount> account(UUID player) {
        try {
            Optional<EconomyProvider> found = treasury();
            if (found.isEmpty()) {
                return Optional.empty();
            }
            EconomyProvider treasury = found.get();
            Boolean known = this.<Boolean>answer(subscriber -> treasury.hasPlayerAccount(player, subscriber));
            return Optional.ofNullable(
                    Boolean.TRUE.equals(known)
                            ? this.<PlayerAccount>answer(
                                    subscriber -> treasury.retrievePlayerAccount(player, subscriber))
                            : this.<PlayerAccount>answer(
                                    subscriber -> treasury.createPlayerAccount(player, subscriber)));
        } catch (RuntimeException | LinkageError unreachable) {
            log.log(
                    System.Logger.Level.WARNING,
                    "The " + id + " currency could not read a Treasury account.",
                    unreachable);
            return Optional.empty();
        }
    }

    private Optional<me.lokka30.treasury.api.economy.currency.Currency> currency() {
        try {
            Optional<EconomyProvider> found = treasury();
            if (found.isEmpty()) {
                return Optional.empty();
            }
            EconomyProvider treasury = found.get();
            return named.isEmpty() ? Optional.of(treasury.getPrimaryCurrency()) : treasury.findCurrency(named);
        } catch (RuntimeException | LinkageError unreachable) {
            log.log(
                    System.Logger.Level.WARNING,
                    "The " + id + " currency could not be read from Treasury.",
                    unreachable);
            return Optional.empty();
        }
    }

    private Optional<EconomyProvider> treasury() {
        Optional<Object> found = provider.get();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return found.filter(EconomyProvider.class::isInstance).map(EconomyProvider.class::cast);
    }

    private <T> T answer(Consumer<EconomySubscriber<T>> call) {
        CompletableFuture<T> asked = EconomySubscriber.asFuture(call);
        try {
            return asked.get(waitFor.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("the wait for Treasury was interrupted", stopped);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException unanswered) {
            throw new IllegalStateException("Treasury did not answer in " + waitFor, unanswered);
        }
    }

    private boolean refuse(String what, Throwable why) {
        log.log(System.Logger.Level.WARNING, what, why);
        return false;
    }
}
