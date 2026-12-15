package com.uxplima.shop.adapter.outbound.content;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.LineKind;
import com.uxplima.shop.domain.Localised;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PlayerQuota;
import com.uxplima.shop.domain.Section;
import com.uxplima.shop.domain.ServerStock;

public final class SectionWriter {

    private static final String HEADER = "content-header.conf";

    private final Path folder;
    private final ClassLoader loader;

    public SectionWriter(Path folder, ClassLoader loader) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.loader = Objects.requireNonNull(loader, "loader");
    }

    public void write(Section section) throws IOException {
        Objects.requireNonNull(section, "section");
        Files.createDirectories(folder);
        Path file = folder.resolve(section.id().value() + ".conf");
        StringBuilder written = new StringBuilder(header());
        written.append('\n');
        written.append("order = ").append(section.order()).append('\n');
        written.append("menu = ").append(quoted(section.menu())).append('\n');
        section.permission()
                .ifPresent(node ->
                        written.append("permission = ").append(quoted(node)).append('\n'));
        section.buyPermission()
                .ifPresent(node ->
                        written.append("buy-permission = ").append(quoted(node)).append('\n'));
        section.sellPermission()
                .ifPresent(node -> written.append("sell-permission = ")
                        .append(quoted(node))
                        .append('\n'));
        written.append(localised("name", section.name(), 0));
        written.append(localised("description", section.description(), 0));
        written.append(item("icon", section.icon(), 0));
        written.append("\nlines {\n");
        for (CatalogueLine line : section.lines()) {
            written.append(line(line));
        }
        written.append("}\n");
        Files.writeString(file, written.toString(), StandardCharsets.UTF_8);
    }

    private String header() {
        try (InputStream shipped = loader.getResourceAsStream(HEADER)) {
            if (shipped == null) {
                return "";
            }
            return new String(shipped.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException unreadable) {
            return "";
        }
    }

    private static String line(CatalogueLine line) {
        StringBuilder written = new StringBuilder();
        written.append("  ").append(line.id().value()).append(" {\n");
        written.append("    order = ").append(line.order()).append('\n');
        written.append("    type = ").append(line.kind().name()).append('\n');
        if (line.kind() instanceof LineKind.Product product) {
            written.append(item("item", product.sold(), 4));
        }
        if (line.kind() instanceof LineKind.Shortcut shortcut) {
            written.append("    section = ")
                    .append(quoted(shortcut.target().value()))
                    .append('\n');
        }
        written.append(price("buy", line.buy()));
        written.append(price("sell", line.sell()));
        written.append("    currency = ")
                .append(quoted(line.currency().value()))
                .append('\n');
        written.append("    match = ").append(quoted(line.match().toText())).append('\n');
        written.append(localised("name", line.name(), 4));
        written.append(localised("description", line.description(), 4));
        line.permission()
                .ifPresent(node ->
                        written.append("    permission = ").append(quoted(node)).append('\n'));
        written.append(list("conditions", line.conditions(), 4));
        written.append(list("actions", line.actions(), 4));
        written.append(stock(line));
        written.append("  }\n");
        return written.toString();
    }

    private static String stock(CatalogueLine line) {
        if (!line.buyStock().counts() && !line.sellStock().counts()) {
            return "";
        }
        StringBuilder written = new StringBuilder("    stock {\n");
        written.append(limits("buy", line.buyStock()));
        written.append(limits("sell", line.sellStock()));
        written.append("    }\n");
        return written.toString();
    }

    private static String limits(String direction, com.uxplima.shop.domain.StockLimits limits) {
        if (!limits.counts()) {
            return "";
        }
        StringBuilder written = new StringBuilder("      " + direction + " {\n");
        Optional<ServerStock> server = limits.server();
        if (server.isPresent()) {
            written.append("        server { enabled = true, capacity = ")
                    .append(server.get().capacity())
                    .append(", refill = ")
                    .append(server.get().refill())
                    .append(", every = ")
                    .append(quoted(server.get().every().toString()))
                    .append(" }\n");
        }
        Optional<PlayerQuota> quota = limits.perPlayer();
        if (quota.isPresent()) {
            written.append("        player { enabled = true, cap = ")
                    .append(quota.get().cap())
                    .append(", every = ")
                    .append(quoted(quota.get().every().toString()))
                    .append(" }\n");
        }
        written.append("      }\n");
        return written.toString();
    }

    private static String price(String key, Optional<Money> money) {
        return money.map(amount -> "    " + key + " = " + amount.amount().toPlainString() + "\n")
                .orElse("");
    }

    private static String item(String key, ItemDefinition definition, int indent) {
        String pad = " ".repeat(indent);
        StringBuilder written = new StringBuilder(pad + key + " {\n");
        written.append(pad)
                .append("  material = ")
                .append(quoted(definition.material()))
                .append('\n');
        if (definition.amount() > 1) {
            written.append(pad)
                    .append("  amount = ")
                    .append(definition.amount())
                    .append('\n');
        }
        for (Map.Entry<String, String> field : definition.meta().entrySet()) {
            written.append(pad)
                    .append("  ")
                    .append(field.getKey())
                    .append(" = ")
                    .append(quoted(field.getValue()))
                    .append('\n');
        }
        written.append(pad).append("}\n");
        return written.toString();
    }

    private static String localised(String key, Localised written, int indent) {
        if (written.isEmpty()) {
            return "";
        }
        String pad = " ".repeat(indent);
        StringBuilder out = new StringBuilder(pad + key + " {\n");
        for (String language : written.languages()) {
            List<String> lines = written.lines(language.isEmpty() ? "" : language);
            String name = language.isEmpty() ? "any" : language;
            out.append(pad).append("  ").append(name).append(" = ");
            out.append(lines.size() == 1 ? quoted(lines.get(0)) : bracketed(lines));
            out.append('\n');
        }
        out.append(pad).append("}\n");
        return out.toString();
    }

    private static String list(String key, List<String> lines, int indent) {
        if (lines.isEmpty()) {
            return "";
        }
        return " ".repeat(indent) + key + " = " + bracketed(lines) + "\n";
    }

    private static String bracketed(List<String> lines) {
        List<String> quoted = new ArrayList<>(lines.size());
        for (String line : lines) {
            quoted.add(quoted(line));
        }
        return "[ " + String.join(", ", quoted) + " ]";
    }

    private static String quoted(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
