package com.uxplima.shop.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.application.port.OwnerNotices;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MessageOwnerNotices implements OwnerNotices {

    private final OnlinePlayers players;
    private final Messages messages;
    private final java.util.function.Supplier<MoneyText> money;
    private final KnownPlayers known;

    public MessageOwnerNotices(
            OnlinePlayers players,
            KnownPlayers known,
            Messages messages,
            java.util.function.Supplier<MoneyText> money) {
        this.players = Objects.requireNonNull(players, "players");
        this.known = Objects.requireNonNull(known, "known");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.money = Objects.requireNonNull(money, "money");
    }

    private net.kyori.adventure.text.Component itemName(String material, org.bukkit.entity.Player owner) {
        org.bukkit.Material known = org.bukkit.Material.matchMaterial(material);
        return known == null
                ? net.kyori.adventure.text.Component.text(material)
                : com.uxplima.uxmlib.item.VanillaNames.of(known, messages.catalog(), messages.localeOf(owner));
    }

    @Override
    public void tell(UUID owner, UUID buyer, String material, int quantity, Money amount, boolean bought) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(buyer, "buyer");
        String name = known.nameOf(buyer).orElseGet(buyer::toString);
        players.byId(owner)
                .ifPresent(online -> messages.send(
                        online,
                        bought ? Keys.SHOP_OWNER_SOLD : Keys.SHOP_OWNER_BOUGHT,
                        Text.placeholder("player", name),
                        Text.component("item", itemName(material, online)),
                        Text.placeholder("amount", Integer.toString(quantity)),
                        Text.placeholder("price", money.get().of(amount, line -> messages.expandLine(online, line)))));
    }
}
