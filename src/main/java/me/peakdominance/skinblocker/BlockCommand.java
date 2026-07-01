package me.peakdominance.skinblocker;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;

public class BlockCommand {
    public static int execute(CommandContext<FabricClientCommandSource> context, String type) {
        String target = StringArgumentType.getString(context, "targetUsername");
        try {
            if (type.equals("texture") || type.equals("uuid")) {
                AbstractClientPlayer targetPlayer = context.getSource().getWorld().players().stream().filter((player) -> player.getName().getString().equalsIgnoreCase(target) || String.valueOf(player.getName().getString().toLowerCase().hashCode()).equals(target)).findFirst().orElse(null);
                if (targetPlayer == null) {
                    context.getSource().sendFeedback(Component.literal("> Target not found").withStyle(ChatFormatting.RED));
                    return Command.SINGLE_SUCCESS;
                }
                // <AbstractClientPlayer>#getPlayerInfo returns the info just fine for NPCs while <Minecraft>#getConnection#getPlayerInfo doesn't (which can be useful to check whether a Player entity is an NPC or not)
                String targetSkinTextureUrl =  ((PlayerInfoMixinInterface)((AbstractClientPlayerMixinInterface)targetPlayer).getPlayerInfo()).getRealSkinTextureUrl();
                if (targetSkinTextureUrl == null) {
                    context.getSource().sendFeedback(Component.literal("> Target has no skin").withStyle(ChatFormatting.RED));
                    return Command.SINGLE_SUCCESS;
                }
                switch (type) {
                    case "texture": {
                        if (SkinBlocker.blockedSkinTextures.removeIf((url) -> url.equals(targetSkinTextureUrl))) {
                            context.getSource().sendFeedback(Component.literal(String.format("> Successfully unblocked %s", targetSkinTextureUrl)).withStyle(ChatFormatting.RED));
                        } else {
                            SkinBlocker.blockedSkinTextures.addLast(targetSkinTextureUrl);
                            context.getSource().sendFeedback(Component.literal(String.format("> Successfully blocked %s", targetSkinTextureUrl)).withStyle(ChatFormatting.GREEN));
                        }
                        break;
                    }
                    case "uuid": {
                        if (SkinBlocker.blockedSkinUuids.removeIf((uuid) -> uuid.equals(targetPlayer.getStringUUID()))) {
                            context.getSource().sendFeedback(Component.literal(String.format("> Successfully unblocked %s", targetPlayer.getStringUUID())).withStyle(ChatFormatting.RED));
                        } else {
                            SkinBlocker.blockedSkinUuids.addLast(targetPlayer.getStringUUID());
                            context.getSource().sendFeedback(Component.literal(String.format("> Successfully blocked %s", targetPlayer.getStringUUID())).withStyle(ChatFormatting.GREEN));
                        }
                        break;
                    }
                }
            } else if (type.equals("username")) {
                if (SkinBlocker.blockedUsernames.removeIf((name) -> name.equalsIgnoreCase(target) || String.valueOf(name.toLowerCase().hashCode()).equals(target))) {
                    context.getSource().sendFeedback(Component.literal(String.format("> Successfully unblocked %s", target)).withStyle(ChatFormatting.RED));
                } else {
                    SkinBlocker.blockedUsernames.addLast(target);
                    context.getSource().sendFeedback(Component.literal(String.format("> Successfully blocked %s", target)).withStyle(ChatFormatting.GREEN));
                }
            }

            Files.writeString(SkinBlocker.configFilePath, SkinBlocker.generateConfigObject(SkinBlocker.blockedSkinTextures, SkinBlocker.blockedSkinUuids, SkinBlocker.blockedUsernames).toString());
            return Command.SINGLE_SUCCESS;
        } catch (NullPointerException e) {
            throw new Error(e);
        } catch (IOException e) {
            SkinBlocker.LOGGER.info("Failed to read/write; an I/O error occurred or the parent directory does not exist");
            throw new Error(e);
        }
    }
}