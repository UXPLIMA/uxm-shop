package com.uxplima.shop.adapter.inbound;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;

import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ProfitReport;
import com.uxplima.shop.domain.ShopOffer;
import com.uxplima.shop.domain.Trade;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class Reports {

    private final com.uxplima.shop.application.Reports reports;
    private final Messages messages;
    private final KnownPlayers players;
    private final Supplier<MoneyText> money;
    private final Supplier<Instant> clock;

    public Reports(
            com.uxplima.shop.application.Reports reports,
            Messages messages,
            KnownPlayers players,
            Supplier<MoneyText> money,
            Supplier<Instant> clock) {
        this.reports = Objects.requireNonNull(reports, "reports");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.players = Objects.requireNonNull(players, "players");
        this.money = Objects.requireNonNull(money, "money");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ProfitReport profitsOf(UUID owner) {
        return reports.profitsOf(owner);
    }

    public void clearProfitsOf(UUID owner) {
        reports.clearProfitsOf(owner);
    }

    public List<Trade> pageFor(UUID player, Optional<Direction> direction, int page) {
        return reports.pageFor(player, direction, page);
    }

    public int prune(int days) {
        return reports.prune(days);
    }

    public void sayProfits(CommandSender who, ProfitReport report) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(report, "report");
        if (report.isEmpty()) {
            messages.send(who, Keys.REPORT_EMPTY);
            return;
        }
        messages.send(who, Keys.REPORT_HEADER);
        for (ProfitReport.Row row : report.rows()) {
            messages.send(
                    who,
                    row.atALoss() ? Keys.REPORT_LOSS : Keys.REPORT_ROW,
                    Text.component("item", ItemTitles.of(row.material(), messages, who)),
                    Text.placeholder("sold", Long.toString(row.sold())),
                    Text.placeholder("bought", Long.toString(row.bought())),
                    Text.placeholder("net", money.get().of(row.net(), line -> messages.expandLine(who, line))),
                    Text.placeholder("loss", money.get().of(row.loss(), line -> messages.expandLine(who, line))));
        }
    }

    public void sayLog(CommandSender who, List<Trade> trades, int page) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(trades, "trades");
        if (trades.isEmpty()) {
            messages.send(who, Keys.LOG_EMPTY);
            return;
        }
        messages.send(who, Keys.LOG_HEADER, Text.placeholder("page", Integer.toString(page)));
        for (Trade trade : trades) {
            messages.send(
                    who,
                    Keys.LOG_ROW,
                    Text.placeholder("when", Durations.approximate(Duration.between(trade.at(), clock.get()))),
                    Text.placeholder("player", nameOf(trade.player())),
                    Text.placeholder(
                            "direction",
                            plain(who, trade.direction() == Direction.BUY ? Keys.LOG_BOUGHT : Keys.LOG_SOLD)),
                    Text.placeholder("amount", Integer.toString(trade.quantity())),
                    Text.component("item", ItemTitles.of(trade.material(), messages, who)),
                    Text.placeholder("price", money.get().of(trade.amount(), line -> messages.expandLine(who, line))));
        }
    }

    public void sayShops(CommandSender who, List<ShopOffer> offers) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(offers, "offers");
        if (offers.isEmpty()) {
            messages.send(who, Keys.SHOP_SEARCH_EMPTY);
            return;
        }
        for (ShopOffer offer : offers) {
            messages.send(
                    who,
                    Keys.SHOP_FOUND,
                    Text.component(
                            "item", ItemTitles.of(offer.item().signature().material(), messages, who)),
                    Text.placeholder("stock", Long.toString(offer.stock())),
                    Text.placeholder(
                            "price",
                            offer.buy()
                                    .map(price -> money.get().of(price, line -> messages.expandLine(who, line)))
                                    .orElse("")));
        }
    }

    private String nameOf(UUID player) {
        return players.nameOf(player).orElseGet(player::toString);
    }

    private String plain(CommandSender who, Keys key) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(messages.render(who, key));
    }
}
