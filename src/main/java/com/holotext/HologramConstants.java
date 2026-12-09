package com.holotext;

/**
 * Shared constants for HoloText.
 */
public final class HologramConstants {
    public static final String MOD_ID = "holotext";
    public static final String PROTOCOL = "1";
    public static final String DATA_NAME = "holotext_holograms";
    public static final int DATA_VERSION = 1;

    public static final int MAX_TEXT = 1024;
    public static final double MAX_WORLD_COORD = 3.0E7D;
    public static final float MIN_Y = -512.0F;
    public static final float MAX_Y = 1024.0F;

    public static final float MIN_SIZE = 0.05F;
    public static final float MAX_SIZE = 3.0F;
    public static final float MIN_BRIGHTNESS = 0.0F;
    public static final float MAX_BRIGHTNESS = 2.0F;

    public static final int DEFAULT_VIEW_DISTANCE = 64;
    public static final int MIN_VIEW_DISTANCE = 4;
    public static final int MAX_VIEW_DISTANCE = 256;

    public static final float DEFAULT_FOLLOW_RANGE = 16.0F;
    public static final float MIN_FOLLOW_RANGE = 1.0F;
    public static final float MAX_FOLLOW_RANGE = 64.0F;

    public static final float DEFAULT_ANIMATION_DURATION = 1.0F;
    public static final float MIN_ANIMATION_DURATION = 0.2F;
    public static final float MAX_ANIMATION_DURATION = 5.0F;

    public static final double MAX_EDIT_DISTANCE = 64.0D;
    public static final double HIGHLIGHT_DISTANCE = 16.0D;
    public static final double PICK_REACH = 6.0D;
    public static final int RATE_LIMIT_PER_SECOND = 20;

    private HologramConstants() {
    }
}
