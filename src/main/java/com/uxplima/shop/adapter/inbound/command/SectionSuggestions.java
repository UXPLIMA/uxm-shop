package com.uxplima.shop.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.shop.domain.Catalogue;
import com.uxplima.shop.domain.Section;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class SectionSuggestions implements SuggestionSource {

    public static final String KEY = "sections";

    private final Supplier<Catalogue> catalogue;

    public SectionSuggestions(Supplier<Catalogue> catalogue) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Section section : catalogue.get().sections()) {
            if (section.id().value().startsWith(typed)) {
                builder.suggest(section.id().value());
            }
        }
        return builder.buildFuture();
    }
}
