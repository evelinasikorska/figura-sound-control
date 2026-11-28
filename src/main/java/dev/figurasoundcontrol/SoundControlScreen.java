package dev.figurasoundcontrol;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SoundControlScreen extends Screen {
    private static final String KEY = "figura_sound_control.";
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
        int y = height / 2 - 40;
        addGroup(x, y, widgetWidth, false);
        addGroup(x, y + 48, widgetWidth, true);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds((width - 120) / 2, y + 100, 120, 20).build());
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
        String prefix = ownAvatar ? "own." : "others.";
        return Component.translatable(KEY + prefix + (muted(ownAvatar) ? "muted" : "audible"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, height / 2 - (welcome ? 68 : 57), 0xFFFFFFFF);
        if (welcome) {
            graphics.centeredText(font, Component.translatable(KEY + "welcome"), width / 2, height / 2 - 54, 0xFFE0E0E0);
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
