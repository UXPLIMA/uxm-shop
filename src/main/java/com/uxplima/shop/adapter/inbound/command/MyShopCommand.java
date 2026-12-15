package com.uxplima.shop.adapter.inbound.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.shop.adapter.inbound.Answers;
import com.uxplima.shop.adapter.inbound.Containers;
import com.uxplima.shop.adapter.inbound.Reports;
import com.uxplima.shop.adapter.inbound.gui.PlayerShopMenus;
import com.uxplima.shop.adapter.outbound.item.BukkitSignatures;
import com.uxplima.shop.adapter.outbound.item.StoredItems;
import com.uxplima.shop.application.PlayerShops;
import com.uxplima.shop.application.ShopOutcome;
import com.uxplima.shop.application.ShopStock;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.StoredItem;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = MyShopCommand.KEY, fallbackName = "myshop", description = "Your own shops")
public final class MyShopCommand {

    public static final String KEY = "myshop";

    public static final String USE = "uxmshop.myshop";

    private final PlayerShops shops;
    private final ShopStock stock;
    private final PlayerShopMenus menus;
    private final Answers answers;
    private final Reports reports;
    private final Messages messages;
    private final Scheduler scheduler;
    private final KnownPlayers players;
    private final java.util.function.Supplier<CurrencyId> defaultCurrency;

    public MyShopCommand(
            PlayerShops shops,
            ShopStock stock,
            PlayerShopMenus menus,
            Answers answers,
            Reports reports,
            Messages messages,
            Scheduler scheduler,
            KnownPlayers players,
            java.util.function.Supplier<CurrencyId> defaultCurrency) {
        this.shops = Objects.requireNonNull(shops, "shops");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.defaultCurrency = Objects.requireNonNull(defaultCurrency, "defaultCurrency");
    }

