package dev.figurasoundcontrol;

/** A missing level follows the master slider. Muting never destroys that choice. */
public record PlayerMix(Integer volume, boolean muted, boolean favorite) {
    public static final PlayerMix DEFAULT = new PlayerMix(null, false, false);

    public PlayerMix {
        if (volume != null && (volume < 1 || volume > 100)) volume = null;
    }

    public int level(int master) {
        return volume == null ? master : volume;
    }

    public PlayerMix toggleMute() {
        return new PlayerMix(volume, !muted, favorite);
    }

    public PlayerMix toggleFavorite() {
        return new PlayerMix(volume, muted, !favorite);
    }

    public PlayerMix reset() {
        return new PlayerMix(null, muted, favorite);
    }

    // Called on the snapshot taken at mouse-down, not on intermediate drag values.
    public PlayerMix slide(int percent) {
        return percent == 0 ? new PlayerMix(volume, true, favorite) : new PlayerMix(percent, false, favorite);
    }
}
