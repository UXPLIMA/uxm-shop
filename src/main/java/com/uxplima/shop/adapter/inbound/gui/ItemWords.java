package com.uxplima.shop.adapter.inbound.gui;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MetaField;
import com.uxplima.uxmlib.item.VanillaNames;
import com.uxplima.uxmlib.text.message.MessageCatalog;

final class ItemWords {

    private ItemWords() {}

    static String of(ItemSignature signature, MessageCatalog catalogue, Locale locale) {
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(catalogue, "catalogue");
        Objects.requireNonNull(locale, "locale");
        String named = signature.field(MetaField.NAME).trim();
        if (!named.isBlank()) {
            return MiniMessage.miniMessage().escapeTags(named);
        }
        Material known = Material.matchMaterial(signature.material());
        return known == null ? written(signature.material()) : VanillaNames.mini(known, catalogue, locale);
    }

    private static String written(String material) {
        StringBuilder words = new StringBuilder(material.length());
        boolean opening = true;
        for (int index = 0; index < material.length(); index++) {
            char letter = material.charAt(index);
            if (letter == '_') {
                words.append(' ');
                opening = true;
                continue;
            }
            words.append(opening ? Character.toUpperCase(letter) : letter);
            opening = false;
        }
        return words.toString();
    }
}
