package me.peakdominance.skinblocker;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

public class TestCommand {
    public static int execute(CommandContext<FabricClientCommandSource> context) {
        System.out.println(SkinBlocker.blockedSkinUuids);

        return Command.SINGLE_SUCCESS;
    }
}