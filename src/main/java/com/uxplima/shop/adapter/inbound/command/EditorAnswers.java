package com.uxplima.shop.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.shop.adapter.outbound.content.CatalogueEditor;
import com.uxplima.shop.adapter.outbound.menu.MenuEditor;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class EditorAnswers {

    private final Messages messages;

    public EditorAnswers(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void say(Sender sender, CatalogueEditor.Result result) {
        switch (result) {
            case CatalogueEditor.Result.Written written ->
                messages.send(sender.bukkit(), Keys.ADMIN_EDITOR_SAVED, Text.placeholder("file", written.file()));
            case CatalogueEditor.Result.NoSection missing ->
                messages.send(
                        sender.bukkit(),
                        Keys.UNKNOWN_SECTION,
                        Text.placeholder("section", missing.section().value()));
            case CatalogueEditor.Result.NoLine missing -> messages.send(sender.bukkit(), Keys.UNKNOWN_LINE);
            case CatalogueEditor.Result.Exists already ->
                messages.send(
                        sender.bukkit(),
                        Keys.ADMIN_EDITOR_FAILED,
                        Text.placeholder("file", already.section().value() + ".conf"));
            case CatalogueEditor.Result.Failed failed ->
                messages.send(sender.bukkit(), Keys.ADMIN_EDITOR_FAILED, Text.placeholder("file", failed.file()));
        }
    }

    public void say(Sender sender, MenuEditor.Result result) {
        switch (result) {
            case MenuEditor.Result.Written written -> {
                messages.send(sender.bukkit(), Keys.ADMIN_EDITOR_SAVED, Text.placeholder("file", written.file()));
                messages.send(sender.bukkit(), Keys.ADMIN_MENU_REWRITTEN);
            }
            case MenuEditor.Result.Listed listed -> listed(sender, listed);
            case MenuEditor.Result.NoMenu missing ->
                messages.send(sender.bukkit(), Keys.ADMIN_MENU_UNKNOWN, Text.placeholder("menu", missing.menu()));
            case MenuEditor.Result.NoTile missing ->
                messages.send(sender.bukkit(), Keys.ADMIN_TILE_UNKNOWN, Text.placeholder("tile", missing.tile()));
            case MenuEditor.Result.OneSlotOnly wide ->
                messages.send(sender.bukkit(), Keys.ADMIN_TILE_REGION, Text.placeholder("tile", wide.tile()));
            case MenuEditor.Result.PluginFills filled ->
                messages.send(sender.bukkit(), Keys.ADMIN_TILE_FILLED, Text.placeholder("tile", filled.tile()));
            case MenuEditor.Result.OffTheWindow off ->
                messages.send(
                        sender.bukkit(),
                        Keys.ADMIN_SLOT_OFF_WINDOW,
                        Text.placeholder("slot", String.valueOf(off.slot())),
                        Text.placeholder("last", String.valueOf(off.last())));
            case MenuEditor.Result.Failed failed ->
                messages.send(sender.bukkit(), Keys.ADMIN_EDITOR_FAILED, Text.placeholder("file", failed.file()));
        }
    }

    private void listed(Sender sender, MenuEditor.Result.Listed listed) {
        messages.send(sender.bukkit(), Keys.ADMIN_TILES, Text.placeholder("menu", listed.menu()));
        for (MenuEditor.Tile tile : listed.tiles()) {
            messages.send(
                    sender.bukkit(),
                    Keys.ADMIN_TILES_LINE,
                    Text.placeholder("tile", tile.id()),
                    Text.placeholder("slots", tile.slots()));
        }
    }
}
