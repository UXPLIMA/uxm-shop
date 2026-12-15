package com.uxplima.shop.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.shop.adapter.inbound.SellReceipt;
import com.uxplima.shop.adapter.inbound.gui.SellWindow;
import com.uxplima.shop.application.SellItems;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = SellCommand.KEY, fallbackName = "sell", description = "Sell what you are carrying")
public final class SellCommand {

    public static final String KEY = "sell";

    public static final String HAND = "uxmshop.sell.hand";

    public static final String ALL = "uxmshop.sell.all";

    public static final String WINDOW = "uxmshop.sell.window";

    private final SellItems selling;
    private final SellWindow window;
    private final SellReceipt receipt;
    private final Scheduler scheduler;

    public SellCommand(SellItems selling, SellWindow window, SellReceipt receipt, Scheduler scheduler) {
        this.selling = Objects.requireNonNull(selling, "selling");
        this.window = Objects.requireNonNull(window, "window");
        this.receipt = Objects.requireNonNull(receipt, "receipt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @PlayerOnly
    public void root(Sender sender) {
        hand(sender);
    }

    @Permission(HAND)
    @FromConfig(value = "hand", fallbackName = "hand", description = "Sell the stack you are holding")
    @PlayerOnly
    public void hand(Sender sender) {
        Player player = player(sender);
        run(player, () -> selling.sellHand(player.getUniqueId()));
    }

    @Permission(ALL)
    @FromConfig(
            value = "all",
            fallbackName = "all",
            description = "Sell everything in your inventory the catalogue buys")
    @PlayerOnly
    public void all(Sender sender) {
        Player player = player(sender);
        run(player, () -> selling.sellEverything(player.getUniqueId()));
    }

    @Permission(WINDOW)
    @FromConfig(
            value = "window",
            fallbackName = "window",
            description = "Open a window to drop what you want to sell into")
    @PlayerOnly
    public void openWindow(Sender sender) {
        Player player = player(sender);
        window.open(player);
    }

    private void run(Player player, java.util.function.Supplier<SellItems.Result> work) {
        scheduler.async(() -> {
            SellItems.Result result = work.get();
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    receipt.say(player, result);
                }
            });
        });
    }

    private static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
