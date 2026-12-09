package com.holotext.client;

/**
 * Shared colour helpers for the editor preview and the world renderer. The
 * rainbow is deliberately time-based and deterministic so both views agree.
 */
public final class HologramColors {
    /** One full rainbow cycle. */
    public static final long RAINBOW_PERIOD_MS = 6000L;

    private HologramColors() {
    }

    /**
     * @param timeMillis current time
     * @param offset     a per-character / per-line phase offset in [0, 1)
     * @param brightness 1.0 keeps the hue at full value, lower values darken it
     * @return 0xRRGGBB
     */
    public static int rainbow(long timeMillis, float offset, float brightness) {
        float phase = (float) (Math.floorMod(timeMillis, RAINBOW_PERIOD_MS) / (double) RAINBOW_PERIOD_MS);
        float hue = phase + offset;
        hue -= (float) Math.floor(hue);
        float value = Math.max(0.0F, Math.min(2.0F, brightness));
        return hsvToRgb(hue, 0.82F, Math.min(1.0F, value));
    }

    /** HSV in [0,1] to packed RGB. */
    public static int hsvToRgb(float hue, float saturation, float value) {
        float h = (hue - (float) Math.floor(hue)) * 6.0F;
        int sector = (int) Math.floor(h);
        float fraction = h - sector;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * fraction);
        float t = value * (1.0F - saturation * (1.0F - fraction));
        float red;
        float green;
        float blue;
        switch (sector % 6) {
            case 0 -> {
                red = value;
                green = t;
                blue = p;
            }
            case 1 -> {
                red = q;
                green = value;
                blue = p;
            }
            case 2 -> {
                red = p;
                green = value;
                blue = t;
            }
            case 3 -> {
                red = p;
                green = q;
                blue = value;
            }
            case 4 -> {
                red = t;
                green = p;
                blue = value;
            }
            default -> {
                red = value;
                green = p;
                blue = q;
            }
        }
        int r = Math.max(0, Math.min(255, (int) (red * 255.0F)));
        int g = Math.max(0, Math.min(255, (int) (green * 255.0F)));
        int b = Math.max(0, Math.min(255, (int) (blue * 255.0F)));
        return (r << 16) | (g << 8) | b;
    }

    /** Multiplies an RGB colour by the brightness multiplier. */
    public static int brighten(int color, float brightness) {
        float factor = Math.max(0.0F, Math.min(2.0F, brightness));
        int red = Math.max(0, Math.min(255, (int) (((color >> 16) & 0xFF) * factor)));
        int green = Math.max(0, Math.min(255, (int) (((color >> 8) & 0xFF) * factor)));
        int blue = Math.max(0, Math.min(255, (int) ((color & 0xFF) * factor)));
        return (red << 16) | (green << 8) | blue;
    }
}
