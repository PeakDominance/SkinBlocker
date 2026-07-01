package me.peakdominance.skinblocker.mixin;

import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @Shadow public Font getFont() { return null; } // dummy body
    /**
     * @author Matthew
     * @reason fixes nametag offset with blocked usernames
     */
    @ModifyArgs(method = "renderNameTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"))
    private void injected(Args args) {
        Component component = args.get(0);
        String hashedUsername = SkinBlocker.hashBlockedNames(component.getString());
        float f = (float)(-getFont().width(hashedUsername.equals(component.getString()) ? component : Component.literal(hashedUsername))) / 2.0F;
        args.set(1, f);
    }
}
