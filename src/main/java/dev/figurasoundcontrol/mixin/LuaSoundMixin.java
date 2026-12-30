package dev.figurasoundcontrol.mixin;

import dev.figurasoundcontrol.AudioMix;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import org.figuramc.figura.avatar.Avatar;
import org.figuramc.figura.lua.api.sound.LuaSound;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LuaSound.class, remap = false)
abstract class LuaSoundMixin {
    @Shadow @Final private Avatar owner;
    @Shadow private ChannelHandle handle;

    @Inject(method = "play", at = @At(value = "INVOKE",
            target = "Lorg/figuramc/figura/ducks/SoundEngineAccessor;figura$addSound(Lorg/figuramc/figura/lua/api/sound/LuaSound;)V"))
    private void tagNewAvatarChannel(CallbackInfoReturnable<LuaSound> info) {
        AudioMix.register(handle, owner.isHost, owner.owner);
    }
}
