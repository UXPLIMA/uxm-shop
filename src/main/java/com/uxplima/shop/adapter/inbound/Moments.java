package com.uxplima.shop.adapter.inbound;

import java.util.List;

import org.bukkit.command.CommandSender;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public interface Moments {

    void fire(CommandSender who, List<String> lines, TagResolver... values);

    static Moments silent() {
        return (who, lines, values) -> {};
    }
}
