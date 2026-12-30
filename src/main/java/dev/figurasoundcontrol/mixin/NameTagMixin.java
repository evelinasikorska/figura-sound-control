package dev.figurasoundcontrol.mixin;

import dev.figurasoundcontrol.NameBadge;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SubmitNodeCollection.class)
abstract class NameTagMixin {
    @Shadow @Final public SimpleFeatureRenderPhase nameTags;

    @Inject(method = "submitNameTagPart", at = @At("HEAD"))
    private void captureLine(TextFeatureRenderer.Submit line, CallbackInfo ci) {
        NameBadge.observe(line, nameTags);
    }
}
