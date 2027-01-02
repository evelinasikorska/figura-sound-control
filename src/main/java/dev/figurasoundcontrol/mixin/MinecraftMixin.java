package dev.figurasoundcontrol.mixin;

import dev.figurasoundcontrol.SoundControlScreen;
import dev.figurasoundcontrol.SoundControlClient;
import dev.figurasoundcontrol.SoundSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void openWelcomeAtMainMenu(CallbackInfo info) {
        Minecraft client = (Minecraft) (Object) this;
        SoundControlClient.tick(client);
        if (!SoundSettings.current().welcomed() && client.gui.overlay() == null
                && client.gui.screen() instanceof TitleScreen title) {
            client.gui.setScreen(new SoundControlScreen(title, true));
        }
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void saveOnShutdown(CallbackInfo info) {
        SoundSettings.save().join();
    }
}
