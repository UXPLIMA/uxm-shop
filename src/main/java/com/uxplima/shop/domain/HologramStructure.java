package com.uxplima.shop.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record HologramStructure(List<String> lines) {

    private static final Pattern BUY = section("buy");
    private static final Pattern SELL = section("sell");
    private static final Pattern SEPARATOR = section("separator");

    public HologramStructure {
        Objects.requireNonNull(lines, "lines");
        lines = List.copyOf(lines);
    }

    public List<String> renderFor(boolean sells, boolean buys) {
        List<String> drawn = new ArrayList<>();
        for (String line : lines) {
            String left = keepOrDrop(line, BUY, sells);
            left = keepOrDrop(left, SELL, buys);
            left = keepOrDrop(left, SEPARATOR, sells && buys);
            if (!left.isBlank()) {
                drawn.add(left.strip());
            }
        }
        return List.copyOf(drawn);
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    private static String keepOrDrop(String line, Pattern marker, boolean keep) {
        Matcher matcher = marker.matcher(line);
        return keep ? matcher.replaceAll(found -> Matcher.quoteReplacement(found.group(1))) : matcher.replaceAll("");
    }

    private static Pattern section(String name) {
        return Pattern.compile("<" + name + ">(.*?)</" + name + ">", Pattern.DOTALL);
    }
}
