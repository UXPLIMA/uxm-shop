package com.uxplima.shop.adapter.inbound.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.shop.adapter.inbound.Containers;
import com.uxplima.shop.adapter.inbound.Reports;
import com.uxplima.shop.adapter.outbound.PluginSettings;
import com.uxplima.shop.adapter.outbound.item.ItemLines;
import com.uxplima.shop.application.OperatorPrices;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.Trade;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmshop", description = "Manage the shop")
public final class AdminCommand {

    public static final String KEY = "uxmshop";

    private final PluginSettings settings;
    private final Messages messages;
    private final String version;
    private final OperatorPrices operator;
    private final Reports reports;
    private final KnownPlayers players;
    private final Scheduler scheduler;
    private final com.uxplima.shop.application.PlayerShops shops;
    private final com.uxplima.shop.adapter.inbound.Answers answers;

    private final Supplier<List<HealthCheck>> health;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            OperatorPrices operator,
            Reports reports,
            KnownPlayers players,
            Scheduler scheduler,
            com.uxplima.shop.application.PlayerShops shops,
            com.uxplima.shop.adapter.inbound.Answers answers,
            Supplier<List<HealthCheck>> health) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.operator = Objects.requireNonNull(operator, "operator");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.shops = Objects.requireNonNull(shops, "shops");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.health = Objects.requireNonNull(health, "health");
    }

    @Subcommand("")
    @Permission("uxmshop.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Reload the config and content files")
    @Permission("uxmshop.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Show the plugin version")
    @Permission("uxmshop.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "logs", fallbackName = "logs", description = "Show a player's trades, newest first")
    @Permission("uxmshop.admin.logs")
    public void logs(
            Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name, @Arg("page") int page) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        int wanted = Math.max(1, page);
        scheduler.async(() -> {
            List<Trade> rows = reports.pageFor(found.get(), Optional.empty(), wanted);
            reports.sayLog(sender.bukkit(), rows, wanted);
        });
    }

    @FromConfig(
            value = "logs-direction",
            fallbackName = "logs direction",
            description = "Show only a player's purchases or only their sales")
    @Permission("uxmshop.admin.logs")
    public void logsOneWay(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("direction") String direction,
            @Arg("page") int page) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        Direction way = "buy".equalsIgnoreCase(direction) ? Direction.BUY : Direction.SELL;
        int wanted = Math.max(1, page);
        scheduler.async(
                () -> reports.sayLog(sender.bukkit(), reports.pageFor(found.get(), Optional.of(way), wanted), wanted));
    }

    @FromConfig(value = "prune", fallbackName = "prune", description = "Delete trades older than a number of days")
    @Permission("uxmshop.admin.prune")
    public void prune(Sender sender, @Arg("days") int days) {
        scheduler.async(() -> {
            int deleted = reports.prune(days);
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_PRUNED,
                    Text.placeholder("rows", Integer.toString(deleted)),
                    Text.placeholder("days", Integer.toString(days)));
        });
    }

    @FromConfig(
            value = "adminshop",
            fallbackName = "adminshop",
            description = "Make the container you look at a server shop")
    @Permission("uxmshop.admin.shop")
    @PlayerOnly
    public void adminShop(Sender sender) {
        Player player = sender.player().orElseThrow();
        Optional<com.uxplima.shop.domain.ShopBlock> block = Containers.lookedAt(player);
        if (block.isEmpty()) {
            messages.send(player, Keys.UNKNOWN_SHOP);
            return;
        }
        scheduler.async(() -> {
            com.uxplima.shop.application.ShopOutcome outcome = shops.open(player.getUniqueId(), block.get(), true);
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    answers.say(player, outcome);
                }
            });
        });
    }

    @FromConfig(
            value = "iteminfo",
            fallbackName = "iteminfo",
            description = "Show the item in your hand as text for a config file")
    @Permission("uxmshop.admin.iteminfo")
    @PlayerOnly
    public void itemInfo(Sender sender) {
        Player player = sender.player().orElseThrow();
        org.bukkit.inventory.ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            messages.send(player, Keys.EMPTY_HAND);
            return;
        }
        messages.send(player, Keys.ADMIN_ITEM_INFO);
        for (String line : ItemLines.of(held)) {
            messages.send(player, Keys.ADMIN_ITEM_INFO_LINE, Text.placeholder("line", line));
        }
    }

    @FromConfig(
            value = "modifier-all",
            fallbackName = "modifier all",
            description = "Give a player a price multiplier for the whole shop")
    @Permission("uxmshop.admin.modifier")
    public void modifyEverything(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("factor") String factor) {
        withPlayer(sender, name, factor, (id, value) -> operator.modifyEverything(id, value));
    }

    @FromConfig(
            value = "modifier-section",
            fallbackName = "modifier section",
            description = "Give a player a price multiplier for one section")
    @Permission("uxmshop.admin.modifier")
    public void modifySection(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("factor") String factor) {
        withPlayer(sender, name, factor, (id, value) -> operator.modifySection(id, new SectionId(section), value));
    }

    @FromConfig(
            value = "modifier-line",
            fallbackName = "modifier line",
            description = "Give a player a price multiplier for one item")
    @Permission("uxmshop.admin.modifier")
    public void modifyLine(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("factor") String factor) {
        withPlayer(
                sender,
                name,
                factor,
                (id, value) -> operator.modifyLine(id, new SectionId(section), new LineId(line), value));
    }

    @FromConfig(
            value = "modifier-clear",
            fallbackName = "modifier clear",
            description = "Remove every price multiplier of a player")
    @Permission("uxmshop.admin.modifier")
    public void clearModifiers(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        scheduler.async(() -> {
            operator.clearModifiers(found.get());
            messages.send(sender.bukkit(), Keys.ADMIN_MODIFIER_CLEARED, Text.placeholder("player", name));
        });
    }

    @FromConfig(value = "resetprice", fallbackName = "resetprice", description = "Reset an item to its base price")
    @Permission("uxmshop.admin.reset")
    public void resetPrice(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line) {
        scheduler.async(() -> {
            operator.resetPrice(new SectionId(section), new LineId(line));
            messages.send(sender.bukkit(), Keys.ADMIN_PRICE_RESET, Text.placeholder("line", line));
        });
    }

    @FromConfig(value = "resetstock", fallbackName = "resetstock", description = "Reset the server stock of an item")
    @Permission("uxmshop.admin.reset")
    public void resetStock(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("direction") String direction) {
        Direction way = "sell".equalsIgnoreCase(direction) ? Direction.SELL : Direction.BUY;
        scheduler.async(() -> {
            operator.resetServerStock(new SectionId(section), new LineId(line), way);
            messages.send(sender.bukkit(), Keys.ADMIN_STOCK_RESET, Text.placeholder("line", line));
        });
    }

    @FromConfig(value = "resetquota", fallbackName = "resetquota", description = "Reset a player's limit on an item")
    @Permission("uxmshop.admin.reset")
    public void resetQuota(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String name,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("direction") String direction) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        Direction way = "sell".equalsIgnoreCase(direction) ? Direction.SELL : Direction.BUY;
        scheduler.async(() -> {
            operator.resetQuota(found.get(), new SectionId(section), new LineId(line), way);
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_QUOTA_RESET,
                    Text.placeholder("player", name),
                    Text.placeholder("line", line));
        });
    }

    private void withPlayer(Sender sender, String name, String factor, Modification work) {
        Optional<UUID> found = players.byName(name);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_PLAYER, Text.placeholder("player", name));
            return;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(factor);
        } catch (NumberFormatException notANumber) {
            messages.send(sender.bukkit(), Keys.NOT_A_NUMBER, Text.placeholder("input", factor));
            return;
        }
        scheduler.async(() -> {
            work.apply(found.get(), value);
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_MODIFIER_SET,
                    Text.placeholder("player", name),
                    Text.placeholder("factor", value.toPlainString()));
        });
    }

    private interface Modification {
        void apply(UUID player, BigDecimal factor);
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmshop.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
