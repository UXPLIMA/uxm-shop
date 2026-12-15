package com.uxplima.shop.adapter.outbound;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.shop.application.Rules;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.HologramStructure;
import com.uxplima.shop.domain.RankBonus;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public final class PluginSettings {

    private static final String[] OPERATOR_LISTS = {"shop.ranks"};

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Holograms(
            boolean enabled,
            double range,
            Duration refresh,
            Duration frame,
            double heightAbove,
            HologramStructure structure,
            HologramStructure adminStructure) {

        public Holograms {
            Objects.requireNonNull(refresh, "refresh");
            Objects.requireNonNull(frame, "frame");
            Objects.requireNonNull(structure, "structure");
            Objects.requireNonNull(adminStructure, "adminStructure");
            if (range <= 0) {
                throw new IllegalArgumentException("a hologram is drawn at some distance, got: " + range);
            }
            if (refresh.isNegative() || refresh.isZero()) {
                throw new IllegalArgumentException("a refresh interval must be longer than nothing");
            }
            if (frame.isNegative() || frame.isZero()) {
                throw new IllegalArgumentException("a frame interval must be longer than nothing");
            }
        }
    }

    public record Effects(
            List<String> bought,
            List<String> sold,
            List<String> taxed,
            List<String> cannotAfford,
            List<String> outOfStock,
            List<String> quotaReached,
            List<String> noRoom) {

        public Effects {
            bought = List.copyOf(Objects.requireNonNull(bought, "bought"));
            sold = List.copyOf(Objects.requireNonNull(sold, "sold"));
            taxed = List.copyOf(Objects.requireNonNull(taxed, "taxed"));
            cannotAfford = List.copyOf(Objects.requireNonNull(cannotAfford, "cannotAfford"));
            outOfStock = List.copyOf(Objects.requireNonNull(outOfStock, "outOfStock"));
            quotaReached = List.copyOf(Objects.requireNonNull(quotaReached, "quotaReached"));
            noRoom = List.copyOf(Objects.requireNonNull(noRoom, "noRoom"));
        }
    }

    public record Snapshot(
            LanguageSettings language,
            StorageSettings database,
            Rules rules,
            CurrencyId defaultCurrency,
            Holograms holograms,
            Duration containerMemory,
            int logDays,
            boolean editorEnabled,
            Effects effects) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(database, "database");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(defaultCurrency, "defaultCurrency");
            Objects.requireNonNull(holograms, "holograms");
            Objects.requireNonNull(containerMemory, "containerMemory");
            Objects.requireNonNull(effects, "effects");
            if (logDays < 0) {
                throw new IllegalArgumentException("a retention must not be negative, got: " + logDays);
            }
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }
    }

    private final Path file;

    private volatile Snapshot current;

    private final List<Runnable> afterReload = new ArrayList<>();

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        ConfigurationNode root = config.root();
        return new Snapshot(
                language(config),
                database(config),
                rules(root),
                new CurrencyId(config.getString("shop.default-currency", "coins")),
                holograms(root.node("player-shops").node("hologram")),
                Durations.parse(config.getString("player-shops.container-memory", "30s")),
                config.getInt("log.keep-days", 30),
                config.getBoolean("editor.enabled", true),
                effects(config));
    }

    private static StorageSettings database(HoconConfig config) {
        return StorageSettings.read(config, "storage", "shop.db", "uxmshop_");
    }

    private static Rules rules(ConfigurationNode root) {
        ConfigurationNode shop = root.node("shop");
        ConfigurationNode shops = root.node("player-shops");
        return new Rules(
                decimal(shop.node("tax"), "percent", "0"),
                decimal(shops.node("tax"), "percent", "0"),
                text(shop.node("tax"), "bypass", "uxmshop.bypass.tax"),
                ranks(shop.node("ranks")),
                blacklist(root.node("blacklist")),
                text(root.node("blacklist"), "bypass", "uxmshop.bypass.blacklist"),
                shops.node("limit").getInt(3),
                text(shops, "limit-permission", "uxmshop.shops"),
                shops.node("offers").getInt(27),
                shop.node("sell-all-limit").getInt(2304));
    }

    private static List<RankBonus> ranks(ConfigurationNode node) {
        List<RankBonus> bonuses = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            ConfigurationNode rank = entry.getValue();
            bonuses.add(new RankBonus(
                    text(rank, "permission", "uxmshop.rank." + entry.getKey()),
                    decimal(rank, "buy", "1"),
                    decimal(rank, "sell", "1")));
        }
        return List.copyOf(bonuses);
    }

    private static Set<String> blacklist(ConfigurationNode node) {
        Set<String> materials = new LinkedHashSet<>();
        for (ConfigurationNode written : node.node("materials").childrenList()) {
            String material = written.getString();
            if (material != null && !material.isBlank()) {
                materials.add(material.trim());
            }
        }
        return Set.copyOf(materials);
    }

    private static Holograms holograms(ConfigurationNode node) {
        return new Holograms(
                node.node("enabled").getBoolean(true),
                node.node("range").getDouble(16.0),
                Durations.parse(text(node, "refresh", "5m")),
                Durations.parse(text(node, "frame", "500ms")),
                node.node("height").getDouble(1.4),
                new HologramStructure(lines(node.node("lines"))),
                new HologramStructure(lines(node.node("admin-lines"))));
    }

    private static List<String> lines(ConfigurationNode node) {
        List<String> written = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String line = child.getString();
            if (line != null) {
                written.add(line);
            }
        }
        return List.copyOf(written);
    }

    private static BigDecimal decimal(ConfigurationNode node, String key, String fallback) {
        return new BigDecimal(text(node, key, fallback));
    }

    private static String text(ConfigurationNode node, String key, String fallback) {
        return Objects.requireNonNullElse(node.node(key).getString(fallback), fallback)
                .trim();
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }

    private static Effects effects(HoconConfig config) {
        return new Effects(
                readActions(config, "bought", List.of("[message] @shop.bought", SALE_SOUND)),
                readActions(config, "sold", List.of("[message] @shop.sold", SALE_SOUND)),
                readActions(config, "taxed", List.of("[message] @shop.tax")),
                readActions(config, "cannot-afford", refusal("@shop.cannot-afford")),
                readActions(config, "out-of-stock", refusal("@shop.out-of-stock")),
                readActions(config, "quota-reached", refusal("@shop.quota-reached")),
                readActions(config, "no-room", refusal("@shop.no-room")));
    }

    private static final String SALE_SOUND = "[sound] entity.experience_orb.pickup 0.7 1.2";

    private static List<String> refusal(String words) {
        return List.of("[message] " + words, "[sound] block.note_block.bass 1 0.7");
    }

    private static List<String> readActions(HoconConfig config, String name, List<String> shipped) {
        if (config.nodeAt("effects", name).virtual()) {
            return shipped;
        }
        return List.copyOf(config.getList("effects." + name, String.class));
    }
}
