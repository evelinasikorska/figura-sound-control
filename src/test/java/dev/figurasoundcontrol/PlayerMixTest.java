package dev.figurasoundcontrol;

public final class PlayerMixTest {
    public static void main(String[] args) {
        var inherited = PlayerMix.DEFAULT;
        var favorite = inherited.toggleFavorite();
        check(favorite.favorite(), "favorite");
        check(favorite.toggleMute().toggleMute().equals(favorite), "mute is reversible");
        check(favorite.slide(0).toggleMute().equals(favorite), "zero remembers inheritance");
        check(favorite.slide(0).toggleMute().level(40) == 40, "follow changed master");
        for (int percent = 1; percent <= 100; percent++) {
            var personal = favorite.slide(percent);
            check(personal.level(0) == percent && personal.level(100) == percent, "independent level");
            var zero = personal.slide(0);
            check(zero.muted() && zero.favorite(), "zero mutes without removing favorite");
            check(zero.toggleMute().equals(personal), "restore exact previous level");
            check(zero.reset().equals(favorite.toggleMute()), "right click preserves mute and star");
            check(zero.slide(percent).equals(personal), "positive value unmutes");
            check(personal.reset().toggleFavorite().equals(inherited), "drop empty override");
        }
        System.out.println("PlayerMix checks passed");
    }

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
