package com.uxplima.shop.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class MenuSuggestions implements SuggestionSource {

    public static final String KEY = "windows";

    private final Supplier<List<String>> windows;

    public MenuSuggestions(Supplier<List<String>> windows) {
        this.windows = Objects.requireNonNull(windows, "windows");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String window : windows.get()) {
            if (window.startsWith(typed)) {
                builder.suggest(window);
            }
        }
        return builder.buildFuture();
    }
}
