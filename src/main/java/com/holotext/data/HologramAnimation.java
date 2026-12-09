package com.holotext.data;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum HologramAnimation implements StringRepresentable {
    NONE,
    FADE,
    SLIDE,
    SCALE;

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static HologramAnimation byName(String name) {
        if (name == null) {
            return NONE;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        for (HologramAnimation animation : values()) {
            if (animation.getSerializedName().equals(normalized)) {
                return animation;
            }
        }
        return NONE;
    }

    public HologramAnimation next() {
        HologramAnimation[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }
}
