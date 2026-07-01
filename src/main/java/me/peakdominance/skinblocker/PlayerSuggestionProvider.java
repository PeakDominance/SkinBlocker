package me.peakdominance.skinblocker;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

public class PlayerSuggestionProvider implements SuggestionProvider<FabricClientCommandSource> {
    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<FabricClientCommandSource> context, SuggestionsBuilder builder) {
        Collection<String> playerNames = context.getSource().getOnlinePlayerNames();
        String[] input = context.getInput().split(" ");
        for (String playerName : playerNames) {
            if (input.length > 1 && playerName.toLowerCase().startsWith(input[1].toLowerCase())) {
                builder.suggest(playerName);
            } else if (input.length <= 1) {
                builder.suggest(playerName);
            }
        }
        if (input.length > 1) {
            for (String blockedUsername : SkinBlocker.blockedUsernames) {
                String hashedUsername = String.valueOf(blockedUsername.toLowerCase().hashCode());
                if (hashedUsername.startsWith(input[1])) builder.suggest(hashedUsername);
            }
        }
        return builder.buildFuture();
    }
}