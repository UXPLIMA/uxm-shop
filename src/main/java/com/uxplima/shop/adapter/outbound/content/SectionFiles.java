package com.uxplima.shop.adapter.outbound.content;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.shop.domain.Catalogue;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.LineKind;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.PlayerQuota;
import com.uxplima.shop.domain.PriceBand;
import com.uxplima.shop.domain.Rotation;
import com.uxplima.shop.domain.Section;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.ServerStock;
import com.uxplima.shop.domain.StockLimits;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class SectionFiles {

    public record Loaded(Catalogue catalogue, List<String> problems) {

        public Loaded {
            Objects.requireNonNull(catalogue, "catalogue");
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    private SectionFiles() {}

    public static Loaded load(Path folder, CurrencyId defaultCurrency) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(defaultCurrency, "defaultCurrency");
        List<Section> sections = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return new Loaded(Catalogue.empty(), List.of());
        }
        for (Path file : filesIn(folder, problems)) {
            String name = file.getFileName().toString().replace(".conf", "");
            try {
                sections.add(section(name, HoconConfig.load(file), defaultCurrency));
            } catch (RuntimeException unreadable) {
                problems.add("The section file " + name + ".conf was not read: " + unreadable.getMessage());
            }
        }
        try {
            return new Loaded(new Catalogue(sections), problems);
        } catch (RuntimeException clash) {
            problems.add("The catalogue was not built: " + clash.getMessage());
            return new Loaded(Catalogue.empty(), problems);
        }
    }

    private static List<Path> filesIn(Path folder, List<String> problems) {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".conf"))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            problems.add("The section folder was not read: " + unreadable.getMessage());
            return List.of();
        }
    }

    private static Section section(String name, HoconConfig config, CurrencyId defaultCurrency) {
        SectionId id = new SectionId(name);
        ConfigurationNode root = config.root();
        CurrencyId currency =
                Nodes.optionalText(root, "currency").map(CurrencyId::new).orElse(defaultCurrency);
        List<CatalogueLine> lines = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                root.node("lines").childrenMap().entrySet()) {
            lines.add(line(id, String.valueOf(entry.getKey()), entry.getValue(), currency));
        }
        return new Section(
                id,
                root.node("order").getInt(100),
                Nodes.text(root, "menu", "section"),
                Nodes.item(root, "icon"),
                Nodes.localised(root.node("name")),
                Nodes.localised(root.node("description")),
                Nodes.optionalText(root, "permission"),
                Nodes.optionalText(root, "buy-permission"),
                Nodes.optionalText(root, "sell-permission"),
                band(root.node("band")),
                rotation(root.node("rotation")),
                lines);
    }

    private static CatalogueLine line(
            SectionId section, String name, ConfigurationNode node, CurrencyId sectionCurrency) {
        CurrencyId currency =
                Nodes.optionalText(node, "currency").map(CurrencyId::new).orElse(sectionCurrency);
        LineKind kind = kind(node);
        ItemDefinition icon = node.node("icon").virtual()
                ? kind instanceof LineKind.Product product ? product.sold() : ItemDefinition.of("paper", 1)
                : Nodes.item(node, "icon");
        return new CatalogueLine(
                section,
                new LineId(name),
                node.node("order").getInt(100),
                kind,
                icon,
                Nodes.localised(node.node("name")),
                Nodes.localised(node.node("description")),
                Nodes.money(node, "buy", currency),
                Nodes.money(node, "sell", currency),
                currency,
                MatchMode.parse(Nodes.text(node, "match", "material")),
                stock(node.node("stock").node("buy")),
                stock(node.node("stock").node("sell")),
                band(node.node("band")),
                Nodes.money(node, "floor", currency),
                Nodes.money(node, "ceiling", currency),
                Nodes.optionalText(node, "permission"),
                Nodes.lines(node.node("conditions")),
                Nodes.lines(node.node("actions")));
    }

    private static LineKind kind(ConfigurationNode node) {
        String written = Nodes.text(node, "type", "item");
        return switch (written) {
            case "item" -> new LineKind.Product(Nodes.item(node, "item"));
            case "command" -> new LineKind.Command();
            case "shortcut" -> new LineKind.Shortcut(new SectionId(Nodes.text(node, "section", "")));
            case "decoration" -> new LineKind.Decoration();
            case "blank" -> new LineKind.Blank();
            default -> throw new IllegalArgumentException("no such line type: " + written);
        };
    }

    private static Optional<PriceBand> band(ConfigurationNode node) {
        if (node.virtual() || !node.node("enabled").getBoolean(true)) {
            return Optional.empty();
        }
        PriceBand standard = PriceBand.standard();
        return Optional.of(new PriceBand(
                Nodes.decimal(node, "move-per-trade", standard.movePerTrade().toPlainString()),
                Nodes.decimal(node, "ceiling", standard.ceiling().toPlainString()),
                Nodes.decimal(node, "floor", standard.floor().toPlainString()),
                Nodes.decimal(node, "normalisation", standard.normalisation().toPlainString()),
                Nodes.duration(node, "normalisation-interval", "30m")));
    }

    private static Optional<Rotation> rotation(ConfigurationNode node) {
        if (node.virtual() || !node.node("enabled").getBoolean(true)) {
            return Optional.empty();
        }
        return Optional.of(new Rotation(node.node("size").getInt(6), Nodes.duration(node, "every", "24h")));
    }

    private static StockLimits stock(ConfigurationNode node) {
        if (node.virtual()) {
            return StockLimits.none();
        }
        Optional<ServerStock> server = Optional.empty();
        ConfigurationNode shared = node.node("server");
        if (!shared.virtual() && shared.node("enabled").getBoolean(true)) {
            server = Optional.of(new ServerStock(
                    shared.node("capacity").getInt(64),
                    shared.node("refill").getInt(64),
                    Nodes.duration(shared, "every", "1h")));
        }
        Optional<PlayerQuota> quota = Optional.empty();
        ConfigurationNode perPlayer = node.node("player");
        if (!perPlayer.virtual() && perPlayer.node("enabled").getBoolean(true)) {
            quota = Optional.of(
                    new PlayerQuota(perPlayer.node("cap").getInt(64), Nodes.duration(perPlayer, "every", "24h")));
        }
        return new StockLimits(server, quota);
    }
}
