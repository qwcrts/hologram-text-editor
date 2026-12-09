package com.holotext.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Lists every font resource available to the client, including fonts supplied
 * by resource packs and other mods.
 */
public class FontSelectScreen extends Screen {
    public interface Callback {
        void accept(String fontId);
    }

    private static final int PER_PAGE = 6;
    private final Screen parent;
    private final String current;
    private final Callback callback;
    private List<String> fonts = List.of();
    private int page;

    public FontSelectScreen(Screen parent, String current, Callback callback) {
        super(Component.translatable("holotext.gui.font_select"));
        this.parent = parent;
        this.current = current == null ? "minecraft:default" : current;
        this.callback = callback;
    }

    @Override
    protected void init() {
        this.fonts = collectFonts();
        int contentWidth = Math.max(200, Math.min(420, this.width - 24));
        int left = this.width / 2 - contentWidth / 2;
        int top = 34;
        int count = Math.min(PER_PAGE, Math.max(0, this.fonts.size() - this.page * PER_PAGE));
        for (int i = 0; i < count; i++) {
            String font = this.fonts.get(this.page * PER_PAGE + i);
            Component label = Component.literal((font.equals(this.current) ? "> " : "") + font);
            this.addRenderableWidget(Button.builder(label, button -> {
                this.callback.accept(font);
                this.minecraft.setScreen(this.parent);
            }).bounds(left, top + i * 20, contentWidth, 18).build());
        }

        int pagerY = this.height - 52;
        int half = (contentWidth - 8) / 2;
        Button previous = Button.builder(Component.translatable("holotext.gui.previous"), button -> {
            if (this.page > 0) {
                this.page--;
                this.rebuildWidgets();
            }
        }).bounds(left, pagerY, half, 20).build();
        previous.active = this.page > 0;
        this.addRenderableWidget(previous);

        Button next = Button.builder(Component.translatable("holotext.gui.next"), button -> {
            if ((this.page + 1) * PER_PAGE < this.fonts.size()) {
                this.page++;
                this.rebuildWidgets();
            }
        }).bounds(left + half + 8, pagerY, half, 20).build();
        next.active = (this.page + 1) * PER_PAGE < this.fonts.size();
        this.addRenderableWidget(next);

        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.cancel"), button -> {
            this.minecraft.setScreen(this.parent);
        }).bounds(this.width / 2 - 50, this.height - 28, 100, 20).build());
    }

    private List<String> collectFonts() {
        Set<String> ids = new LinkedHashSet<>();
        try {
            for (ResourceLocation key : this.minecraft.getResourceManager()
                    .listResources("font", path -> path.getPath().endsWith(".json")).keySet()) {
                String path = key.getPath();
                if (path.startsWith("font/")) {
                    path = path.substring(5);
                }
                if (path.endsWith(".json")) {
                    path = path.substring(0, path.length() - 5);
                }
                // Skip implementation-only font includes such as include/space.
                if (path.startsWith("include/")) {
                    continue;
                }
                if (!path.isBlank()) {
                    ids.add(key.getNamespace() + ":" + path);
                }
            }
        } catch (Exception exception) {
            com.holotext.HologramTextEditorMod.LOGGER.warn("Could not enumerate fonts", exception);
        }
        ids.add("minecraft:default");
        ids.add("minecraft:uniform");
        ids.add("minecraft:alt");
        List<String> sorted = new ArrayList<>(ids);
        sorted.sort(Comparator.comparing((String id) -> !id.startsWith("minecraft:"))
                .thenComparing(id -> id.toLowerCase(Locale.ROOT)));
        return List.copyOf(sorted);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
        if (this.fonts.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("holotext.gui.font_none"),
                    this.width / 2, this.height / 2, 0xA0A0A0);
        } else {
            int pages = (this.fonts.size() + PER_PAGE - 1) / PER_PAGE;
            graphics.drawCenteredString(this.font,
                    Component.translatable("holotext.gui.page", this.page + 1, pages),
                    this.width / 2, this.height - 66, 0x808080);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xE6000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }
}
