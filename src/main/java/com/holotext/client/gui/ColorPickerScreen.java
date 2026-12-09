package com.holotext.client.gui;

import com.holotext.client.HologramColors;
import com.holotext.data.HologramData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

/**
 * A small palette built from the sixteen vanilla dye colours, plus a flowing
 * rainbow mode. The parent editor is kept alive underneath.
 */
public class ColorPickerScreen extends Screen {
    private static final DyeOption[] DYES = {
            new DyeOption(DyeColor.WHITE, 0xE9ECEC),
            new DyeOption(DyeColor.ORANGE, 0xF07613),
            new DyeOption(DyeColor.MAGENTA, 0xBD44B3),
            new DyeOption(DyeColor.LIGHT_BLUE, 0x3AAFD9),
            new DyeOption(DyeColor.YELLOW, 0xF8C627),
            new DyeOption(DyeColor.LIME, 0x70B919),
            new DyeOption(DyeColor.PINK, 0xED8DAC),
            new DyeOption(DyeColor.GRAY, 0x3E4447),
            new DyeOption(DyeColor.LIGHT_GRAY, 0x8E8E86),
            new DyeOption(DyeColor.CYAN, 0x158991),
            new DyeOption(DyeColor.PURPLE, 0x792AAC),
            new DyeOption(DyeColor.BLUE, 0x35399D),
            new DyeOption(DyeColor.BROWN, 0x724728),
            new DyeOption(DyeColor.GREEN, 0x546D1B),
            new DyeOption(DyeColor.RED, 0xA12722),
            new DyeOption(DyeColor.BLACK, 0x141519)
    };

    private final HologramEditorScreen parent;
    private final HologramData draft;
    private final boolean background;
    private final List<Button> dyeButtons = new ArrayList<>();
    private int selected;
    private boolean rainbow;
    private boolean updatingHex;
    private EditBox hexField;
    private Button rainbowButton;
    private int previewY;

    public ColorPickerScreen(HologramEditorScreen parent, HologramData draft, boolean background) {
        super(Component.translatable(background ? "holotext.gui.bg_color_picker"
                : "holotext.gui.text_color_picker"));
        this.parent = parent;
        this.draft = draft;
        this.background = background;
        this.selected = background ? draft.bgColor : draft.color;
        this.rainbow = background ? draft.rainbowBg : draft.rainbowText;
    }

    @Override
    protected void init() {
        int width = this.contentWidth();
        int left = (this.width - width) / 2;
        int top = 30;
        this.previewY = top;

        int hexY = top + 34;
        this.hexField = new EditBox(this.font, left, hexY, 110, 20, Component.translatable("holotext.gui.hex"));
        this.hexField.setMaxLength(7);
        this.hexField.setValue(hex(this.selected));
        this.hexField.setResponder(value -> {
            if (this.updatingHex) {
                return;
            }
            Integer parsed = parseColor(value);
            if (parsed != null) {
                this.selected = parsed;
                this.rainbow = false;
                updateRainbowButton();
            }
        });
        this.addRenderableWidget(this.hexField);

        int gridTop = hexY + 30;
        int columns = 4;
        int gap = 4;
        int buttonWidth = (width - gap * (columns - 1)) / columns;
        for (int i = 0; i < DYES.length; i++) {
            final int index = i;
            DyeOption option = DYES[i];
            int x = left + (i % columns) * (buttonWidth + gap);
            int y = gridTop + (i / columns) * 24;
            Button button = Button.builder(Component.translatable("color.minecraft." + option.dye().getSerializedName()),
                    pressed -> {
                        this.selected = option.color();
                        this.rainbow = false;
                        setHexSilently(this.selected);
                        updateRainbowButton();
                    }).bounds(x, y, buttonWidth, 20).build();
            this.dyeButtons.add(button);
            this.addRenderableWidget(button);
        }

        int rainbowY = gridTop + 4 * 24 + 4;
        this.rainbowButton = Button.builder(rainbowLabel(), button -> {
            this.rainbow = !this.rainbow;
            updateRainbowButton();
        }).bounds(left, rainbowY, width, 20).build();
        this.addRenderableWidget(this.rainbowButton);

        int footerY = this.height - 28;
        int buttonWidth2 = Math.min(100, (width - 8) / 2);
        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.confirm"), button -> {
            apply();
        }).bounds(this.width / 2 - buttonWidth2 - 4, footerY, buttonWidth2, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.cancel"), button -> {
            this.minecraft.setScreen(this.parent);
        }).bounds(this.width / 2 + 4, footerY, buttonWidth2, 20).build());
        updateRainbowButton();
    }

    private int contentWidth() {
        return Math.max(200, Math.min(400, this.width - 20));
    }

    private void apply() {
        if (this.background) {
            this.draft.bgColor = this.selected;
            this.draft.rainbowBg = this.rainbow;
        } else {
            this.draft.color = this.selected;
            this.draft.rainbowText = this.rainbow;
        }
        this.parent.onColorPicked(this.background);
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int width = this.contentWidth();
        int left = (this.width - width) / 2;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);

        graphics.fill(left, this.previewY, left + width, this.previewY + 26, 0xFF202020);
        if (this.rainbow) {
            drawRainbowBar(graphics, left + 2, this.previewY + 2, left + width - 2, this.previewY + 24);
        } else {
            graphics.fill(left + 2, this.previewY + 2, left + width - 2, this.previewY + 24,
                    0xFF000000 | this.selected);
        }
        graphics.drawString(this.font, Component.translatable("holotext.gui.hex"), left + 118,
                this.previewY + 38, 0xA0A0A0, false);

        if (!this.rainbow) {
            for (int i = 0; i < this.dyeButtons.size(); i++) {
                if (this.selected == DYES[i].color()) {
                    Button button = this.dyeButtons.get(i);
                    graphics.renderOutline(button.getX() - 1, button.getY() - 1, button.getWidth() + 2,
                            button.getHeight() + 2, 0xFFFFFFFF);
                }
            }
        }
        if (this.rainbow) {
            graphics.renderOutline(left, this.previewY, width, 26, 0xFFFFFFFF);
        }
    }

    private void drawRainbowBar(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            float offset = i / (float) segments;
            int color = 0xFF000000 | HologramColors.rainbow(System.currentTimeMillis(), offset, 1.0F);
            int x = x0 + (x1 - x0) * i / segments;
            int next = x0 + (x1 - x0) * (i + 1) / segments;
            graphics.fill(x, y0, next, y1, color);
        }
    }

    private void updateRainbowButton() {
        if (this.rainbowButton != null) {
            this.rainbowButton.setMessage(rainbowLabel());
        }
        if (this.hexField != null) {
            this.hexField.setEditable(!this.rainbow);
        }
    }

    private void setHexSilently(int color) {
        this.updatingHex = true;
        this.hexField.setValue(hex(color));
        this.updatingHex = false;
    }

    private Component rainbowLabel() {
        return Component.translatable("holotext.gui.rainbow",
                Component.translatable(this.rainbow ? "holotext.on" : "holotext.off"));
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xCC000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }

    private static Integer parseColor(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }
        if (normalized.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(normalized, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private record DyeOption(DyeColor dye, int color) {
    }
}
