package com.uxplima.shop.adapter.inbound.command;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.shop.adapter.outbound.content.CatalogueEditor;
import com.uxplima.shop.adapter.outbound.item.BukkitSignatures;
import com.uxplima.shop.adapter.outbound.menu.MenuEditor;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = EditorCommand.KEY, fallbackName = "shopedit", description = "Edit the catalogue in game")
public final class EditorCommand {

    public static final String KEY = "shopedit";

    private final CatalogueEditor editor;
    private final MenuEditor windows;
    private final EditorAnswers answers;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Supplier<CurrencyId> currency;

    public EditorCommand(
            CatalogueEditor editor,
            MenuEditor windows,
            EditorAnswers answers,
            Messages messages,
            Scheduler scheduler,
            Supplier<CurrencyId> currency) {
        this.editor = Objects.requireNonNull(editor, "editor");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.currency = Objects.requireNonNull(currency, "currency");
    }

    @Subcommand("")
    @Permission("uxmshop.editor")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(
            value = "section",
            fallbackName = "section",
            description = "Start a section from nothing, with the item in your hand as its icon")
    @Permission("uxmshop.editor")
    @PlayerOnly
    public void section(Sender sender, @Arg("section") String section) {
        Player player = sender.player().orElseThrow();
        ItemDefinition icon = heldDefinition(player).orElse(ItemDefinition.of("chest", 1));
        SectionId id = new SectionId(section);
        scheduler.async(() -> answers.say(sender, editor.createSection(id, icon, currency.get())));
    }

    @FromConfig(value = "add", fallbackName = "add", description = "Add the item in your hand to a section, at a price")
    @Permission("uxmshop.editor")
    @PlayerOnly
    public void add(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("buy") String buy,
            @Arg("sell") String sell) {
        Player player = sender.player().orElseThrow();
        Optional<ItemDefinition> held = heldDefinition(player);
        if (held.isEmpty()) {
            messages.send(player, Keys.EMPTY_HAND);
            return;
        }
        CurrencyId money = currency.get();
        scheduler.async(() -> answers.say(
                sender,
                editor.addLine(
                        new SectionId(section),
                        new LineId(line),
                        held.get(),
                        price(buy, money),
                        price(sell, money),
                        money,
                        MatchMode.materialOnly())));
    }

    @FromConfig(value = "price", fallbackName = "price", description = "Change what one line charges")
    @Permission("uxmshop.editor")
    public void price(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("buy") String buy,
            @Arg("sell") String sell) {
        CurrencyId money = currency.get();
        scheduler.async(() -> answers.say(
                sender,
                editor.reprice(new SectionId(section), new LineId(line), price(buy, money), price(sell, money))));
    }

    @FromConfig(value = "match", fallbackName = "match", description = "Change how strictly one line matches an item")
    @Permission("uxmshop.editor")
    public void match(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line,
            @Arg("mode") String mode) {
        MatchMode parsed;
        try {
            parsed = MatchMode.parse(mode);
        } catch (IllegalArgumentException unknown) {
            messages.send(sender.bukkit(), Keys.NOT_A_NUMBER, Text.placeholder("input", mode));
            return;
        }
        scheduler.async(() -> answers.say(sender, editor.rematch(new SectionId(section), new LineId(line), parsed)));
    }

    @FromConfig(value = "remove", fallbackName = "remove", description = "Take one line out of a section")
    @Permission("uxmshop.editor")
    public void remove(
            Sender sender,
            @Arg("section") @SuggestUsing(SectionSuggestions.KEY) String section,
            @Arg("line") String line) {
        scheduler.async(() -> answers.say(sender, editor.removeLine(new SectionId(section), new LineId(line))));
    }

    @FromConfig(
            value = "tiles",
            fallbackName = "tiles",
            description = "Name the tiles of a window, so a move needs no reading of the file")
    @Permission("uxmshop.editor")
    public void tiles(Sender sender, @Arg("window") @SuggestUsing(MenuSuggestions.KEY) String window) {
        scheduler.async(() -> answers.say(sender, windows.tiles(window)));
    }

    @FromConfig(value = "move", fallbackName = "move", description = "Move one tile of a window to another slot")
    @Permission("uxmshop.editor")
    public void move(
            Sender sender,
            @Arg("window") @SuggestUsing(MenuSuggestions.KEY) String window,
            @Arg("tile") String tile,
            @Arg("slot") String slot) {
        int seat;
        try {
            seat = Integer.parseInt(slot.strip());
        } catch (NumberFormatException notANumber) {
            messages.send(sender.bukkit(), Keys.NOT_A_NUMBER, Text.placeholder("input", slot));
            return;
        }
        scheduler.async(() -> answers.say(sender, windows.move(window, tile, seat)));
    }

    @FromConfig(
            value = "icon",
            fallbackName = "icon",
            description = "Draw one tile of a window from the item in your hand")
    @Permission("uxmshop.editor")
    @PlayerOnly
    public void icon(
            Sender sender, @Arg("window") @SuggestUsing(MenuSuggestions.KEY) String window, @Arg("tile") String tile) {
        Player player = sender.player().orElseThrow();
        Optional<ItemDefinition> held = heldDefinition(player);
        if (held.isEmpty()) {
            messages.send(player, Keys.EMPTY_HAND);
            return;
        }
        String material = held.get().material().toUpperCase(Locale.ROOT);
        scheduler.async(() -> answers.say(sender, windows.icon(window, tile, material)));
    }

    private static Optional<ItemDefinition> heldDefinition(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            return Optional.empty();
        }
        return Optional.of(new ItemDefinition(
                BukkitSignatures.of(held).material(),
                held.getAmount(),
                BukkitSignatures.of(held).fields()));
    }

    private static Optional<Money> price(String written, CurrencyId currency) {
        if (written.isBlank() || "-".equals(written) || "none".equalsIgnoreCase(written)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Money(currency, new BigDecimal(written)));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }
}
