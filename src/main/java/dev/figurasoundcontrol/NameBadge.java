package dev.figurasoundcontrol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Track only the actual name submission, never the score or the see-through pass. */
public final class NameBadge {
    private static final ThreadLocal<NameBadge> ACTIVE = new ThreadLocal<>();
    private static final Component NOTE = SoundControlClient.glyph(0);
    private float left = Float.POSITIVE_INFINITY;
    private float baseline;
    private TextFeatureRenderer.Submit line;
    private SimpleFeatureRenderPhase output;

    public static boolean visible(EntityRenderState state) {
        if (!(state instanceof AvatarRenderState avatar) || state.isInvisible) return false;
        SoundSettings settings = SoundSettings.current();
        Minecraft mc = Minecraft.getInstance();
        if (!settings.showIcons() || settings.players().isEmpty() || mc.level == null || mc.player == null
                || mc.gui.hud.isHidden() || !(mc.level.getEntity(avatar.id) instanceof Player player)
                || player == mc.player || !settings.player(player.getUUID()).muted()) return false;
        return SoundControlClient.unobstructed(mc, mc.gameRenderer.mainCamera().position(), player.getEyePosition());
    }

    public static void begin() {
        ACTIVE.set(new NameBadge());
    }

    // NoFigura can replace the label, split it into lines and change its transformation.
    // Reuse the final pose and position just outside the widest line.
    public static void observe(TextFeatureRenderer.Submit part, SimpleFeatureRenderPhase phase) {
        NameBadge badge = ACTIVE.get();
        if (badge == null || part.displayMode() != Font.DisplayMode.NORMAL
                || !(part.content() instanceof TextFeatureRenderer.Content.Text text)
                || Minecraft.getInstance().font.width(text.string()) == 0) return;
        badge.left = Math.min(badge.left, text.x());
        badge.baseline = text.y();
        badge.line = part;
        badge.output = phase;
    }

    public static void end() {
        NameBadge badge = ACTIVE.get();
        ACTIVE.remove();
        if (badge == null || badge.line == null) return;
        float x = badge.left - Minecraft.getInstance().font.width(NOTE) - 2;
        var icon = new TextFeatureRenderer.Content.Text(x, badge.baseline,
                NOTE.getVisualOrderText(), false, 0xFFFFFFFF, 0, 0);
        badge.output.submit(new TextFeatureRenderer.Submit(badge.line.pose(),
                Font.DisplayMode.NORMAL, badge.line.lightCoords(), icon));
    }
}
