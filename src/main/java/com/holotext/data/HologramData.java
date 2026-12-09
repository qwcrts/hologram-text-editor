package com.holotext.data;

import com.holotext.HologramConstants;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The persisted / network representation of one holographic text entry.
 */
public class HologramData {
    public UUID id;
    public ResourceKey<Level> dimension = Level.OVERWORLD;
    public double x;
    public double y;
    public double z;
    public String text = "";
    public float size = 0.5F;
    public int color = 0xFFFFFF;
    public float brightness = 1.0F;
    public float opacity = 1.0F;
    public int bgColor = 0x000000;
    public float bgOpacity = 0.0F;
    public String font = "minecraft:default";
    public float yaw = 0.0F;
    public float pitch = 0.0F;
    public boolean follow = false;
    public float followRange = HologramConstants.DEFAULT_FOLLOW_RANGE;
    public boolean rainbowText = false;
    public boolean rainbowBg = false;
    public boolean bold = false;
    public boolean italic = false;
    public boolean underline = false;
    public boolean strikethrough = false;
    public HologramAnimation animation = HologramAnimation.NONE;
    public HologramAnimation animationOut = HologramAnimation.NONE;
    public float animationDuration = HologramConstants.DEFAULT_ANIMATION_DURATION;
    public int viewDistance = HologramConstants.DEFAULT_VIEW_DISTANCE;

    public HologramData copy() {
        HologramData copy = new HologramData();
        copy.id = id;
        copy.dimension = dimension;
        copy.x = x;
        copy.y = y;
        copy.z = z;
        copy.text = text;
        copy.size = size;
        copy.color = color;
        copy.brightness = brightness;
        copy.opacity = opacity;
        copy.bgColor = bgColor;
        copy.bgOpacity = bgOpacity;
        copy.font = font;
        copy.yaw = yaw;
        copy.pitch = pitch;
        copy.follow = follow;
        copy.followRange = followRange;
        copy.rainbowText = rainbowText;
        copy.rainbowBg = rainbowBg;
        copy.bold = bold;
        copy.italic = italic;
        copy.underline = underline;
        copy.strikethrough = strikethrough;
        copy.animation = animation;
        copy.animationOut = animationOut;
        copy.animationDuration = animationDuration;
        copy.viewDistance = viewDistance;
        return copy;
    }

    public Vec3 position() {
        return new Vec3(x, y, z);
    }

    public void setPosition(Vec3 position) {
        this.x = position.x;
        this.y = position.y;
        this.z = position.z;
    }

    public void setOrientationFromFace(Direction face, float playerYaw) {
        this.setOrientationFromFace(face, playerYaw, null, null);
    }

    /**
     * Initial orientation when a hologram is created on a block face.
     *
     * <p>Side faces use the face normal. Top and bottom faces stay upright and
     * turn their front towards the player's current position; when the player is
     * directly above/below the anchor, the player's yaw is used as a fallback.</p>
     */
    public void setOrientationFromFace(Direction face, float playerYaw, Vec3 textPosition, Vec3 playerEye) {
        if (face == Direction.UP || face == Direction.DOWN) {
            this.pitch = 0.0F;
            if (textPosition != null && playerEye != null) {
                Vec3 delta = playerEye.subtract(textPosition);
                double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (horizontal > 1.0E-4D) {
                    this.yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
                } else {
                    this.yaw = Mth.wrapDegrees(playerYaw);
                }
            } else {
                this.yaw = Mth.wrapDegrees(playerYaw);
            }
        } else {
            Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
            this.yaw = (float) Math.toDegrees(Math.atan2(-normal.x, normal.z));
            this.pitch = 0.0F;
        }
    }

