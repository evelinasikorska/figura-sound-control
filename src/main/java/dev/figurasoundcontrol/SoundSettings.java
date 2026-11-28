package dev.figurasoundcontrol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public record SoundSettings(boolean othersMuted, int othersVolume, boolean ownMuted, int ownVolume, boolean welcomed) {
    private static final System.Logger LOGGER = System.getLogger("Figura Sound Control");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("figura-sound-control.json");
    private static final SoundSettings DEFAULTS = new SoundSettings(false, 100, false, 100, false);
    private static volatile SoundSettings current = load();
    private static SoundSettings saved = current;

    public SoundSettings {
        othersVolume = Math.clamp(othersVolume, 0, 100);
        ownVolume = Math.clamp(ownVolume, 0, 100);
    }

    public static SoundSettings current() {
        return current;
    }

    public float gain(boolean ownAvatar) {
        if (ownAvatar) {
            return ownMuted ? 0 : ownVolume / 100.0f;
        }
        return othersMuted ? 0 : othersVolume / 100.0f;
    }

    public static void setMuted(boolean ownAvatar, boolean muted) {
        SoundSettings before = current;
        update(ownAvatar
                ? new SoundSettings(before.othersMuted, before.othersVolume, muted, before.ownVolume, before.welcomed)
                : new SoundSettings(muted, before.othersVolume, before.ownMuted, before.ownVolume, before.welcomed));
    }

    public static void setVolume(boolean ownAvatar, int volume) {
        SoundSettings before = current;
        update(ownAvatar
                ? new SoundSettings(before.othersMuted, before.othersVolume, before.ownMuted, volume, before.welcomed)
                : new SoundSettings(before.othersMuted, volume, before.ownMuted, before.ownVolume, before.welcomed));
    }

    public static void acknowledgeWelcome() {
        SoundSettings before = current;
        current = new SoundSettings(before.othersMuted, before.othersVolume, before.ownMuted, before.ownVolume, true);
    }

    private static void update(SoundSettings after) {
        SoundSettings before = current;
        current = after;
        if (before.gain(true) != after.gain(true) || before.gain(false) != after.gain(false)) {
            AudioMix.refresh();
        }
    }

    public static void save() {
        SoundSettings settings = current;
        if (settings.equals(saved)) {
            return;
        }

        try {
            Files.createDirectories(FILE.getParent());
            Path temp = Files.createTempFile(FILE.getParent(), "figura-sound-control-", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(settings) + System.lineSeparator());
                try {
                    Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
                }
                saved = settings;
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.ERROR, "Could not save " + FILE, exception);
        }
    }

    private static SoundSettings load() {
        if (Files.notExists(FILE)) {
            return DEFAULTS;
        }

        try (var reader = Files.newBufferedReader(FILE)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            return new SoundSettings(
                    readBoolean(json, "othersMuted"),
                    readVolume(json, "othersVolume"),
                    readBoolean(json, "ownMuted"),
                    readVolume(json, "ownVolume"),
                    readBoolean(json, "welcomed"));
        } catch (IOException | RuntimeException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read " + FILE + "; using defaults", exception);
            return DEFAULTS;
        }
    }

    private static boolean readBoolean(JsonObject json, String key) {
        var value = json == null ? null : json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
    }

    private static int readVolume(JsonObject json, String key) {
        var value = json == null ? null : json.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                ? (int) Math.round(Math.clamp(value.getAsDouble(), 0.0, 100.0)) : 100;
    }
}
