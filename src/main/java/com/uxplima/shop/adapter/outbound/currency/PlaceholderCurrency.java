package com.uxplima.shop.adapter.outbound.currency;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.condition.action.NameFill;

public final class PlaceholderCurrency implements Currency {

    public interface Reader {

        boolean isReady();

        Optional<String> read(UUID player, String placeholder);
    }

    @FunctionalInterface
    public interface Console {
        boolean run(String line);
    }

    private final CurrencyId id;
    private final CurrencySpec.OfPlaceholder spec;
    private final Reader reader;
    private final Console console;
    private final KnownPlayers players;

    public PlaceholderCurrency(CurrencySpec.OfPlaceholder spec, Reader reader, Console console, KnownPlayers players) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.id = spec.id();
        this.reader = Objects.requireNonNull(reader, "reader");
        this.console = Objects.requireNonNull(console, "console");
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public CurrencyId id() {
        return id;
    }

    @Override
    public boolean isReady() {
        return reader.isReady();
    }

    @Override
    public boolean paysOffline() {
        return spec.paysOffline();
    }

    @Override
    public boolean isWhole() {
        return spec.whole();
    }

    @Override
    public Money balanceOf(UUID player) {
        Objects.requireNonNull(player, "player");
        return new Money(
                id,
                reader.read(player, spec.placeholder()).flatMap(this::number).orElse(BigDecimal.ZERO));
    }

    @Override
    public boolean take(UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        if (!balanceOf(player).isAtLeast(amount)) {
            return false;
        }
        return send(spec.take(), player, amount);
    }

    @Override
    public boolean give(UUID player, Money amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        return send(spec.give(), player, amount);
    }

    private boolean send(String template, UUID player, Money amount) {
        boolean namesThePlayer = NameFill.TOKENS.stream().anyMatch(template::contains);
        Optional<String> named = namesThePlayer
                ? players.nameOf(player).flatMap(name -> NameFill.into(template, name))
                : Optional.of(template);
        if (named.isEmpty()) {
            return false;
        }
        String line = named.get()
                .replace("{uuid}", player.toString())
                .replace("{amount}", amount.amount().toPlainString());
        return console.run(line);
    }

    private Optional<BigDecimal> number(String answered) {
        String bare = answered.trim();
        if (!spec.thousands().isEmpty()) {
            bare = bare.replace(spec.thousands(), "");
        }
        try {
            return Optional.of(new BigDecimal(bare));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }
}
