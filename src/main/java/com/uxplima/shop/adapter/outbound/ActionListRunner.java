package com.uxplima.shop.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.application.port.TradeActions;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ActionListRunner implements TradeActions {

    private final OnlinePlayers players;
    private final Scheduler scheduler;
    private final Server server;
    private final Wallet wallet;
    private final Messages messages;
    private final Styler styler;

    public ActionListRunner(
            OnlinePlayers players,
            Scheduler scheduler,
            Server server,
            Wallet wallet,
            Messages messages,
            Styler styler) {
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    @Override
    public void run(UUID player, List<String> actions, Map<String, String> placeholders) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(placeholders, "placeholders");
        if (actions.isEmpty()) {
            return;
        }
        players.byId(player)
                .ifPresent(online -> scheduler.entity(online, () -> {
                    if (online.isOnline()) {
                        ActionContext context = contextFor(online);
                        for (String line : filled(actions, placeholders)) {
                            named(line, online).ifPresent(named -> runOne(named, context));
                        }
                    }
                }));
    }

    private void runOne(String line, ActionContext context) {
        try {
            ActionList.parse(List.of(line)).run(context);
        } catch (IllegalArgumentException unreadable) {
            server.getLogger()
                    .warning("This line cannot be read, so it did nothing: " + line + " (" + unreadable.getMessage()
                            + ")");
        } catch (ActionCostException unaffordable) {
            server.getLogger()
                    .fine("This line asked for a cost the player could not pay: " + line + " ("
                            + unaffordable.getMessage() + ")");
        }
    }

    private static List<String> filled(List<String> actions, Map<String, String> values) {
        List<String> written = new ArrayList<>(actions.size());
        for (String action : actions) {
            String line = action;
            for (Map.Entry<String, String> value : values.entrySet()) {
                line = line.replace("{" + value.getKey() + "}", value.getValue());
            }
            written.add(line);
        }
        return List.copyOf(written);
    }

    private Optional<String> named(String line, Player player) {
        Optional<String> named = NameFill.into(line, player.getName());
        if (named.isEmpty()) {
            server.getLogger()
                    .warning(
                            player.getName() + " is not a name an account can have, so this line was skipped: " + line);
        }
        return named;
    }

    private ActionContext contextFor(Player player) {
        return ActionContext.builder(Operands.standard())
                .player(player)
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path -> MiniMessage.miniMessage().serialize(messages.render(player, MessageKey.of(path, path))))
                .perReader(
                        (each, path) ->
                                MiniMessage.miniMessage().serialize(messages.render(each, MessageKey.of(path, path))),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .target(player)
                .later(takesTheBarDown(player))
                .broadcast(Audience.audience(server.getOnlinePlayers()))
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
