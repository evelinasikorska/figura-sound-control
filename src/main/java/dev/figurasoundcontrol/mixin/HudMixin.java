package dev.figurasoundcontrol.mixin;

import dev.figurasoundcontrol.SoundControlClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Shadow private int overlayMessageTime;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void drawSoundNotice(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (!((Hud) (Object) this).isHidden()) SoundControlClient.drawNotice(graphics, overlayMessageTime > 0);
    }
}
