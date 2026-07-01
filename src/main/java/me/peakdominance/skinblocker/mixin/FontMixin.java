package me.peakdominance.skinblocker.mixin;

import me.peakdominance.skinblocker.SkinBlocker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Mixin(Font.class)
public class FontMixin {
    @ModifyArg(method = "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;renderText(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)F", ordinal = 0))
    private String injected(String string) {
        return (Minecraft.getInstance().screen != null && Minecraft.getInstance().screen.isPauseScreen()) ? string : SkinBlocker.hashBlockedNames(string);
    }

    @ModifyArg(method = "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;renderText(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)F", ordinal = 0))
    private FormattedCharSequence injected(FormattedCharSequence formattedCharSequence) {
        return (Minecraft.getInstance().screen != null && Minecraft.getInstance().screen.isPauseScreen()) ? formattedCharSequence : hashBlockedNames(formattedCharSequence);
    }

    @Unique
    private static FormattedCharSequence hashBlockedNames(FormattedCharSequence sequence) {
        if (SkinBlocker.blockedUsernames.isEmpty()) return sequence;
        StringBuilder builder = new StringBuilder();
        List<Component> components = new ArrayList<>();
        sequence.accept((index, style, codePoint) -> {
            builder.appendCodePoint(codePoint);
            components.addLast(Component.literal(Character.toString(codePoint)).withStyle(style));
            return true;
        });

        Pattern pattern = Pattern.compile(String.join("|", SkinBlocker.blockedUsernames), Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(builder.toString());
        if (matcher.find()) {
            matcher.reset();
            while (matcher.find()) {
                int index = matcher.start(matcher.groupCount());
                int endIndex = matcher.end(matcher.groupCount());
                if (endIndex > index+1 && index >= 0) components.subList(index+1, endIndex).clear();
                components.set(index, Component.literal(String.valueOf(matcher.group().toLowerCase().hashCode())).withStyle(components.get(index).getStyle()));
                matcher.appendReplacement(builder, " ");
            }
        }
        return componentsToCharSequence(components);
    }

    @Unique
    private static FormattedCharSequence componentsToCharSequence(List<Component> components) {
        List<FormattedCharSequence> sequences = new ArrayList<>();
        for (Component component : components) {
            sequences.addLast(FormattedCharSequence.forward(component.getString(), component.getStyle()));
        }
        return FormattedCharSequence.fromList(sequences);
    }
}