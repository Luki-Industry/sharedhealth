package dev.neddslayer.sharedhealth.mixin.client;

import dev.neddslayer.sharedhealth.client.SharedHealthClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(
            method = "renderOverlayMessage",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithBackground(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIII)I",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void sharedhealth$captureActionbarPosition(DrawContext drawContext, RenderTickCounter tickCounter, CallbackInfo ci) {
        float actionbarTextY = drawContext.getMatrices()
                .peek()
                .getPositionMatrix()
                .getTranslation(new Vector3f())
                .y - 4.0f;
        SharedHealthClient.recordActionbarPosition(actionbarTextY, drawContext.getScaledWindowHeight());
    }
}
