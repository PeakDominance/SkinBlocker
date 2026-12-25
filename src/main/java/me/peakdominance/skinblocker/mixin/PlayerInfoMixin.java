package me.peakdominance.skinblocker.mixin;

import com.mojang.authlib.GameProfile;
import me.peakdominance.skinblocker.PlayerInfoMixinInterface;
import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.function.Supplier;

@Mixin(PlayerInfo.class)
public class PlayerInfoMixin implements PlayerInfoMixinInterface {
	@Mutable @Final @Shadow
	private final Supplier<PlayerSkin> skinLookup;
	@Mutable @Final @Shadow
	private final GameProfile profile;
	public PlayerInfoMixin(Supplier<PlayerSkin> skinLookup, GameProfile profile) {
        this.skinLookup = skinLookup;
        this.profile = profile;
    }

	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void injected(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin skin = cir.getReturnValue();
		if (!(skin.body() instanceof ClientAsset.DownloadedTexture)) {
            cir.setReturnValue(skin);
            return;
        } else {
			if (SkinBlocker.blockedSkinTextures.contains(((ClientAsset.DownloadedTexture) skin.body()).url()) || SkinBlocker.blockedSkinUuids.contains(profile.id().toString()) || (SkinBlocker.skinsToggled && Minecraft.getInstance().player != null && !profile.name().equals(Minecraft.getInstance().player.getName().getString()))) {
				cir.setReturnValue(new PlayerSkin(
                        new ClientAsset.ResourceTexture(Identifier.parse("minecraft"), Identifier.parse("textures/entity/player/wide/steve.png")),
						null,
						null,
						PlayerModelType.WIDE,
						true));
				return;
			}
		}

		cir.setReturnValue(skin);
	}

	public String getRealSkinTextureUrl() {
		if (!(this.skinLookup.get().body() instanceof ClientAsset.DownloadedTexture)) return null;
		return ((ClientAsset.DownloadedTexture) this.skinLookup.get().body()).url();
	}
}
