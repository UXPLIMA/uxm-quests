package com.uxplima.quests.adapter.inbound.command;

import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.quests.domain.GroupSpec;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class GroupSuggestions implements SuggestionSource {

    public static final String KEY = "groups";

    private final Supplier<Collection<GroupSpec>> groups;

    public GroupSuggestions(Supplier<Collection<GroupSpec>> groups) {
        this.groups = Objects.requireNonNull(groups, "groups");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (GroupSpec group : groups.get()) {
            if (group.id().value().startsWith(typed)) {
                builder.suggest(group.id().value());
            }
        }
        return builder.buildFuture();
    }
}
