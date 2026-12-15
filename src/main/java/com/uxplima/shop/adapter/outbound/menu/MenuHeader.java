package com.uxplima.shop.adapter.outbound.menu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class MenuHeader {

    private static final String COST = "menu-header.conf";

    private final ClassLoader loader;

    public MenuHeader(ClassLoader loader) {
        this.loader = Objects.requireNonNull(loader, "loader");
    }

    public String forMenu(String menu) {
        Objects.requireNonNull(menu, "menu");
        String shipped = leadingComments(read("menus/" + menu + ".conf"));
        String cost = read(COST).stripTrailing();
        if (shipped.isEmpty()) {
            return cost;
        }
        return cost.isEmpty() ? shipped : shipped + "\n#\n" + cost;
    }

    private static String leadingComments(String file) {
        List<String> kept = new ArrayList<>();
        for (String line : file.split("\n", -1)) {
            if (!line.isBlank() && !line.strip().startsWith("#")) {
                break;
            }
            kept.add(line.stripTrailing());
        }
        while (!kept.isEmpty() && kept.get(kept.size() - 1).isBlank()) {
            kept.remove(kept.size() - 1);
        }
        return String.join("\n", kept);
    }

    private String read(String resource) {
        try (InputStream shipped = loader.getResourceAsStream(resource)) {
            if (shipped == null) {
                return "";
            }
            return new String(shipped.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException unreadable) {
            return "";
        }
    }
}
