package com.uxplima.shop.adapter.outbound.currency;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.condition.wallet.EconomyBinding;
import com.uxplima.uxmlib.config.HoconConfig;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public final class ConfiguredCurrencies {

    private static final String CALLER = "uxmShop";

    private ConfiguredCurrencies() {}

    public static List<CurrencySpec> read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        List<CurrencySpec> read = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("currencies").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            if (!entry.getValue().node("enabled").getBoolean(true)) {
                continue;
            }
            read.add(one(id, entry.getValue()));
        }
        if (read.isEmpty()) {
            throw new IllegalArgumentException("currencies.conf names no currency that is turned on");
        }
        read.sort(Comparator.comparingInt(CurrencySpec::order)
                .thenComparing(spec -> spec.id().value()));
        return List.copyOf(read);
    }

    private static CurrencySpec one(String name, ConfigurationNode node) {
        CurrencyId id = new CurrencyId(name);
        int order = node.node("order").getInt(1000);
        String type = text(node, "type", "").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "item" -> new CurrencySpec.OfItem(id, order, text(node, "material", ""));
            case "experience" -> new CurrencySpec.OfExperience(id, order, unit(id, text(node, "unit", "points")));
            case "vault" -> economy(id, order, node, Economies.vault(), false);
            case "vaultunlocked" -> economy(id, order, node, Economies.vaultUnlocked(CALLER), false);
            case "playerpoints" -> economy(id, order, node, Economies.playerPoints(), true);
            case "ecobits" -> economy(id, order, node, Economies.ecoBits(), false);
            case "treasury" ->
                new CurrencySpec.OfTreasury(
                        id, order, text(node, "currency-name", ""), Durations.parse(text(node, "wait-for", "10s")));
            case "placeholder" -> placeholder(id, order, node);
            case "bridge" ->
                economy(id, order, node, binding(id, node), node.node("whole").getBoolean(false));
            case "" -> throw new IllegalArgumentException("the currency " + id + " names no type");
            default -> throw new IllegalArgumentException("the currency " + id + " has an unknown type: " + type);
        };
    }

    private static CurrencySpec.OfPlaceholder placeholder(CurrencyId id, int order, ConfigurationNode node) {
        return new CurrencySpec.OfPlaceholder(
                id,
                order,
                required(id, node, "placeholder"),
                required(id, node, "take"),
                required(id, node, "give"),
                text(node, "thousands", ""),
                node.node("pays-offline").getBoolean(true),
                node.node("whole").getBoolean(false));
    }

    private static ExperienceCurrency.Unit unit(CurrencyId id, String written) {
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "levels" -> ExperienceCurrency.Unit.LEVELS;
            case "points" -> ExperienceCurrency.Unit.POINTS;
            default ->
                throw new IllegalArgumentException(
                        "the currency " + id + " must count levels or points, not: " + written);
        };
    }

    private static CurrencySpec.OfEconomy economy(
            CurrencyId id, int order, ConfigurationNode node, EconomyBinding binding, boolean whole) {
        return new CurrencySpec.OfEconomy(
                id,
                order,
                binding,
                text(node, "currency-name", ""),
                node.node("pays-offline").getBoolean(true),
                node.node("whole").getBoolean(whole));
    }

    private static EconomyBinding binding(CurrencyId id, ConfigurationNode node) {
        return new EconomyBinding(
                required(id, node, "plugin"),
                required(id, node, "class"),
                access(id, text(node, "access", "service")),
                node.node("accessor").getString(),
                required(id, node, "balance"),
                required(id, node, "take"),
                required(id, node, "give"),
                argument(id, text(node, "argument", "offline-player")),
                answer(id, text(node, "answer", "boolean")),
                pools(id, node),
                new EconomyBinding.Calls(
                        node.node("take-negates").getBoolean(false),
                        node.node("naming").getString()));
    }

    private static EconomyBinding.Pools pools(CurrencyId id, ConfigurationNode node) {
        @Nullable String holder = node.node("currency-class").getString();
        @Nullable String lookup = node.node("currency-lookup").getString();
        @Nullable String written = node.node("currencies").getString();
        if (written == null) {
            if (holder != null && lookup != null) {
                return EconomyBinding.Pools.byObject(holder, lookup);
            }
            return node.node("currency-name").getString() == null
                    ? EconomyBinding.Pools.one()
                    : EconomyBinding.Pools.byName();
        }
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "one" -> EconomyBinding.Pools.one();
            case "by-name" -> EconomyBinding.Pools.byName();
            case "by-object" ->
                EconomyBinding.Pools.byObject(
                        required(id, node, "currency-class"), required(id, node, "currency-lookup"));
            default ->
                throw new IllegalArgumentException("the currency " + id
                        + " must hold its currencies as one, by-name or by-object, not: " + written);
        };
    }

    private static EconomyBinding.Access access(CurrencyId id, String written) {
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "service" -> EconomyBinding.Access.SERVICE;
            case "static" -> EconomyBinding.Access.STATIC;
            case "plugin" -> EconomyBinding.Access.PLUGIN;
            case "class" -> EconomyBinding.Access.CLASS;
            default ->
                throw new IllegalArgumentException("the currency " + id
                        + " must reach its plugin by service, static, plugin or class, not: " + written);
        };
    }

    private static EconomyBinding.Argument argument(CurrencyId id, String written) {
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "offline-player" -> EconomyBinding.Argument.OFFLINE_PLAYER;
            case "player-id" -> EconomyBinding.Argument.PLAYER_ID;
            case "player-name" -> EconomyBinding.Argument.PLAYER_NAME;
            default ->
                throw new IllegalArgumentException("the currency " + id
                        + " must pass the player as offline-player, player-id or player-name," + " not: " + written);
        };
    }

    private static EconomyBinding.Answer answer(CurrencyId id, String written) {
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "boolean" -> EconomyBinding.Answer.BOOLEAN;
            case "vault-response" -> EconomyBinding.Answer.VAULT_RESPONSE;
            case "nothing" -> EconomyBinding.Answer.NOTHING;
            default ->
                throw new IllegalArgumentException("the currency " + id
                        + " must read its answer as boolean, vault-response or nothing," + " not: " + written);
        };
    }

    private static String required(CurrencyId id, ConfigurationNode node, String key) {
        String written = text(node, key, "");
        if (written.isBlank()) {
            throw new IllegalArgumentException("the currency " + id + " needs " + key);
        }
        return written;
    }

    private static String text(ConfigurationNode node, String key, String fallback) {
        return Objects.requireNonNullElse(node.node(key).getString(fallback), fallback)
                .trim();
    }
}
