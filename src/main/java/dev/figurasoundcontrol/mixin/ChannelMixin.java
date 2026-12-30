package dev.figurasoundcontrol.mixin;

import com.mojang.blaze3d.audio.Channel;
import dev.figurasoundcontrol.AudioMix.AvatarChannel;
import dev.figurasoundcontrol.SoundSettings;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Channel.class)
abstract class ChannelMixin implements AvatarChannel {
    @Shadow public abstract void setVolume(float volume);

    @Unique private boolean fsc$avatarChannel;
    @Unique private boolean fsc$ownAvatar;
    @Unique private UUID fsc$owner;
    @Unique private float fsc$baseVolume = 1.0f;

    @Override
    public void fsc$tag(boolean ownAvatar, UUID owner) {
        fsc$owner = owner;
        fsc$ownAvatar = ownAvatar;
        fsc$avatarChannel = true;
    }

    @Override
    public void fsc$refreshVolume() {
        if (fsc$avatarChannel) {
            setVolume(fsc$baseVolume);
        }
    }

    @ModifyVariable(method = "setVolume", at = @At("HEAD"), argsOnly = true)
    private float applyAvatarGain(float volume) {
        if (!fsc$avatarChannel) {
            return volume;
        }
        fsc$baseVolume = volume;
        return volume * SoundSettings.current().gain(fsc$ownAvatar, fsc$owner);
    }
}
