package com.uxplima.shop.adapter.inbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class TradeMoments implements Moments {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final Wallet wallet;
    private final Styler styler;

    public TradeMoments(Server server, Scheduler scheduler, Messages messages, Wallet wallet, Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void fire(CommandSender who, List<String> lines, TagResolver... values) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(values, "values");
        if (lines.isEmpty()) {
            return;
        }
        if (who instanceof Player player) {
            scheduler.entity(player, () -> run(who, lines, values));
            return;
        }
        run(who, lines, values);
    }

    private void run(CommandSender who, List<String> lines, TagResolver... values) {
        ActionContext context = contextFor(who, values);
        for (String line : lines) {
            try {
                ActionList.parse(List.of(line)).run(context);
            } catch (RuntimeException failed) {
                server.getLogger().warning("This line of an effects list did nothing: " + line + " (" + failed + ")");
            }
        }
    }

    private ActionContext contextFor(CommandSender who, TagResolver... values) {
        ActionContext.Builder built = ActionContext.builder(Operands.standard())
                .target(who)
                .style(line -> styler.tokens(line, messages.localeOf(who)))
                .words(path ->
                        MiniMessage.miniMessage().serialize(messages.render(who, MessageKey.of(path, path), values)))
                .perReader(
                        (each, path) -> MiniMessage.miniMessage()
                                .serialize(messages.render(each, MessageKey.of(path, path), values)),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .wallet(wallet)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(who, line));
        if (who instanceof Player player) {
            built.player(player).itemStore(ItemStore.inventory()).later(takesTheBarDown(player));
        }
        return built.build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
