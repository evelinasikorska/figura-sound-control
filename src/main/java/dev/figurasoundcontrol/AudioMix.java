package dev.figurasoundcontrol;

import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class AudioMix {
    private static final Map<ChannelHandle, UUID> HANDLES = new WeakHashMap<>();

    private AudioMix() {}

    public interface AvatarChannel {
        void fsc$tag(boolean ownAvatar, UUID owner);
        void fsc$refreshVolume();
    }

    public static synchronized void register(ChannelHandle handle, boolean ownAvatar, UUID owner) {
        // The tag is queued before LuaSound submits its initial gain and starts playback.
        handle.execute(channel -> ((AvatarChannel) channel).fsc$tag(ownAvatar, owner));
        HANDLES.put(handle, ownAvatar ? null : owner);
    }

    public static void refresh() {
        refresh(null);
    }

    public static synchronized void refresh(UUID owner) {
        HANDLES.keySet().removeIf(ChannelHandle::isStopped);
        HANDLES.forEach((handle, id) -> {
            if (owner == null || owner.equals(id)) {
                handle.execute(channel -> ((AvatarChannel) channel).fsc$refreshVolume());
            }
        });
    }
}
