package dev.figurasoundcontrol;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static dev.figurasoundcontrol.SoundControlClient.message;

public final class PlayersScreen extends Screen {
    private final Screen parent;
    private final UUID target;
    private PlayerList list;
    private String query = "";
    private int ticks;

    public PlayersScreen(Screen parent, UUID target) {
        super(message("advanced"));
        this.parent = parent;
        this.target = target;
    }

    @Override
    protected void init() {
        SoundSettings.commitPreview();
        int w = Math.min(422, width - 24);
        int x = (width - w) / 2;
        EditBox search = addRenderableWidget(new EditBox(font, x, 25, w, 18, message("search")));
        search.setHint(message("search").copy().withStyle(EditBox.SEARCH_HINT_STYLE));
        search.setValue(query);
        list = addRenderableWidget(new PlayerList());
        list.reload(true);
        search.setResponder(value -> {
            query = value;
            list.reload(false);
            list.setScrollAmount(0);
        });

        int half = (w - 4) / 2;
        addRenderableWidget(Button.builder(modeLabel(), button -> {
            SoundSettings.toggleFavoritesMode();
            button.setMessage(modeLabel());
        }).bounds(x, height - 50, half, 20).tooltip(Tooltip.create(message("mode.help"))).build());
        addRenderableWidget(Button.builder(iconLabel(), button -> {
            SoundSettings.toggleIcons();
            button.setMessage(iconLabel());
        }).bounds(x + half + 4, height - 50, half, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 60, height - 26, 120, 20).build());
    }

    private Component modeLabel() {
        return message(SoundSettings.current().favoritesOnly() ? "mode.favorites" : "mode.all");
    }

    private Component iconLabel() {
        return message(SoundSettings.current().showIcons() ? "icons.on" : "icons.off");
    }

