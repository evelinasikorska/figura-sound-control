package dev.figurasoundcontrol;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class SoundControlScreen extends Screen {
    private static final String KEY = "figura_sound_control.";
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath(
            "figura_sound_control", "textures/gui/logo.png");
    private static final int LOGO_SIZE = 32;
    private final Screen parent;
    private final boolean welcome;

    public SoundControlScreen(Screen parent, boolean welcome) {
        super(Component.literal("Figura Sound Control"));
        this.parent = parent;
        this.welcome = welcome;
    }

    @Override
    protected void init() {
        int widgetWidth = Math.min(260, width - 20);
        int x = (width - widgetWidth) / 2;
        int y = headerTop() + headerHeight();
        addGroup(x, y, widgetWidth, false);
        addGroup(x, y + 48, widgetWidth, true);
        addRenderableWidget(Button.builder(Component.translatable(KEY + "advanced"),
                button -> minecraft.gui.setScreen(new PlayersScreen(this, null)))
                .bounds(x, y + 100, widgetWidth - 80, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(x + widgetWidth - 76, y + 100, 76, 20).build());
    }

    private int headerTop() {
        return Math.max(4, (height - headerHeight() - 120) / 2);
    }

    private int headerHeight() {
        return welcome ? 68 : 54;
    }

    private void addGroup(int x, int y, int width, boolean ownAvatar) {
        addRenderableWidget(Button.builder(toggleLabel(ownAvatar), button -> {
            SoundSettings.setMuted(ownAvatar, !muted(ownAvatar));
            button.setMessage(toggleLabel(ownAvatar));
        }).bounds(x, y, width, 20).build());
        addRenderableWidget(new VolumeSlider(x, y + 22, width, ownAvatar));
    }

    private static boolean muted(boolean ownAvatar) {
        SoundSettings settings = SoundSettings.current();
        return ownAvatar ? settings.ownMuted() : settings.othersMuted();
    }

    private static Component toggleLabel(boolean ownAvatar) {
        if (!ownAvatar && muted(false) && SoundSettings.current().favoritesOnly()) {
            return Component.translatable(KEY + "others.favorites");
        }
        String prefix = ownAvatar ? "own." : "others.";
        return Component.translatable(KEY + prefix + (muted(ownAvatar) ? "muted" : "audible"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int centerX = width / 2;
        int top = headerTop();
        int logoX = centerX - LOGO_SIZE / 2;
        graphics.blit(LOGO, logoX, top, logoX + LOGO_SIZE, top + LOGO_SIZE, 0, 1, 0, 1);
        graphics.centeredText(font, title, centerX, top + 40, 0xFFFFFFFF);
        if (welcome) {
            graphics.centeredText(font, Component.translatable(KEY + "welcome"), centerX, top + 54, 0xFFE0E0E0);
        }
    }

    @Override
    public Component getNarrationMessage() {
        return welcome ? title.copy().append(". ").append(Component.translatable(KEY + "welcome")) : title;
    }

    @Override
    public void onClose() {
        if (welcome) {
            SoundSettings.acknowledgeWelcome();
        }
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        SoundSettings.save();
    }

    private static final class VolumeSlider extends AbstractSliderButton {
        private final boolean ownAvatar;

        VolumeSlider(int x, int y, int width, boolean ownAvatar) {
            super(x, y, width, 20, Component.empty(), initialValue(ownAvatar));
            this.ownAvatar = ownAvatar;
            updateMessage();
        }

        private static double initialValue(boolean ownAvatar) {
            SoundSettings settings = SoundSettings.current();
            return (ownAvatar ? settings.ownVolume() : settings.othersVolume()) / 100.0;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(KEY + (ownAvatar ? "own.volume" : "others.volume"), percent()));
        }

        @Override
        protected void applyValue() {
            SoundSettings.setVolume(ownAvatar, percent());
        }

        private int percent() {
            return (int) Math.round(value * 100);
        }
    }
}
