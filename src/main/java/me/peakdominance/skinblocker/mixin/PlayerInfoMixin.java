package me.peakdominance.skinblocker.mixin;

import com.mojang.authlib.GameProfile;
import me.peakdominance.skinblocker.PlayerInfoMixinInterface;
import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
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
		if (skin.textureUrl() == null) {
            cir.setReturnValue(skin);
            return;
        } else {
			if (SkinBlocker.blockedSkinTextures.contains(skin.textureUrl()) || SkinBlocker.blockedSkinUuids.contains(profile.getId().toString())) {
				cir.setReturnValue(new PlayerSkin(
						ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png"),
						null,
						null,
						null,
						PlayerSkin.Model.WIDE,
						true));
				return;
			}
		}

		cir.setReturnValue(skin);
	}

	public String getRealSkinTextureUrl() {
		return this.skinLookup.get().textureUrl();
	}
}
