package com.uxplima.shop.adapter.outbound.hologram;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.shop.adapter.outbound.PluginSettings;
import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.HologramStructure;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.StyleTokens;
import com.uxplima.uxmlib.text.style.Styler;

public final class ShopHolograms {

    private static final float MINIMUM_VIEW_RANGE = 0.05f;

    private final Map<ShopId, PacketHologram> drawn = new ConcurrentHashMap<>();
    private final Map<ShopId, ShopSign> signs = new ConcurrentHashMap<>();

    private final HologramPackets packets;
    private final Shops shops;
    private final Offers offers;
    private final KnownPlayers players;
    private final Scheduler scheduler;
    private final Supplier<PluginSettings.Snapshot> settings;
    private final Supplier<MoneyText> money;
    private final Styler styler;
    private final Supplier<Messages> messages;

    private Optional<TaskHandle> refresh = Optional.empty();

    public ShopHolograms(
            HologramPackets packets,
            Shops shops,
            Offers offers,
            KnownPlayers players,
            Scheduler scheduler,
            Supplier<PluginSettings.Snapshot> settings,
            Supplier<MoneyText> money,
            Styler styler,
            Supplier<Messages> messages) {
        this.packets = Objects.requireNonNull(packets, "packets");
        this.shops = Objects.requireNonNull(shops, "shops");
        this.offers = Objects.requireNonNull(offers, "offers");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.money = Objects.requireNonNull(money, "money");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void start() {
        if (!settings.get().holograms().enabled()) {
            return;
        }
        rebuild();
        Duration every = settings.get().holograms().refresh();
        refresh = Optional.of(scheduler.asyncTimer(every, every, handle -> rebuild()));
    }

    public void stop() {
        refresh.ifPresent(TaskHandle::cancel);
        refresh = Optional.empty();
        for (ShopId id : new ArrayList<>(drawn.keySet())) {
            remove(id);
        }
        signs.clear();
    }

    public void rebuild() {
        List<ShopSign> found = new ArrayList<>();
        for (PlayerShop shop : shops.all()) {
            found.add(signOf(shop));
        }
        Map<ShopId, ShopSign> now = new HashMap<>();
        for (ShopSign sign : found) {
            now.put(sign.shop().id(), sign);
        }
        for (ShopId gone : new ArrayList<>(signs.keySet())) {
            if (!now.containsKey(gone)) {
                remove(gone);
            }
        }
        signs.putAll(now);
        for (ShopSign sign : found) {
            draw(sign);
        }
    }

    public void refresh(ShopId id) {
        Objects.requireNonNull(id, "id");
        if (!settings.get().holograms().enabled()) {
            return;
        }
        Optional<PlayerShop> shop = shops.byId(id);
        if (shop.isEmpty()) {
            remove(id);
            return;
        }
        ShopSign sign = signOf(shop.get());
        signs.put(id, sign);
        draw(sign);
    }

    public void remove(ShopId id) {
        signs.remove(id);
        PacketHologram going = drawn.remove(id);
        if (going == null) {
            return;
        }
        scheduler.region(going.anchor(), going::remove);
    }

    public int size() {
        return drawn.size();
    }

    private ShopSign signOf(PlayerShop shop) {
        List<ShopOffer> lines = offers.of(shop.id());
        Optional<ShopOffer> first = lines.isEmpty() ? Optional.empty() : Optional.of(lines.get(0));
        String owner = players.nameOf(shop.owner())
                .orElseGet(() -> shop.owner().toString().substring(0, 8));
        return new ShopSign(shop, first, owner, linesFor(Audience.empty(), shop, first, owner));
    }

    private List<String> linesFor(Audience viewer, PlayerShop shop, Optional<ShopOffer> first, String owner) {
        PluginSettings.Holograms written = settings.get().holograms();
        HologramStructure structure = shop.admin() ? written.adminStructure() : written.structure();
        Messages words = messages.get();
        List<String> raw = new HologramStructure(structure.lines().stream()
                        .map(line -> words.expandLine(viewer, line))
                        .toList())
                .renderFor(shop.sellsToPlayers(), shop.buysFromPlayers());
        List<String> filled = new ArrayList<>(raw.size());
        for (String line : raw) {
            filled.add(fill(
                    line, first, owner, amount -> money.get().of(amount, text -> words.expandLine(viewer, text))));
        }
        return filled;
    }

    private String fill(String line, Optional<ShopOffer> first, String owner, Function<Money, String> priced) {
        String written = line.replace(token("owner"), owner);
        written = written.replace(
                token("item"),
                first.map(offer -> itemTag(offer.item().signature().material())).orElse(""));
        written = written.replace(
                token("stock"), first.map(offer -> Long.toString(offer.stock())).orElse("0"));
        written = written.replace(
                token("price-buy"), first.flatMap(ShopOffer::buy).map(priced).orElse(""));
        written = written.replace(
                token("price-sell"), first.flatMap(ShopOffer::sell).map(priced).orElse(""));
        return written;
    }

    private static String itemTag(String material) {
        org.bukkit.Material known = org.bukkit.Material.matchMaterial(material);
        return known == null ? material : "<lang:" + known.translationKey() + ">";
    }

    private static String token(String name) {
        return "<" + name + ">";
    }

    private void draw(ShopSign sign) {
        ShopId id = sign.shop().id();
        if (sign.isEmpty()) {
            remove(id);
            return;
        }
        World world = Bukkit.getWorld(sign.shop().block().world());
        if (world == null) {
            return;
        }
        PluginSettings.Holograms written = settings.get().holograms();
        Location where = new Location(
                world,
                sign.shop().block().x() + 0.5,
                sign.shop().block().y() + written.heightAbove(),
                sign.shop().block().z() + 0.5);
        Function<Player, List<Component>> lines = textFor(sign);
        scheduler.region(where, () -> {
            PacketHologram existing = drawn.get(id);
            if (existing != null) {
                existing.setText(lines);
                existing.update();
                return;
            }
            drawn.put(
                    id,
                    PacketHologram.show(
                            packets, scheduler, where, appearance(written), lines, written.range(), written.frame()));
        });
    }

    private Function<Player, List<Component>> textFor(ShopSign sign) {
        Map<Locale, List<Component>> byLanguage = new ConcurrentHashMap<>();
        return viewer -> byLanguage.computeIfAbsent(
                messages.get().localeOf(viewer),
                language -> paint(linesFor(viewer, sign.shop(), sign.first(), sign.owner())));
    }

    private static HologramAppearance appearance(PluginSettings.Holograms written) {
        return HologramAppearance.defaults()
                .withBillboard(Display.Billboard.CENTER)
                .withSeeThrough(false)
                .withViewRange(Math.max(MINIMUM_VIEW_RANGE, (float) (written.range() / 64.0)));
    }

    private List<Component> paint(List<String> lines) {
        List<Component> painted = new ArrayList<>(lines.size());
        for (String line : lines) {
            painted.add(com.uxplima.uxmlib.text.Text.mini(StyleTokens.expand(line, styler.theme(), false)));
        }
        return List.copyOf(painted);
    }
}
