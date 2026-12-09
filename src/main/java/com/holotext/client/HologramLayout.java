package com.holotext.client;

import com.holotext.data.HologramData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * Pixel-space layout of a hologram text: one line per '\n', 9px line height.
 * The renderer scales this by {@code size / 9}. Line widths are measured with
 * the selected font so centering stays correct for custom fonts.
 */
public final class HologramLayout {
    public record Line(String text, Component component, float width) {
    }

    private final List<Line> lines;
    private final float width;
    private final float height;

    private HologramLayout(List<Line> lines, float width, float height) {
        this.lines = lines;
        this.width = width;
        this.height = height;
    }

    public static HologramLayout of(Font font, String text) {
        return of(font, text, "minecraft:default");
    }

    public static HologramLayout of(Font font, String text, HologramData data) {
        return of(font, text, styleOf(data));
    }

    public static HologramLayout of(Font font, String text, String fontId) {
        ResourceLocation id = ResourceLocation.tryParse(fontId == null ? "" : fontId);
        return of(font, text, id == null ? Style.EMPTY : Style.EMPTY.withFont(id));
    }

    private static Style styleOf(HologramData data) {
        ResourceLocation id = ResourceLocation.tryParse(data.font == null ? "" : data.font);
        Style style = id == null ? Style.EMPTY : Style.EMPTY.withFont(id);
        return style.withBold(data.bold)
                .withItalic(data.italic)
                .withUnderlined(data.underline)
                .withStrikethrough(data.strikethrough);
    }

    private static HologramLayout of(Font font, String text, Style style) {
        String[] split = (text == null ? "" : text).split("\n", -1);
        List<Line> lines = new ArrayList<>(split.length);
        float maxWidth = 0.0F;
        for (String line : split) {
            Component component = Component.literal(line).withStyle(style);
            float lineWidth = font.width(component);
            lines.add(new Line(line, component, lineWidth));
            maxWidth = Math.max(maxWidth, lineWidth);
        }
        float totalHeight = Math.max(9.0F, lines.size() * 9.0F);
        return new HologramLayout(List.copyOf(lines), maxWidth, totalHeight);
    }

    public List<Line> lines() {
        return this.lines;
    }

    public float width() {
        return this.width;
    }

    public float height() {
        return this.height;
    }
}
