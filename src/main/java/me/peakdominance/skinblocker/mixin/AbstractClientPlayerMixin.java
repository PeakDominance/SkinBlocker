package me.peakdominance.skinblocker.mixin;

import me.peakdominance.skinblocker.AbstractClientPlayerMixinInterface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin implements AbstractClientPlayerMixinInterface {
    @Nullable @Shadow
    private PlayerInfo playerInfo;
    /**
     * @author Matthew
     * @reason player info freedom
     */
    @Nullable @Overwrite
    public PlayerInfo getPlayerInfo() {
        if (this.playerInfo == null && Minecraft.getInstance().getConnection() != null) {
            this.playerInfo = Minecraft.getInstance().getConnection().getPlayerInfo(((AbstractClientPlayer)(Object)this).getUUID());
        }
        return this.playerInfo;
    }
}