    @Override
    public void tick() {
        if (++ticks % 20 == 0 && !list.isDragging()) list.reload(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        SoundSettings.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        g.centeredText(font, title, width / 2, 9, 0xFFFFFFFF);
        if (list.children().isEmpty()) {
            String key = minecraft.getConnection() == null ? "offline" : query.isBlank() ? "empty" : "no_matches";
            g.centeredText(font, message(key), width / 2, height / 2 - 7, 0xFFBBBBBB);
        }
    }

    private final class PlayerList extends ContainerObjectSelectionList<Row> {
        private List<PlayerInfo> displayed = List.of();

        PlayerList() {
            super(PlayersScreen.this.minecraft, PlayersScreen.this.width, PlayersScreen.this.height - 104, 49, 30);
            centerListVertically = false;
        }

        @Override
        protected boolean entriesCanBeSelected() {
            return true;
        }

        @Override
        public int getRowWidth() {
            return Math.min(422, getWidth() - 24);
        }

        void reload(boolean center) {
            var connection = minecraft.getConnection();
            List<PlayerInfo> online = new ArrayList<>();
            if (connection != null) {
                online.addAll(connection.getListedOnlinePlayers());
                // A visible player selected with the binding may be missing from TAB.
                if (target != null) {
                    var picked = connection.getPlayerInfo(target);
                    if (picked != null && !online.contains(picked)) online.add(picked);
                }
            }
            String needle = query.strip().toLowerCase(Locale.ROOT);
            online.removeIf(p -> (minecraft.player != null && p.getProfile().id().equals(minecraft.player.getUUID()))
                    || !p.getProfile().name().toLowerCase(Locale.ROOT).contains(needle));
            online.sort(Comparator.comparing(p -> p.getProfile().name(), String.CASE_INSENSITIVE_ORDER));
            if (online.equals(displayed)) return;
            displayed = online;
            double oldScroll = scrollAmount();
            setFocused(null);
            clearEntries();
            Row selected = null;
            for (PlayerInfo info : displayed) {
                Row row = new Row(info, getRowWidth());
                addEntry(row);
                if (row.id.equals(target)) selected = row;
            }
            setSelected(selected);
            if (center && selected != null) centerScrollOn(selected);
            else setScrollAmount(oldScroll);
        }
    }

    private final class Row extends ContainerObjectSelectionList.Entry<Row> {
        private final PlayerInfo info;
        private final UUID id;
        private final Button mute;
        private final Button star;
        private final LevelSlider slider;
        private final List<AbstractWidget> controls;

        Row(PlayerInfo info, int rowWidth) {
            this.info = info;
            id = info.getProfile().id();
            mute = Button.builder(Component.empty(), b -> change(mix().toggleMute())).size(20, 20)
                    .createNarration(_label -> message(mix().muted() ? "unmute" : "mute").copy()
                            .append(" " + info.getProfile().name())).build();
            star = Button.builder(Component.empty(), b -> change(mix().toggleFavorite())).size(20, 20)
                    .createNarration(_label -> message(mix().favorite() ? "remove" : "favorite").copy()
                            .append(" " + info.getProfile().name())).build();
            slider = new LevelSlider(Math.min(184, rowWidth - 192));
            controls = List.of(slider, mute, star);
            sync();
        }

        private PlayerMix mix() {
            return SoundSettings.current().player(id);
        }

        private void change(PlayerMix next) {
            SoundSettings.put(id, next);
            sync();
        }

        private void sync() {
            PlayerMix mix = mix();
            slider.sync(mix);
            showMute(mix.muted());
            star.setMessage(SoundControlClient.glyph(mix.favorite() ? 2 : 3));
            star.setTooltip(Tooltip.create(message(mix.favorite() ? "remove" : "favorite")));
        }

        private void showMute(boolean muted) {
            mute.setMessage(SoundControlClient.glyph(muted ? 0 : 1));
            mute.setTooltip(Tooltip.create(message(muted ? "unmute" : "mute")));
        }

        @Override public List<AbstractWidget> children() { return controls; }
        @Override public List<AbstractWidget> narratables() { return controls; }

        @Override
        public void extractContent(GuiGraphicsExtractor g, int mx, int my, boolean hovered, float delta) {
            int x = getContentX(), y = getContentYMiddle() - 10, end = getContentRight();
            PlayerFaceExtractor.extractRenderState(g, info.getSkin(), x + 3, y + 2, 16);
            star.setPosition(end - 21, y);
            mute.setPosition(end - 43, y);
            slider.setPosition(end - 46 - slider.getWidth(), y);
            String name = info.getProfile().name();
            int available = slider.getX() - x - 28;
            String shown = font.width(name) > available ? font.plainSubstrByWidth(name, available - 6) + "…" : name;
            g.text(font, shown, x + 24, y + 6, 0xFFFFFFFF);
            if (!name.equals(shown) && hovered && mx < slider.getX()) {
                g.setTooltipForNextFrame(Component.literal(name), mx, my);
            }
            for (var control : controls) control.extractRenderState(g, mx, my, delta);
        }

        private final class LevelSlider extends AbstractSliderButton {
            private PlayerMix beforeDrag;

            LevelSlider(int width) {
                super(0, 0, width, 20, Component.empty(), 0);
                setTooltip(Tooltip.create(message("reset")));
                setTooltipDelay(Duration.ofMillis(400));
            }

            void sync(PlayerMix mix) {
                value = mix.muted() ? 0 : mix.level(SoundSettings.current().othersVolume()) / 100.0;
                updateMessage();
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && isMouseOver(event.x(), event.y())) {
                    beforeDrag = null;
                    change(mix().reset());
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                beforeDrag = mix();
                super.onClick(event, doubleClick);
                // A click exactly at an inherited endpoint (including 100%) still
                // selects a personal level, even if the slider handle did not move.
                if (beforeDrag.volume() == null && !beforeDrag.muted() && mix().equals(beforeDrag)) {
                    applyValue();
                    updateMessage();
                }
            }

            @Override
            public void onRelease(MouseButtonEvent event) {
                SoundSettings.commitPreview();
                beforeDrag = null;
                super.onRelease(event);
            }

            @Override
            protected void updateMessage() {
                var mix = mix();
                setMessage(mix.muted() ? message("muted") :
                        message(mix.volume() == null ? "inherited" : "personal", Math.round(value * 100)));
            }

            @Override
            protected void applyValue() {
                PlayerMix origin = beforeDrag != null ? beforeDrag : mix();
                PlayerMix next = origin.slide((int) Math.round(value * 100));
                PlayerMix previous = mix();
                if (next.equals(previous)) return;
                if (beforeDrag != null) SoundSettings.preview(id, next);
                else SoundSettings.put(id, next);
                if (next.muted() != previous.muted()) showMute(next.muted());
            }
        }
    }
}
