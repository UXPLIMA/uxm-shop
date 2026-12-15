package com.uxplima.shop.adapter.outbound.currency;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;

import com.uxplima.shop.adapter.outbound.currency.bridge.BridgedCurrency;
import com.uxplima.shop.adapter.outbound.currency.treasury.TreasuryCurrency;
import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.uxmlib.condition.wallet.EconomyProviders;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BuiltCurrencies {

    private static final String TREASURY = "Treasury";

    private BuiltCurrencies() {}

    public static List<Currency> from(
            List<CurrencySpec> specs,
            Items items,
            OnlinePlayers players,
            Scheduler scheduler,
            EconomyProviders economies,
            PlaceholderCurrency.Reader placeholders,
            PlaceholderCurrency.Console console,
            KnownPlayers known,
            System.Logger log) {
        Objects.requireNonNull(specs, "specs");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(players, "players");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(economies, "economies");
        Objects.requireNonNull(placeholders, "placeholders");
        Objects.requireNonNull(console, "console");
        Objects.requireNonNull(known, "known");
        Objects.requireNonNull(log, "log");

        List<Currency> built = new ArrayList<>();
        for (CurrencySpec spec : specs) {
            switch (spec) {
                case CurrencySpec.OfItem item -> {
                    Optional<Material> material = items.byName(item.material());
                    if (material.isEmpty()) {
                        log.log(
                                System.Logger.Level.WARNING,
                                "The {0} currency names the item {1}, and this server has no such item."
                                        + " That currency stays off.",
                                item.id(),
                                item.material());
                        continue;
                    }
                    built.add(new ItemCurrency(item.id(), material.get(), players, scheduler));
                }
                case CurrencySpec.OfExperience experience ->
                    built.add(new ExperienceCurrency(experience.id(), experience.unit(), players, scheduler));
                case CurrencySpec.OfEconomy economy -> built.add(new BridgedCurrency(economy, economies, log));
                case CurrencySpec.OfPlaceholder asked ->
                    built.add(new PlaceholderCurrency(asked, placeholders, console, known));
                case CurrencySpec.OfTreasury treasury -> {
                    try {
                        built.add(new TreasuryCurrency(
                                treasury.id(),
                                treasury.named(),
                                () -> economies.service(TREASURY, TreasuryCurrency.PROVIDER),
                                treasury.waitFor(),
                                log));
                    } catch (LinkageError missing) {
                        log.log(
                                System.Logger.Level.WARNING,
                                "The {0} currency is a Treasury currency, and this server cannot load the"
                                        + " Treasury API. That currency stays off.",
                                treasury.id());
                    }
                }
            }
        }
        return List.copyOf(built);
    }
}
