package com.uxplima.shop.adapter.inbound;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;

import com.uxplima.shop.adapter.outbound.PluginSettings;
import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.PlayerShops;
import com.uxplima.shop.application.ShopOutcome;
import com.uxplima.shop.application.TradeOutcome;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class Answers {

    private final Messages messages;
    private final Supplier<MoneyText> money;
    private final KnownPlayers players;
    private final Supplier<PluginSettings.Effects> effects;
    private final Moments moments;

    public Answers(
            Messages messages,
            Supplier<MoneyText> money,
            KnownPlayers players,
            Supplier<PluginSettings.Effects> effects,
            Moments moments) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.money = Objects.requireNonNull(money, "money");
        this.players = Objects.requireNonNull(players, "players");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.moments = Objects.requireNonNull(moments, "moments");
    }

    public void say(CommandSender who, TradeOutcome outcome) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(outcome, "outcome");
        switch (outcome) {
            case TradeOutcome.Done done -> done(who, done);
            case TradeOutcome.UnknownLine ignored -> messages.send(who, Keys.UNKNOWN_LINE);
            case TradeOutcome.WrongDirection ignored -> messages.send(who, Keys.WRONG_DIRECTION);
            case TradeOutcome.NoPermission ignored -> messages.send(who, Keys.LINE_NO_PERMISSION);
            case TradeOutcome.ConditionFailed failed ->
                messages.send(who, Keys.CONDITION_FAILED, Text.placeholder("reason", failed.reason()));
            case TradeOutcome.Blacklisted refused ->
                messages.send(
                        who,
                        Keys.BLACKLISTED,
                        Text.component("item", ItemTitles.of(refused.material(), messages, who)));
            case TradeOutcome.OutOfStock left -> outOfStock(who, left);
            case TradeOutcome.QuotaReached quota ->
                moments.fire(
                        who,
                        effects.get().quotaReached(),
                        Text.placeholder("cap", Integer.toString(quota.cap())),
                        Text.placeholder("time", Durations.format(quota.until())));
            case TradeOutcome.CannotAfford poor ->
                moments.fire(
                        who,
                        effects.get().cannotAfford(),
                        Text.placeholder("price", money.get().of(poor.price(), line -> messages.expandLine(who, line))),
                        Text.placeholder(
                                "balance", money.get().of(poor.balance(), line -> messages.expandLine(who, line))));
            case TradeOutcome.OwnerCannotAfford ignored -> messages.send(who, Keys.OWNER_CANNOT_AFFORD);
            case TradeOutcome.OwnShop ignored -> messages.send(who, Keys.OWN_SHOP);
            case TradeOutcome.NothingToTrade nothing -> nothingToTrade(who, nothing.match());
            case TradeOutcome.NoRoom ignored -> moments.fire(who, effects.get().noRoom());
            case TradeOutcome.CurrencyNotReady missing ->
                messages.send(
                        who,
                        Keys.CURRENCY_NOT_READY,
                        Text.placeholder("currency", missing.currency().value()));
            case TradeOutcome.RolledBack ignored -> messages.send(who, Keys.ROLLED_BACK);
        }
    }

    public void say(CommandSender who, ShopOutcome outcome) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(outcome, "outcome");
        switch (outcome) {
            case ShopOutcome.Opened ignored -> messages.send(who, Keys.SHOP_OPENED);
            case ShopOutcome.Closed closed ->
                messages.send(who, Keys.SHOP_CLOSED, Text.placeholder("amount", Long.toString(closed.itemsReturned())));
            case ShopOutcome.OfferSaved saved ->
                messages.send(
                        who,
                        Keys.SHOP_OFFER_SAVED,
                        Text.placeholder("stock", Long.toString(saved.offer().stock())));
            case ShopOutcome.Saved ignored -> messages.send(who, Keys.SHOP_SAVED);
            case ShopOutcome.StaffAdded added ->
                messages.send(who, Keys.SHOP_STAFF_ADDED, Text.placeholder("player", nameOf(added.helper())));
            case ShopOutcome.StaffRemoved removed ->
                messages.send(who, Keys.SHOP_STAFF_REMOVED, Text.placeholder("player", nameOf(removed.helper())));
            case ShopOutcome.SwitchSet set ->
                messages.send(
                        who,
                        set.on() ? Keys.SHOP_SWITCH_ON : Keys.SHOP_SWITCH_OFF,
                        Text.placeholder("switch", switchName(set.which())));
            case ShopOutcome.OfferRemoved ignored -> messages.send(who, Keys.SHOP_OFFER_REMOVED);
            case ShopOutcome.TooManyShops many ->
                messages.send(who, Keys.SHOP_TOO_MANY, Text.placeholder("limit", Integer.toString(many.limit())));
            case ShopOutcome.AlreadyAShop ignored -> messages.send(who, Keys.SHOP_ALREADY);
            case ShopOutcome.NotYourLand ignored -> messages.send(who, Keys.SHOP_NOT_YOUR_LAND);
            case ShopOutcome.Unknown ignored -> messages.send(who, Keys.UNKNOWN_SHOP);
            case ShopOutcome.NotAllowed ignored -> messages.send(who, Keys.SHOP_NOT_ALLOWED);
            case ShopOutcome.TooManyOffers many ->
                messages.send(
                        who, Keys.SHOP_TOO_MANY_OFFERS, Text.placeholder("limit", Integer.toString(many.limit())));
            case ShopOutcome.Blacklisted refused ->
                messages.send(
                        who,
                        Keys.BLACKLISTED,
                        Text.component("item", ItemTitles.of(refused.material(), messages, who)));
            case ShopOutcome.CurrencyCannotPayAway refused ->
                messages.send(
                        who,
                        Keys.SHOP_CURRENCY_REFUSED,
                        Text.placeholder("currency", refused.currency().value()));
            case ShopOutcome.NotEnoughItems few ->
                messages.send(
                        who, Keys.SHOP_NOT_ENOUGH_ITEMS, Text.placeholder("amount", Integer.toString(few.carried())));
            case ShopOutcome.NoRoom ignored -> messages.send(who, Keys.NO_ROOM);
        }
    }

    private net.kyori.adventure.text.Component itemName(String material, CommandSender who) {
        return ItemTitles.of(material, messages, who);
    }

    private void done(CommandSender who, TradeOutcome.Done done) {
        boolean buying = done.quote().direction() == Direction.BUY;
        moments.fire(
                who,
                buying ? effects.get().bought() : effects.get().sold(),
                Text.component("item", itemName(done.material(), who)),
                Text.placeholder("amount", Integer.toString(done.items())),
                Text.placeholder(
                        "price",
                        money.get()
                                .of(
                                        buying
                                                ? done.quote().paid()
                                                : done.quote().received(),
                                        line -> messages.expandLine(who, line))));
        if (done.quote().isTaxed()) {
            moments.fire(
                    who,
                    effects.get().taxed(),
                    Text.placeholder(
                            "tax", money.get().of(done.quote().tax(), line -> messages.expandLine(who, line))));
        }
    }

    private void outOfStock(CommandSender who, TradeOutcome.OutOfStock left) {
        boolean none = left.available() <= 0;
        moments.fire(
                who,
                withWords(effects.get().outOfStock(), none ? Keys.OUT_OF_STOCK_NONE : Keys.OUT_OF_STOCK),
                Text.placeholder("left", Long.toString(left.available())));
    }

    private static List<String> withWords(List<String> lines, Keys key) {
        String shipped = "@" + Keys.OUT_OF_STOCK.path();
        return lines.stream()
                .map(line -> line.replace(shipped, "@" + key.path()))
                .toList();
    }

    private void nothingToTrade(CommandSender who, MatchMode match) {
        messages.send(who, match.strictness() > 0 ? Keys.NOTHING_TO_TRADE_STRICT : Keys.NOTHING_TO_TRADE);
    }

    private String nameOf(java.util.UUID player) {
        return players.nameOf(player).orElseGet(player::toString);
    }

    private static String switchName(PlayerShops.Switch which) {
        return switch (which) {
            case SELLS -> "sells";
            case BUYS -> "buys";
            case TELLS -> "notices";
        };
    }
}
