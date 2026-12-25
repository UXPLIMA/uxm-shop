package com.uxplima.shop.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.ValueOfItem;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Quote;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = ValueCommand.KEY, fallbackName = "value", description = "See what the item in your hand is worth")
public final class ValueCommand {

    public static final String KEY = "value";

    public static final String USE = "uxmshop.value";

    private final ValueOfItem worth;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Supplier<MoneyText> money;

    public ValueCommand(ValueOfItem worth, Messages messages, Scheduler scheduler, Supplier<MoneyText> money) {
        this.worth = Objects.requireNonNull(worth, "worth");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.money = Objects.requireNonNull(money, "money");
    }

    @Permission(USE)
    @Subcommand("")
    @PlayerOnly
    public void root(Sender sender) {
        Player player = player(sender);
        scheduler.async(() -> {
            Optional<ValueOfItem.Worth> found = worth.ofHand(player.getUniqueId());
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    say(player, found);
                }
            });
        });
    }

    private void say(Player player, Optional<ValueOfItem.Worth> found) {
        if (found.isEmpty()) {
            messages.send(player, Keys.VALUE_NONE);
            return;
        }
        ValueOfItem.Worth value = found.get();
        value.buy()
                .ifPresent(quote -> messages.send(
                        player,
                        Keys.VALUE_BUY,
                        Text.placeholder(
                                "price", money.get().of(quote.paid(), line -> messages.expandLine(player, line)))));
        value.sell()
                .ifPresent(quote -> messages.send(
                        player,
                        Keys.VALUE_SELL,
                        Text.placeholder(
                                "price", money.get().of(quote.received(), line -> messages.expandLine(player, line)))));
        if (value.carried() > 0) {
            messages.send(
                    player,
                    Keys.VALUE_CARRIED,
                    Text.placeholder("amount", Integer.toString(value.carried())),
                    Text.placeholder(
                            "price", money.get().of(carriedWorth(value), line -> messages.expandLine(player, line))));
        }
    }

    private static Money carriedWorth(ValueOfItem.Worth value) {
        Optional<Quote> sell = value.sell();
        if (sell.isPresent()) {
            return sell.get().received().times(value.carried());
        }
        return value.buy()
                .map(quote -> quote.paid().times(value.carried()))
                .orElseGet(() -> Money.zero(value.line().currency()));
    }

    private static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
