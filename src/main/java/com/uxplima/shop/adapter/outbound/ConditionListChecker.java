package com.uxplima.shop.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.application.port.TradeConditions;
import com.uxplima.uxmlib.condition.Condition;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.PlaceholderCondition;
import com.uxplima.uxmlib.content.Operands;

public final class ConditionListChecker implements TradeConditions {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final OnlinePlayers players;

    public ConditionListChecker(OnlinePlayers players) {
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public boolean passes(UUID player, List<String> conditions) {
        Objects.requireNonNull(conditions, "conditions");
        if (conditions.isEmpty()) {
            return true;
        }
        return firstFailure(player, conditions).isEmpty();
    }

    @Override
    public Optional<String> reasonFor(UUID player, List<String> conditions) {
        return firstFailure(player, conditions);
    }

    private Optional<String> firstFailure(UUID player, List<String> conditions) {
        Optional<Player> online = players.byId(player);
        if (online.isEmpty()) {
            return conditions.isEmpty() ? Optional.empty() : Optional.of(conditions.get(0));
        }
        ConditionRequest request = ConditionRequest.builder(Operands.standard())
                .player(online.get())
                .itemStore(ItemStore.inventory())
                .build();
        for (String written : conditions) {
            Condition condition = parsed(written);
            if (!condition.test(request)) {
                return Optional.of(readable(request, written));
            }
        }
        return Optional.empty();
    }

    private static Condition parsed(String written) {
        try {
            return PlaceholderCondition.parse(written);
        } catch (RuntimeException unreadable) {
            return request -> false;
        }
    }

    private static String readable(ConditionRequest request, String written) {
        for (Component error : request.errors()) {
            return PLAIN.serialize(error);
        }
        return written;
    }
}
