package com.uxplima.shop.adapter.outbound.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

import com.uxplima.uxmlib.menu.spec.MenuItemSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecLoader;
import com.uxplima.uxmlib.menu.spec.MenuSpecWriter;
import com.uxplima.uxmlib.menu.spec.SlotSet;
import org.jspecify.annotations.Nullable;

public final class MenuEditor {

    private static final int BOTTOM_SLOTS = 36;

    public sealed interface Result {

        record Written(String file) implements Result {}

        record Listed(String menu, List<Tile> tiles) implements Result {}

        record NoMenu(String menu) implements Result {}

        record NoTile(String tile) implements Result {}

        record OneSlotOnly(String tile) implements Result {}

        record PluginFills(String tile) implements Result {}

        record OffTheWindow(int slot, int last) implements Result {}

        record Failed(String file, String reason) implements Result {}
    }

    public record Tile(String id, String slots) {}

    private final Path folder;
    private final MenuHeader headers;
    private final List<String> windows;
    private final Runnable afterWrite;

    public MenuEditor(Path folder, MenuHeader headers, List<String> windows, Runnable afterWrite) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.headers = Objects.requireNonNull(headers, "headers");
        this.windows = List.copyOf(Objects.requireNonNull(windows, "windows"));
        this.afterWrite = Objects.requireNonNull(afterWrite, "afterWrite");
    }

    public List<String> windows() {
        return windows;
    }

    public Result tiles(String menu) {
        Objects.requireNonNull(menu, "menu");
        @Nullable MenuSpec spec = read(menu);
        if (spec == null) {
            return new Result.NoMenu(menu);
        }
        List<String> ids = new ArrayList<>(spec.items().keySet());
        Collections.sort(ids);
        List<Tile> tiles = new ArrayList<>(ids.size());
        for (String id : ids) {
            tiles.add(new Tile(id, slotText(Objects.requireNonNull(spec.items().get(id)))));
        }
        return new Result.Listed(menu, List.copyOf(tiles));
    }

    public Result move(String menu, String tile, int slot) {
        return edit(menu, tile, (spec, item) -> {
            if (item.slots().slots().size() != 1) {
                return new Result.OneSlotOnly(tile);
            }
            int last = capacity(spec) - 1;
            if (slot < 0 || slot > last) {
                return new Result.OffTheWindow(slot, last);
            }
            return write(menu, spec, tile, item.withSlots(new SlotSet(List.of(slot))));
        });
    }

    public Result icon(String menu, String tile, String material) {
        Objects.requireNonNull(material, "material");
        return edit(menu, tile, (spec, item) -> {
            if (item.list().isPresent()) {
                return new Result.PluginFills(tile);
            }
            return write(menu, spec, tile, item.withMaterial(material));
        });
    }

    private Result edit(String menu, String tile, BiFunction<MenuSpec, MenuItemSpec, Result> work) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(tile, "tile");
        @Nullable MenuSpec spec = read(menu);
        if (spec == null) {
            return new Result.NoMenu(menu);
        }
        @Nullable MenuItemSpec item = spec.items().get(tile);
        if (item == null) {
            return new Result.NoTile(tile);
        }
        return work.apply(spec, item);
    }

    private @Nullable MenuSpec read(String menu) {
        if (!windows.contains(menu)) {
            return null;
        }
        Path file = folder.resolve(menu + ".conf");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return new MenuSpecLoader().load(file);
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    private Result write(String menu, MenuSpec spec, String tile, MenuItemSpec item) {
        Map<String, MenuItemSpec> items = new LinkedHashMap<>(spec.items());
        items.put(tile, item);
        String file = menu + ".conf";
        try {
            new MenuSpecWriter(headers.forMenu(menu)).write(with(spec, items), folder.resolve(file));
        } catch (RuntimeException unwritable) {
            return new Result.Failed(file, String.valueOf(unwritable.getMessage()));
        }
        afterWrite.run();
        return new Result.Written(file);
    }

    private static int capacity(MenuSpec spec) {
        return spec.rows() * 9 + (spec.bottomInventory() ? BOTTOM_SLOTS : 0);
    }

    private static String slotText(MenuItemSpec item) {
        List<Integer> ordered = new ArrayList<>(item.slots().slots());
        Collections.sort(ordered);
        StringBuilder out = new StringBuilder();
        int index = 0;
        while (index < ordered.size()) {
            int start = index;
            while (index + 1 < ordered.size() && ordered.get(index + 1) - ordered.get(index) == 1) {
                index++;
            }
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(ordered.get(start));
            if (index > start) {
                out.append('-').append(ordered.get(index));
            }
            index++;
        }
        return out.toString();
    }

    private static MenuSpec with(MenuSpec spec, Map<String, MenuItemSpec> items) {
        return new MenuSpec(
                spec.title(),
                spec.rows(),
                spec.refresh(),
                spec.openRequirement(),
                spec.openActions(),
                spec.closeActions(),
                items,
                spec.inventoryType(),
                spec.placeholders(),
                spec.clickCooldownMs(),
                spec.bottomInventory(),
                spec.chestOnly(),
                spec.bedrock(),
                spec.contents());
    }
}
