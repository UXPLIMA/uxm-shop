package com.uxplima.shop.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.shop.adapter.inbound.Answers;
import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.Pages;
import com.uxplima.shop.application.PlayerShops;
import com.uxplima.shop.application.ShopOutcome;
import com.uxplima.shop.application.ShopStock;
import com.uxplima.shop.application.ShopTrade;
import com.uxplima.shop.application.TradeOutcome;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class PlayerShopMenus {

    public static final java.util.Set<String> WRITTEN_VALUES = java.util.Set.of("shop-item");

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    public static final String SHOPS = "shops";

    public static final String SHOP = "playershop";

    private final Windows windows;
    private final Pages pages;
    private final ShopTrade trade;
    private final ShopStock stock;
    private final PlayerShops shops;
    private final Answers answers;
    private final Scheduler scheduler;
    private final Supplier<MoneyText> money;
    private final CatalogueMenus catalogue;
    private final Messages messages;

    public PlayerShopMenus(
            MenuBindings bindings,
            Windows windows,
            Pages pages,
            ShopTrade trade,
            ShopStock stock,
            PlayerShops shops,
            Answers answers,
            Scheduler scheduler,
            Supplier<MoneyText> money,
            CatalogueMenus catalogue,
            Messages messages) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.pages = Objects.requireNonNull(pages, "pages");
        this.trade = Objects.requireNonNull(trade, "trade");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.shops = Objects.requireNonNull(shops, "shops");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.money = Objects.requireNonNull(money, "money");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.messages = Objects.requireNonNull(messages, "messages");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("shop:all-shops", context -> shops.all());
        bindings.list(
                "shop:offers", context -> context.subject(Pages.ShopPage.class).rows());

        bindings.action("shop:visit", this::visit);
        bindings.action("shop:offer-buy", context -> ask(context, Direction.BUY));
        bindings.action("shop:offer-sell", context -> ask(context, Direction.SELL));
        bindings.action("shop:offer-confirm", this::confirm);
        bindings.action("shop:restock", context -> restock(context, amount(context, 64)));
        bindings.action("shop:withdraw", context -> withdraw(context, amount(context, 64)));
        bindings.action("shop:drop-offer", this::dropOffer);
        bindings.action("shop:toggle-sells", context -> toggle(context, PlayerShops.Switch.SELLS));
        bindings.action("shop:toggle-buys", context -> toggle(context, PlayerShops.Switch.BUYS));
        bindings.action("shop:toggle-tells", context -> toggle(context, PlayerShops.Switch.TELLS));

        bindings.condition("shop:owner", (context, args) -> page(context).owner());
        bindings.placeholder("offer_clicks", context -> {
            if (page(context).owner()) {
                return "own";
            }
            Pages.OfferRow row = offer(context);
            boolean buys = row.buy().isPresent();
            boolean sells = row.sell().isPresent();
            return buys && sells ? "both" : buys ? "buy" : sells ? "sell" : "none";
        });
        bindings.condition("shop:staff", (context, args) -> page(context).mayWork());

        bindings.placeholder("owner", this::owner);
        bindings.placeholder(
                "shop_icon",
                context -> offer(context).offer().item().signature().material());
        bindings.placeholder(
                "shop-stock", context -> Long.toString(offer(context).offer().stock()));
        bindings.placeholder(
                "shop-wanted", context -> Long.toString(offer(context).offer().wanted()));
        bindings.placeholder("shop-buy", context -> shopPrice(context, Direction.BUY));
        bindings.placeholder("shop-sell", context -> shopPrice(context, Direction.SELL));
        bindings.placeholder(
                "shop-item",
                context -> ItemWords.of(
                        offer(context).offer().item().signature(),
                        messages.catalog(),
                        messages.localeOf(context.viewer())));
        bindings.placeholder(
                "shop-lines", context -> Integer.toString(page(context).rows().size()));
        bindings.placeholder(
                "shop-sells", context -> state(context, page(context).shop().sellsToPlayers()));
        bindings.placeholder(
                "shop-buys", context -> state(context, page(context).shop().buysFromPlayers()));
        bindings.placeholder(
                "shop-tells", context -> state(context, page(context).shop().tellsOwner()));
    }

    public void openList(Player viewer) {
        windows.open(viewer, SHOPS, null);
    }

    public void openShop(Player viewer, ShopId id) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            Optional<Pages.ShopPage> page = pages.shopOf(viewer.getUniqueId(), id);
            scheduler.entity(viewer, () -> {
                if (viewer.isOnline() && page.isPresent()) {
                    windows.open(viewer, SHOP, page.get());
                }
            });
        });
    }

    private void visit(MenuActionContext context) {
        if (context.context().entry().orElse(null) instanceof PlayerShop shop) {
            openShop(context.player(), shop.id());
        }
    }

    private void ask(MenuActionContext context, Direction direction) {
        Pages.OfferRow row = offer(context.context());
        if ((direction == Direction.BUY ? row.buy() : row.sell()).isEmpty()) {
            answers.say(context.player(), new TradeOutcome.WrongDirection());
            return;
        }
        windows.open(context.player(), CatalogueMenus.QUANTITY, new Chosen.OfOffer(row, direction, 1));
    }

    private void confirm(MenuActionContext context) {
        if (!(context.context().subjectRaw().orElse(null) instanceof Chosen.OfOffer chosen)) {
            return;
        }
        Player viewer = context.player();
        long offerId = chosen.row().offer().id();
        ShopId shopId = chosen.row().offer().shop();
        scheduler.async(() -> {
            TradeOutcome outcome = trade.run(viewer.getUniqueId(), offerId, chosen.direction(), chosen.amount());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                answers.say(viewer, outcome);
                openShop(viewer, shopId);
            });
        });
    }

    private void restock(MenuActionContext context, int quantity) {
        act(context, (player, offerId) -> stock.restock(player, offerId, quantity));
    }

    private void withdraw(MenuActionContext context, int quantity) {
        act(context, (player, offerId) -> stock.withdraw(player, offerId, quantity));
    }

    private void dropOffer(MenuActionContext context) {
        act(context, stock::removeOffer);
    }

    private void toggle(MenuActionContext context, PlayerShops.Switch which) {
        Pages.ShopPage page = page(context.context());
        Player viewer = context.player();
        boolean on = !isOn(page.shop(), which);
        scheduler.async(() -> {
            ShopOutcome outcome = shops.set(viewer.getUniqueId(), page.shop().id(), which, on);
            scheduler.entity(viewer, () -> {
                if (viewer.isOnline()) {
                    answers.say(viewer, outcome);
                    openShop(viewer, page.shop().id());
                }
            });
        });
    }

    private void act(MenuActionContext context, Work work) {
        Pages.OfferRow row = offer(context.context());
        Player viewer = context.player();
        ShopId shopId = row.offer().shop();
        scheduler.async(() -> {
            ShopOutcome outcome = work.run(viewer.getUniqueId(), row.offer().id());
            scheduler.entity(viewer, () -> {
                if (viewer.isOnline()) {
                    answers.say(viewer, outcome);
                    openShop(viewer, shopId);
                }
            });
        });
    }

    private interface Work {
        ShopOutcome run(java.util.UUID player, long offer);
    }

    private static boolean isOn(PlayerShop shop, PlayerShops.Switch which) {
        return switch (which) {
            case SELLS -> shop.sellsToPlayers();
            case BUYS -> shop.buysFromPlayers();
            case TELLS -> shop.tellsOwner();
        };
    }

    private static int amount(MenuActionContext context, int fallback) {
        try {
            return Integer.parseInt(context.arg());
        } catch (RuntimeException notANumber) {
            return fallback;
        }
    }

    private static Pages.ShopPage page(MenuContext context) {
        return context.subject(Pages.ShopPage.class);
    }

    private static Pages.OfferRow offer(MenuContext context) {
        Object entry = context.entry().orElse(null);
        if (entry instanceof Pages.OfferRow row) {
            return row;
        }
        return context.subject(Chosen.OfOffer.class).row();
    }

    private String owner(MenuContext context) {
        Object entry = context.entry().orElse(null);
        if (entry instanceof PlayerShop shop) {
            return nameOf(shop);
        }
        return nameOf(page(context).shop());
    }

    private static String nameOf(PlayerShop shop) {
        String name = org.bukkit.Bukkit.getOfflinePlayer(shop.owner()).getName();
        return name == null ? shop.owner().toString().substring(0, 8) : name;
    }

    private String shopPrice(MenuContext context, Direction direction) {
        Pages.OfferRow row = offer(context);
        return (direction == Direction.BUY ? row.buy() : row.sell())
                .map(quote -> money.get()
                        .of(
                                direction == Direction.BUY ? quote.paid() : quote.received(),
                                line -> messages.expandLine(context.viewer(), line)))
                .orElseGet(() -> word(context, Keys.STATE_NONE));
    }

    private String state(MenuContext context, boolean on) {
        return word(context, on ? Keys.STATE_ON : Keys.STATE_OFF);
    }

    private String word(MenuContext context, Keys key) {
        return PLAIN.serialize(messages.render(context.viewer(), key));
    }

    public List<String> problems(MenuBindings bindings) {
        return catalogue.problems(bindings);
    }
}
