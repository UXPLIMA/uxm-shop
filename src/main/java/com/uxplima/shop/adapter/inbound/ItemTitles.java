package com.uxplima.shop.adapter.inbound;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmlib.item.VanillaNames;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ItemTitles {

    private ItemTitles() {}

    public static Component of(String material, Messages messages, CommandSender reader) {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(reader, "reader");
        Material known = Material.matchMaterial(material);
        return known == null
                ? Component.text(material)
                : VanillaNames.of(known, messages.catalog(), messages.localeOf(reader));
    }
}
