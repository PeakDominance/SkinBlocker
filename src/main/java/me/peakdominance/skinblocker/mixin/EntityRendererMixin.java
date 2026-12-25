package me.peakdominance.skinblocker.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @ModifyReturnValue(method = "getNameTag", at = @At("RETURN"))
    private Component modified(@Nullable Component original) {
        if (original == null) return original;
        String hashedUsername = SkinBlocker.hashBlockedNames(original.getString());
        if (!hashedUsername.equals(original.getString())) return Component.literal(SkinBlocker.hashBlockedNames(original.getString()));
        return original;
    }
}
