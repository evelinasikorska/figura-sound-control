package dev.figurasoundcontrol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

/** Immutable snapshots, published on the client thread and read on the sound thread. */
public record SoundSettings(boolean othersMuted, int othersVolume, boolean ownMuted, int ownVolume,
                            boolean welcomed, boolean favoritesOnly, boolean showIcons, Map<UUID, PlayerMix> players) {
    private static final System.Logger LOGGER = System.getLogger("Figura Sound Control");
    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT).setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("figura-sound-control.json");
    private static final SoundSettings DEFAULTS = new SoundSettings(false, 100, false, 100, false, false, true, Map.of());
    private static final java.util.concurrent.Executor WRITER =
            Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("Figura settings").factory());
    private static boolean backupRequired;
    private record Preview(UUID id, PlayerMix mix) {}
    private static volatile Preview preview;
    private static volatile SoundSettings current = load();
    private static SoundSettings saved = current;

    public SoundSettings {
        players = Map.copyOf(players);
        othersVolume = Math.clamp(othersVolume, 0, 100);
        ownVolume = Math.clamp(ownVolume, 0, 100);
    }

    public static SoundSettings current() {
        return current;
    }

    public PlayerMix player(UUID id) {
        Preview drag = preview;
        if (drag != null && drag.id.equals(id)) return drag.mix;
        return id == null ? PlayerMix.DEFAULT : players.getOrDefault(id, PlayerMix.DEFAULT);
    }

    public float gain(boolean ownAvatar, UUID id) {
        if (ownAvatar) {
            return ownMuted ? 0 : ownVolume / 100.0f;
        }
        PlayerMix mix = player(id);
        if (othersMuted && !(favoritesOnly && mix.favorite())) return 0;
        return mix.muted() ? 0 : mix.level(othersVolume) / 100.0f;
    }

    static void preview(UUID id, PlayerMix mix) {
        if (preview != null && !preview.id.equals(id)) commitPreview();
        float before = current.gain(false, id);
        preview = new Preview(id, mix);
        if (before != current.gain(false, id)) AudioMix.refresh(id);
    }

    static void commitPreview() {
        Preview drag = preview;
        if (drag != null) {
            store(drag.id, drag.mix);
            preview = null;
        }
    }

    public static void put(UUID id, PlayerMix mix) {
        commitPreview();
        float before = current.gain(false, id);
        store(id, mix);
        if (before != current.gain(false, id)) AudioMix.refresh(id);
    }

    private static void store(UUID id, PlayerMix mix) {
        SoundSettings s = current;
        if (s.players.getOrDefault(id, PlayerMix.DEFAULT).equals(mix)) return;
        var players = new HashMap<>(s.players);
        if (mix.equals(PlayerMix.DEFAULT)) players.remove(id);
        else players.put(id, mix);
        current = new SoundSettings(s.othersMuted, s.othersVolume, s.ownMuted, s.ownVolume,
                s.welcomed, s.favoritesOnly, s.showIcons, players);
    }

    public static void toggleIcons() {
        SoundSettings s = current;
        current = new SoundSettings(s.othersMuted, s.othersVolume, s.ownMuted, s.ownVolume,
                s.welcomed, s.favoritesOnly, !s.showIcons, s.players);
    }

    public static void toggleFavoritesMode() {
        SoundSettings s = current;
        update(new SoundSettings(s.othersMuted, s.othersVolume, s.ownMuted, s.ownVolume,
                s.welcomed, !s.favoritesOnly, s.showIcons, s.players));
    }

    public static void setMuted(boolean ownAvatar, boolean muted) {
        SoundSettings s = current;
        update(new SoundSettings(ownAvatar ? s.othersMuted : muted, s.othersVolume,
                ownAvatar ? muted : s.ownMuted, s.ownVolume, s.welcomed, s.favoritesOnly, s.showIcons, s.players));
    }

    public static void setVolume(boolean ownAvatar, int volume) {
        SoundSettings s = current;
        update(new SoundSettings(s.othersMuted, ownAvatar ? s.othersVolume : volume,
                s.ownMuted, ownAvatar ? volume : s.ownVolume, s.welcomed, s.favoritesOnly, s.showIcons, s.players));
    }

    public static void acknowledgeWelcome() {
        SoundSettings s = current;
        current = new SoundSettings(s.othersMuted, s.othersVolume, s.ownMuted, s.ownVolume,
                true, s.favoritesOnly, s.showIcons, s.players);
    }

    private static void update(SoundSettings after) {
        if (current.equals(after)) return;
        current = after;
        AudioMix.refresh();
    }

    public static CompletableFuture<Void> save() {
        commitPreview();
        SoundSettings snapshot = current;
        return CompletableFuture.runAsync(() -> write(snapshot), WRITER);
    }

    private static void write(SoundSettings settings) {
        if (settings.equals(saved)) {
            return;
        }

        try {
            Files.createDirectories(FILE.getParent());
            if (backupRequired) {
                Path backup = FILE.resolveSibling(FILE.getFileName() + "." + UUID.randomUUID() + ".bak");
                Files.copy(FILE, backup);
                backupRequired = false;
                LOGGER.log(System.Logger.Level.WARNING, "Backed up unreadable settings to " + backup);
            }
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
            if (json == null) throw new IOException("Empty configuration");
            Map<UUID, PlayerMix> players = new HashMap<>();
            if (json.has("players") && !json.get("players").isJsonObject()) backupRequired = true;
            if (json.has("players") && json.get("players").isJsonObject()) {
                json.getAsJsonObject("players").entrySet().forEach(entry -> {
                    try {
                        UUID id = UUID.fromString(entry.getKey());
                        PlayerMix mix = GSON.fromJson(entry.getValue(), PlayerMix.class);
                        if (mix == null) backupRequired = true;
                        else if (!mix.equals(PlayerMix.DEFAULT)) players.put(id, mix);
                    } catch (RuntimeException malformed) {
                        backupRequired = true;
                        LOGGER.log(System.Logger.Level.WARNING, "Skipped invalid player setting: " + entry.getKey());
                    }
                });
            }
            return new SoundSettings(
                    readBoolean(json, "othersMuted"),
                    readVolume(json, "othersVolume"),
                    readBoolean(json, "ownMuted"),
                    readVolume(json, "ownVolume"),
                    readBoolean(json, "welcomed"),
                    readBoolean(json, "favoritesOnly"),
                    !json.has("showIcons") || readBoolean(json, "showIcons"), players);
        } catch (IOException | RuntimeException exception) {
            backupRequired = true;
            LOGGER.log(System.Logger.Level.WARNING, "Could not read " + FILE + "; using defaults", exception);
            return DEFAULTS;
        }
    }

    private static boolean readBoolean(JsonObject json, String key) {
        var value = json.get(key);
        if (value == null) return false;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean();
        backupRequired = true;
        return false;
    }

    private static int readVolume(JsonObject json, String key) {
        var value = json.get(key);
        if (value == null) return 100;
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            return (int) Math.round(Math.clamp(value.getAsDouble(), 0.0, 100.0));
        }
        backupRequired = true;
        return 100;
    }
}
