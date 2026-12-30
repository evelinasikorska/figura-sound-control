package dev.figurasoundcontrol;

import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class AudioMix {
    private static final Set<ChannelHandle> HANDLES = Collections.newSetFromMap(new WeakHashMap<>());

    private AudioMix() {}

    public interface AvatarChannel {
        void fsc$tag(boolean ownAvatar, UUID owner);
        void fsc$refreshVolume();
    }

    public static synchronized void register(ChannelHandle handle, boolean ownAvatar, UUID owner) {
        // The tag is queued before LuaSound submits its initial gain and starts playback.
        handle.execute(channel -> ((AvatarChannel) channel).fsc$tag(ownAvatar, owner));
        HANDLES.add(handle);
    }

    public static synchronized void refresh() {
        HANDLES.removeIf(ChannelHandle::isStopped);
        for (ChannelHandle handle : List.copyOf(HANDLES)) {
            handle.execute(channel -> ((AvatarChannel) channel).fsc$refreshVolume());
        }
    }
}
