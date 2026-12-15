package com.uxplima.shop.adapter.outbound.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.config.HoconConfig;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public final class MoneyText {

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private static final String ONE = "1";

    private final Map<String, CurrencyDisplay> byCurrency;
    private final CurrencyDisplay fallback;

    public MoneyText(Map<String, CurrencyDisplay> byCurrency, CurrencyDisplay fallback) {
        this.byCurrency = Map.copyOf(Objects.requireNonNull(byCurrency, "byCurrency"));
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    public static MoneyText read(HoconConfig config) {
        return read(config, "");
    }

    public static MoneyText read(HoconConfig config, String surface) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(surface, "surface");
        Map<String, CurrencyDisplay> read = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("currencies").childrenMap().entrySet()) {
            ConfigurationNode base = entry.getValue().node("display");
            CurrencyDisplay written = display(base, CurrencyDisplay.plain());
            if (!surface.isEmpty()) {
                written = display(base.node(surface), written);
            }
            read.put(String.valueOf(entry.getKey()), written);
        }
        return new MoneyText(read, CurrencyDisplay.plain());
    }

    public String of(Money money) {
        return of(money, UnaryOperator.identity());
    }

    public String of(Money money, UnaryOperator<String> lines) {
        Objects.requireNonNull(money, "money");
        Objects.requireNonNull(lines, "lines");
        CurrencyDisplay display = byCurrency.getOrDefault(money.currency().value(), fallback);
        String written = number(money.amount(), display);
        String shape = ONE.equals(written) ? display.formatOne() : display.format();
        return lines.apply(shape)
                .replace("{amount}", written)
                .replace("{currency}", money.currency().value());
    }

    public int decimalsOf(String currency) {
        return byCurrency.getOrDefault(currency, fallback).decimals();
    }

    private static String number(BigDecimal amount, CurrencyDisplay display) {
        String sign = amount.signum() < 0 ? "-" : "";
        BigDecimal size = amount.abs();
        if (display.shortForm() && !display.suffixes().isEmpty() && size.compareTo(THOUSAND) >= 0) {
            int step = 0;
            BigDecimal left = size;
            while (step < display.suffixes().size() && left.compareTo(THOUSAND) >= 0) {
                left = left.divide(THOUSAND, 4, RoundingMode.DOWN);
                step++;
            }
            BigDecimal shown = size.divide(THOUSAND.pow(step), 1, RoundingMode.UP);
            return sign + plain(shown, display) + display.suffixes().get(step - 1);
        }
        return sign + plain(size.setScale(display.decimals(), RoundingMode.UP), display);
    }

    private static String plain(BigDecimal amount, CurrencyDisplay display) {
        BigDecimal shown = amount;
        if (display.trim() && amount.stripTrailingZeros().scale() <= 0) {
            shown = amount.setScale(0, RoundingMode.UNNECESSARY);
        }
        if (shown.scale() < 0) {
            shown = shown.setScale(0);
        }
        String written = shown.toPlainString();
        int at = written.indexOf('.');
        String whole = at < 0 ? written : written.substring(0, at);
        String fraction = at < 0 ? "" : written.substring(at + 1);
        String grouped = group(whole, display.thousands());
        return fraction.isEmpty() ? grouped : grouped + display.point() + fraction;
    }

    private static String group(String digits, String separator) {
        if (separator.isEmpty() || digits.length() <= 3) {
            return digits;
        }
        StringBuilder built = new StringBuilder(digits.length() + digits.length() / 3);
        int lead = digits.length() % 3;
        if (lead > 0) {
            built.append(digits, 0, lead);
        }
        for (int at = lead; at < digits.length(); at += 3) {
            if (built.length() > 0) {
                built.append(separator);
            }
            built.append(digits, at, at + 3);
        }
        return built.toString();
    }

    private static CurrencyDisplay display(ConfigurationNode node, CurrencyDisplay under) {
        List<String> suffixes = suffixes(node.node("short-suffixes"), under.suffixes());
        String format = text(node, "format", under.format());
        String one = node.node("format").virtual() ? under.formatOne() : format;
        return new CurrencyDisplay(
                format,
                text(node, "format-one", one),
                node.node("decimals").getInt(under.decimals()),
                node.node("trim").getBoolean(under.trim()),
                text(node, "thousands", under.thousands()),
                text(node, "point", under.point()),
                node.node("short").getBoolean(under.shortForm()),
                suffixes);
    }

    private static List<String> suffixes(ConfigurationNode node, List<String> fallback) {
        if (node.virtual() || node.childrenList().isEmpty()) {
            return fallback;
        }
        List<String> read = new java.util.ArrayList<>();
        for (ConfigurationNode written : node.childrenList()) {
            @Nullable String one = written.getString();
            if (one != null) {
                read.add(one);
            }
        }
        return read.isEmpty() ? fallback : List.copyOf(read);
    }

    private static String text(ConfigurationNode node, String key, String fallback) {
        return Objects.requireNonNullElse(node.node(key).getString(fallback), fallback);
    }
}