    @Permission(USE)
    @Subcommand("")
    @PlayerOnly
    public void root(Sender sender) {
        Player player = player(sender);
        scheduler.async(() -> {
            List<PlayerShop> owned = shops.ownedBy(player.getUniqueId());
            scheduler.entity(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (owned.isEmpty()) {
                    messages.send(player, Keys.SHOP_NONE);
                    return;
                }
                menus.openShop(player, owned.get(0).id());
            });
        });
    }

    @Permission(USE)
    @FromConfig(
            value = "open",
            fallbackName = "open",
            description = "Open a shop behind the container you are looking at")
    @PlayerOnly
    public void open(Sender sender) {
        Player player = player(sender);
        Optional<ShopBlock> block = Containers.lookedAt(player);
        if (block.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_SHOP);
            return;
        }
        scheduler.async(() -> {
            ShopOutcome outcome = shops.open(player.getUniqueId(), block.get());
            back(player, outcome);
        });
    }

    @FromConfig(value = "close", fallbackName = "close", description = "Close a shop and take everything in it back")
    @PlayerOnly
    public void close(Sender sender) {
        Player player = player(sender);
        withShop(player, shop -> back(player, shops.close(player.getUniqueId(), shop.id())));
    }

    @Permission(USE)
    @FromConfig(value = "add", fallbackName = "add", description = "Add the item in your hand as a line of your shop")
    @PlayerOnly
    public void add(Sender sender, @Arg("buy") String buy, @Arg("sell") String sell, @Arg("match") String match) {
        Player player = player(sender);
        org.bukkit.inventory.ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(player, Keys.EMPTY_HAND);
            return;
        }
        StoredItem item = StoredItems.of(held);
        CurrencyId currency = defaultCurrency.get();
        Optional<Money> buyPrice = price(buy, currency);
        Optional<Money> sellPrice = price(sell, currency);
        MatchMode mode;
        try {
            mode = MatchMode.parse(match);
        } catch (IllegalArgumentException unknown) {
            messages.send(player, Keys.NOT_A_NUMBER, Text.placeholder("input", match));
            return;
        }
        withShop(
                player,
                shop -> back(
                        player,
                        stock.addOffer(player.getUniqueId(), shop.id(), item, buyPrice, sellPrice, currency, mode, 0)));
    }

    @Permission(USE)
    @FromConfig(
            value = "stock",
            fallbackName = "stock",
            description = "Put items from your inventory into a line of your shop")
    @PlayerOnly
    public void restock(Sender sender, @Arg("offer") int offer, @Arg("amount") int amount) {
        Player player = player(sender);
        scheduler.async(() -> back(player, stock.restock(player.getUniqueId(), offer, amount)));
    }

    @Permission(USE)
    @FromConfig(value = "take", fallbackName = "take", description = "Take items out of a line of your shop")
    @PlayerOnly
    public void withdraw(Sender sender, @Arg("offer") int offer, @Arg("amount") int amount) {
        Player player = player(sender);
        scheduler.async(() -> back(player, stock.withdraw(player.getUniqueId(), offer, amount)));
    }

    @Permission(USE)
    @FromConfig(value = "remove", fallbackName = "remove", description = "Take a line off your shop")
    @PlayerOnly
    public void removeOffer(Sender sender, @Arg("offer") int offer) {
        Player player = player(sender);
        scheduler.async(() -> back(player, stock.removeOffer(player.getUniqueId(), offer)));
    }

    @Permission(USE)
    @FromConfig(value = "price", fallbackName = "price", description = "Change what a line charges")
    @PlayerOnly
    public void reprice(Sender sender, @Arg("offer") int offer, @Arg("buy") String buy, @Arg("sell") String sell) {
        Player player = player(sender);
        CurrencyId currency = defaultCurrency.get();
        scheduler.async(() -> back(
                player,
                stock.reprice(player.getUniqueId(), offer, price(buy, currency), price(sell, currency), currency)));
    }

    @FromConfig(value = "staff-add", fallbackName = "staff add", description = "Let somebody else restock and reprice")
    @PlayerOnly
    public void addStaff(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        Player player = player(sender);
        withKnown(
                player,
                name,
                helper -> withShop(
                        player, shop -> back(player, shops.addStaff(player.getUniqueId(), shop.id(), helper))));
    }

    @FromConfig(value = "staff-remove", fallbackName = "staff remove", description = "Take somebody off your shop")
    @PlayerOnly
    public void removeStaff(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        Player player = player(sender);
        withKnown(
                player,
                name,
                helper -> withShop(
                        player, shop -> back(player, shops.removeStaff(player.getUniqueId(), shop.id(), helper))));
    }

    @Permission(USE)
    @FromConfig(
            value = "list",
            fallbackName = "list",
            description = "Every shop on the server, so a player can find one")
    @PlayerOnly
    public void list(Sender sender) {
        Player player = player(sender);
        menus.openList(player);
    }

    @Permission(USE)
    @FromConfig(value = "find", fallbackName = "find", description = "Which shops sell what you are holding")
    @PlayerOnly
    public void find(Sender sender) {
        Player player = player(sender);
        org.bukkit.inventory.ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(player, Keys.EMPTY_HAND);
            return;
        }
        ItemSignature wanted = BukkitSignatures.of(held);
        scheduler.async(() -> {
            List<ShopOffer> found = stock.search(wanted, 20);
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    reports.sayShops(player, found);
                }
            });
        });
    }

    @Permission(USE)
    @FromConfig(value = "profits", fallbackName = "profits", description = "What your shops earned and spent, per item")
    @PlayerOnly
    public void profits(Sender sender) {
        Player player = player(sender);
        scheduler.async(() -> {
            com.uxplima.shop.domain.ProfitReport report = reports.profitsOf(player.getUniqueId());
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    reports.sayProfits(player, report);
                }
            });
        });
    }

    @Permission(USE)
    @FromConfig(value = "profits-clear", fallbackName = "profits clear", description = "Start the profit report again")
    @PlayerOnly
    public void clearProfits(Sender sender) {
        Player player = player(sender);
        scheduler.async(() -> {
            reports.clearProfitsOf(player.getUniqueId());
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    messages.send(player, Keys.REPORT_CLEARED);
                }
            });
        });
    }

    private void withShop(Player player, java.util.function.Consumer<PlayerShop> work) {
        Optional<ShopBlock> looking = Containers.lookedAt(player);
        scheduler.async(() -> {
            Optional<PlayerShop> owned =
                    looking.flatMap(shops::at).filter(shop -> shop.isOwnedBy(player.getUniqueId()));
            Optional<PlayerShop> chosen = owned.isPresent()
                    ? owned
                    : shops.ownedBy(player.getUniqueId()).stream().findFirst();
            if (chosen.isEmpty()) {
                scheduler.entity(player, () -> messages.send(player, Keys.SHOP_NONE));
                return;
            }
            work.accept(chosen.get());
        });
    }

    private void withKnown(Player player, String name, java.util.function.Consumer<UUID> work) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        work.accept(found.get());
    }

    private void back(Player player, ShopOutcome outcome) {
        scheduler.entity(player, () -> {
            if (player.isOnline()) {
                answers.say(player, outcome);
            }
        });
    }

    private static Optional<Money> price(String written, CurrencyId currency) {
        if (written.isBlank() || "-".equals(written) || "none".equalsIgnoreCase(written)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Money(currency, new BigDecimal(written)));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
