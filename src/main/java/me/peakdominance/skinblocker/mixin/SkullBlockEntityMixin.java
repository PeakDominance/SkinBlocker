package me.peakdominance.skinblocker.mixin;

import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SkullBlockEntity.class)
public class SkullBlockEntityMixin {
    @Inject(method = "getOwnerProfile", at = @At("RETURN"), cancellable = true)
    public void injected(CallbackInfoReturnable<ResolvableProfile> cir) {
        ResolvableProfile owner = cir.getReturnValue();
        if (owner != null && SkinBlocker.blockedSkinUuids.contains(owner.gameProfile().getId().toString())) {
            cir.setReturnValue(null);
        } else cir.setReturnValue(owner);
    }
}
