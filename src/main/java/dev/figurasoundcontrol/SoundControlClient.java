package dev.figurasoundcontrol;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class SoundControlClient implements ClientModInitializer {
    private static final FontDescription ICONS = new FontDescription.Resource(
            Identifier.fromNamespaceAndPath("figura_sound_control", "icons"));
    private static final long HOLD_MS = 400;
    private static KeyMapping key;
    private static Press press;
    private static Component notice;
    private static long noticeUntil;

    private record Press(ClientLevel world, UUID target, long started) {}

    @Override
    public void onInitializeClient() {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.figura_sound_control.player",
                InputConstants.KEY_Y, KeyMapping.Category.MULTIPLAYER));
    }

    static Component message(String name, Object... args) {
        return Component.translatable("figura_sound_control." + name, args);
    }

    public static Component glyph(int index) {
        return Component.literal(Character.toString(0xE000 + index)).withStyle(style -> style.withFont(ICONS));
    }

    private static long now() {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
    }

    public static void tick(Minecraft mc) {
        if (key == null) return;
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        if (mc.level == null || mc.player == null || mc.gui.screen() != null
                || mc.gui.overlay() != null || !mc.isWindowActive()) {
            press = null;
            if (mc.level == null) notice = null;
            return;
        }
        if (press != null && press.world != mc.level) press = null;
        if (clicked && press == null) press = new Press(mc.level, pick(mc), now());
        if (press == null) return;
        UUID target = press.target;
        if (now() - press.started >= HOLD_MS) {
            press = null;
            mc.gui.setScreen(new PlayersScreen(null, target));
        } else if (!key.isDown()) {
            press = null;
            if (target != null) toggle(mc, target);
        }
    }

    // Only run the ray test on key-down. Its length is derived from each loaded
    // player's box, independent of the held item's interaction reach.
    static UUID pick(Minecraft mc) {
        var camera = mc.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        Vec3 direction = new Vec3(camera.forwardVector()).normalize();
        double nearest = Double.POSITIVE_INFINITY;
        UUID picked = null;
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player == mc.player || player.isRemoved() || player.isInvisibleTo(mc.player)
                    || !player.shouldRender(eye.x, eye.y, eye.z)) continue;
            var box = player.getBoundingBox();
            double length = eye.distanceTo(box.getCenter()) + box.getSize() * 2;
            var hit = box.clip(eye, eye.add(direction.scale(length)));
            if (hit.isEmpty()) continue;
            double distance = eye.distanceToSqr(hit.get());
            if (distance >= nearest || !unobstructed(mc, eye, hit.get())) continue;
            nearest = distance;
            picked = player.getUUID();
        }
        return picked;
    }

    public static boolean unobstructed(Minecraft mc, Vec3 eye, Vec3 point) {
        return mc.level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS;
    }

    static void toggle(Minecraft mc, UUID target) {
        var player = mc.level.getPlayerByUUID(target);
        if (player == null || player == mc.player) return;
        PlayerMix next = SoundSettings.current().player(target).toggleMute();
        SoundSettings.put(target, next);
        SoundSettings.save();
        String name = player.getGameProfile().name();
        var text = message(next.muted() ? "notice.muted" : "notice.restored", name);
        mc.gui.hud.getChat().addClientSystemMessage(Component.literal("Figura · ").withColor(0x62C9E5)
                .append(text.copy().withColor(0xBDBDBD)));
        notice = Component.empty().append(glyph(next.muted() ? 0 : 1)).append(" ").append(text);
        noticeUntil = now() + 2000;
    }

    public static void drawNotice(GuiGraphicsExtractor g, boolean occupied) {
        if (notice == null) return;
        long remaining = noticeUntil - now();
        if (remaining <= 0) {
            notice = null;
            return;
        }
        int alpha = (int) Math.min(255, remaining * 255 / 450);
        if (alpha < 5) return;
        g.centeredText(Minecraft.getInstance().font, notice, g.guiWidth() / 2,
                g.guiHeight() - (occupied ? 86 : 72), (alpha << 24) | 0xFFFFFF);
    }
}