    /** Points the text's front (+Z normal) at the given world position. */
    public void faceToward(Vec3 target) {
        Vec3 delta = target.subtract(position());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        if (delta.lengthSqr() < 1.0E-8D) {
            return;
        }
        this.yaw = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        this.pitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(delta.y, horizontal)), -90.0F, 90.0F);
    }

    public boolean isFollowActive(Vec3 viewerEye) {
        return this.follow && viewerEye != null && this.position().distanceTo(viewerEye) <= this.followRange;
    }

    /**
     * @return the unit normal of the text plane. When follow mode is active and
     *         the viewer is inside followRange, this points at the viewer.
     */
    public Vec3 facingNormal(Vec3 viewerEye) {
        if (this.isFollowActive(viewerEye)) {
            Vec3 delta = viewerEye.subtract(this.position());
            if (delta.lengthSqr() > 1.0E-8D) {
                return delta.normalize();
            }
        }
        double yawRad = Math.toRadians(this.yaw);
        double pitchRad = Math.toRadians(this.pitch);
        return new Vec3(-Math.sin(yawRad) * Math.cos(pitchRad), -Math.sin(pitchRad),
                Math.cos(yawRad) * Math.cos(pitchRad));
    }

    public void clamp() {
        this.text = this.text == null ? "" : this.text.replace("\r", "");
        if (this.text.length() > HologramConstants.MAX_TEXT) {
            this.text = this.text.substring(0, HologramConstants.MAX_TEXT);
        }
        this.x = Mth.clamp(this.x, -HologramConstants.MAX_WORLD_COORD, HologramConstants.MAX_WORLD_COORD);
        this.y = Mth.clamp(this.y, HologramConstants.MIN_Y, HologramConstants.MAX_Y);
        this.z = Mth.clamp(this.z, -HologramConstants.MAX_WORLD_COORD, HologramConstants.MAX_WORLD_COORD);
        this.size = Mth.clamp(this.size, HologramConstants.MIN_SIZE, HologramConstants.MAX_SIZE);
        this.color &= 0xFFFFFF;
        this.brightness = Mth.clamp(this.brightness, HologramConstants.MIN_BRIGHTNESS, HologramConstants.MAX_BRIGHTNESS);
        this.opacity = Mth.clamp(this.opacity, 0.0F, 1.0F);
        this.bgColor &= 0xFFFFFF;
        this.bgOpacity = Mth.clamp(this.bgOpacity, 0.0F, 1.0F);
        this.yaw = Mth.wrapDegrees(this.yaw);
        this.pitch = Mth.clamp(this.pitch, -90.0F, 90.0F);
        this.followRange = Mth.clamp(this.followRange, HologramConstants.MIN_FOLLOW_RANGE,
                HologramConstants.MAX_FOLLOW_RANGE);
        this.animationDuration = Mth.clamp(this.animationDuration, HologramConstants.MIN_ANIMATION_DURATION,
                HologramConstants.MAX_ANIMATION_DURATION);
        if (this.font == null || this.font.isBlank()) {
            this.font = "minecraft:default";
        }
        if (this.animation == null) {
            this.animation = HologramAnimation.NONE;
        }
        if (this.animationOut == null) {
            this.animationOut = HologramAnimation.NONE;
        }
        this.viewDistance = Mth.clamp(this.viewDistance, HologramConstants.MIN_VIEW_DISTANCE,
                HologramConstants.MAX_VIEW_DISTANCE);
    }

    /**
     * @return null when valid, otherwise a translatable explanation.
     */
    public Component validate() {
        if (this.text == null || this.text.trim().isEmpty()) {
            return Component.translatable("holotext.error.empty_text");
        }
        if (this.text.length() > HologramConstants.MAX_TEXT) {
            return Component.translatable("holotext.error.text_too_long", HologramConstants.MAX_TEXT);
        }
        ResourceLocation fontId = ResourceLocation.tryParse(this.font == null ? "" : this.font);
        if (fontId == null || this.font.length() > 128) {
            return Component.translatable("holotext.error.bad_font");
        }
        if (!Double.isFinite(this.x) || !Double.isFinite(this.y) || !Double.isFinite(this.z)) {
            return Component.translatable("holotext.error.bad_position");
        }
        if (this.viewDistance < HologramConstants.MIN_VIEW_DISTANCE
                || this.viewDistance > HologramConstants.MAX_VIEW_DISTANCE) {
            return Component.translatable("holotext.error.bad_view_distance");
        }
        if (this.followRange < HologramConstants.MIN_FOLLOW_RANGE
                || this.followRange > HologramConstants.MAX_FOLLOW_RANGE) {
            return Component.translatable("holotext.error.bad_follow_range");
        }
        if (this.animationDuration < HologramConstants.MIN_ANIMATION_DURATION
                || this.animationDuration > HologramConstants.MAX_ANIMATION_DURATION) {
            return Component.translatable("holotext.error.bad_animation_duration");
        }
        return null;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        if (this.id != null) {
            tag.putUUID("id", this.id);
        }
        tag.putString("dim", this.dimension.location().toString());
        tag.putDouble("x", this.x);
        tag.putDouble("y", this.y);
        tag.putDouble("z", this.z);
        tag.putString("text", this.text == null ? "" : this.text);
        tag.putFloat("size", this.size);
        tag.putInt("color", this.color);
        tag.putFloat("brightness", this.brightness);
        tag.putFloat("opacity", this.opacity);
        tag.putInt("bgColor", this.bgColor);
        tag.putFloat("bgOpacity", this.bgOpacity);
        tag.putString("font", this.font == null ? "minecraft:default" : this.font);
        tag.putFloat("yaw", this.yaw);
        tag.putFloat("pitch", this.pitch);
        tag.putBoolean("follow", this.follow);
        tag.putFloat("followRange", this.followRange);
        tag.putBoolean("rainbowText", this.rainbowText);
        tag.putBoolean("rainbowBg", this.rainbowBg);
        tag.putBoolean("bold", this.bold);
        tag.putBoolean("italic", this.italic);
        tag.putBoolean("underline", this.underline);
        tag.putBoolean("strikethrough", this.strikethrough);
        tag.putString("animation", this.animation.getSerializedName());
        tag.putString("animationOut", this.animationOut.getSerializedName());
        tag.putFloat("animationDuration", this.animationDuration);
        tag.putInt("viewDistance", this.viewDistance);
        return tag;
    }

    public static HologramData fromNbt(CompoundTag tag) {
        HologramData data = new HologramData();
        if (tag.hasUUID("id")) {
            data.id = tag.getUUID("id");
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse(tag.getString("dim"));
        if (dimensionId != null) {
            data.dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        }
        data.x = tag.getDouble("x");
        data.y = tag.getDouble("y");
        data.z = tag.getDouble("z");
        data.text = tag.getString("text");
        data.size = tag.contains("size") ? tag.getFloat("size") : 0.5F;
        data.color = tag.contains("color") ? tag.getInt("color") : 0xFFFFFF;
        data.brightness = tag.contains("brightness") ? tag.getFloat("brightness") : 1.0F;
        data.opacity = tag.contains("opacity") ? tag.getFloat("opacity") : 1.0F;
        data.bgColor = tag.contains("bgColor") ? tag.getInt("bgColor") : 0x000000;
        data.bgOpacity = tag.contains("bgOpacity") ? tag.getFloat("bgOpacity") : 0.0F;
        data.font = tag.contains("font") ? tag.getString("font") : "minecraft:default";
        data.yaw = tag.contains("yaw") ? tag.getFloat("yaw") : 0.0F;
        data.pitch = tag.contains("pitch") ? tag.getFloat("pitch") : 0.0F;
        data.follow = tag.getBoolean("follow");
        data.followRange = tag.contains("followRange") ? tag.getFloat("followRange")
                : HologramConstants.DEFAULT_FOLLOW_RANGE;
        data.rainbowText = tag.getBoolean("rainbowText");
        data.rainbowBg = tag.getBoolean("rainbowBg");
        data.bold = tag.getBoolean("bold");
        data.italic = tag.getBoolean("italic");
        data.underline = tag.getBoolean("underline");
        data.strikethrough = tag.getBoolean("strikethrough");
        data.animation = HologramAnimation.byName(tag.getString("animation"));
        data.animationOut = HologramAnimation.byName(tag.getString("animationOut"));
        data.animationDuration = tag.contains("animationDuration") ? tag.getFloat("animationDuration")
                : HologramConstants.DEFAULT_ANIMATION_DURATION;
        data.viewDistance = tag.contains("viewDistance") ? tag.getInt("viewDistance")
                : HologramConstants.DEFAULT_VIEW_DISTANCE;
        return data;
    }

    /** Utility for logging / self-test. */
    public String describe() {
        return "Hologram[" + (id == null ? "new" : id.toString()) + " dim=" + dimension.location() + " pos=" + x + "," + y
                + "," + z + " len=" + (text == null ? 0 : text.length()) + "]";
    }
}
