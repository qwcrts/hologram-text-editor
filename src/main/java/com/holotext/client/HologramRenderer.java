package com.holotext.client;

import com.holotext.HologramConstants;
import com.holotext.ModRegistry;
import com.holotext.data.HologramAnimation;
import com.holotext.data.HologramData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Draws holograms after translucent blocks and highlight boxes after particles.
 */
public class HologramRenderer {
    private UUID hoveredId;

    @SubscribeEvent
    public void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            renderText(event, minecraft);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            renderHighlights(event, minecraft);
        }
    }

    private void renderText(RenderLevelStageEvent event, Minecraft minecraft) {
        if (ClientHolograms.active().isEmpty()) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        Vec3 eye = minecraft.player.getEyePosition(event.getPartialTick());
        PoseStack poseStack = event.getPoseStack();
        Font font = minecraft.font;
        long now = System.currentTimeMillis();
        MultiBufferSource.BufferSource buffer = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        try {
            for (HologramData data : ClientHolograms.active()) {
                boolean inRange = isRenderable(data, minecraft, cameraPos);
                ClientHolograms.updateVisibility(data, inRange, now);
                boolean exiting = !inRange && ClientHolograms.isExitActive(data, now);
                if (!inRange && !exiting) {
                    continue;
                }
                if (exiting && !isPresent(data, minecraft)) {
                    continue;
                }
                HologramLayout layout = HologramLayout.of(font, data.text, data);
                if (layout.width() <= 0.0F) {
                    continue;
                }
                poseStack.pushPose();
                try {
                    setupTransform(poseStack, camera, cameraPos, data, eye);
                    float entrance = ClientHolograms.entranceProgress(data, now);
                    float exit = ClientHolograms.exitProgress(data, now);
                    applyAnimation(poseStack, data, entrance, exit, exiting);
                    float scale = data.size / 9.0F;
                    poseStack.scale(scale, -scale, scale);
                    poseStack.translate(0.0F, -layout.height() / 2.0F, 0.0F);

                    float fade = 1.0F;
                    if (data.animation == HologramAnimation.FADE) {
                        fade *= entrance;
                    }
                    if (exiting && data.animationOut == HologramAnimation.FADE) {
                        fade *= 1.0F - exit;
                    }
                    int alpha = Mth.clamp((int) (data.opacity * fade * 255.0F), 0, 255);
                    int textRgb = data.rainbowText ? HologramColors.rainbow(now, 0.0F, data.brightness)
                            : scaleRgb(data.color, data.brightness);
                    int textColor = (alpha << 24) | textRgb;
                    int background = 0;
                    if (data.bgOpacity > 0.001F) {
                        int bgAlpha = Mth.clamp((int) (data.bgOpacity * fade * 255.0F), 0, 255);
                        int bgRgb = data.rainbowBg ? HologramColors.rainbow(now, 0.0F, 1.0F) : data.bgColor;
                        background = (bgAlpha << 24) | bgRgb;
                    }
                    Matrix4f matrix = poseStack.last().pose();
                    for (int i = 0; i < layout.lines().size(); i++) {
                        HologramLayout.Line line = layout.lines().get(i);
                        if (line.text().isEmpty()) {
                            continue;
                        }
                        if (data.rainbowText) {
                            if (background != 0) {
                                // Draw one background strip for the whole line, then
                                // the glyphs separately with animated colours.
                                font.drawInBatch(line.component(), -line.width() / 2.0F, i * 9.0F, 0x00FFFFFF,
                                        false, matrix, buffer, Font.DisplayMode.SEE_THROUGH, background,
                                        LightTexture.FULL_BRIGHT);
                            }
                            drawRainbowLine(font, line, i, matrix, buffer, alpha, data.brightness, now);
                        } else {
                            font.drawInBatch(line.component(), -line.width() / 2.0F, i * 9.0F, textColor, false,
                                    matrix, buffer, Font.DisplayMode.SEE_THROUGH, background,
                                    LightTexture.FULL_BRIGHT);
                        }
                    }
                } finally {
                    poseStack.popPose();
                }
            }
        } catch (Exception exception) {
            com.holotext.HologramTextEditorMod.LOGGER.error("Failed to render holograms", exception);
        } finally {
            buffer.endBatch();
        }
    }

    private void renderHighlights(RenderLevelStageEvent event, Minecraft minecraft) {
        boolean holding = ClientHolograms.isHoldingEditor(minecraft.player);
        if (!holding) {
            this.hoveredId = null;
            return;
        }
        HologramPicker.PickResult target = HologramPicker.pick(minecraft, HologramConstants.PICK_REACH);
        this.hoveredId = target == null ? null : target.data().id;

        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        Vec3 eye = minecraft.player.getEyePosition(event.getPartialTick());
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
        try {
            for (HologramData data : ClientHolograms.active()) {
                if (!isRenderable(data, minecraft, cameraPos)) {
                    continue;
                }
                double distance = data.position().distanceTo(cameraPos);
                if (distance > HologramConstants.HIGHLIGHT_DISTANCE) {
                    continue;
                }
                boolean hovered = data.id.equals(this.hoveredId);
                HologramLayout layout = HologramLayout.of(minecraft.font, data.text, data);
                poseStack.pushPose();
                try {
                    setupTransform(poseStack, camera, cameraPos, data, eye);
                    float scale = data.size / 9.0F;
                    poseStack.scale(scale, -scale, scale);
                    Matrix4f matrix = poseStack.last().pose();
                    VertexConsumer lines = buffer.getBuffer(RenderType.lines());
                    float halfWidth = layout.width() / 2.0F + 1.0F;
                    float halfHeight = layout.height() / 2.0F + 1.0F;
                    drawBox(lines, matrix, halfWidth, halfHeight,
                            hovered ? 1.0F : 0.85F, hovered ? 0.78F : 0.85F, hovered ? 0.16F : 0.85F,
                            hovered ? 0.95F : 0.45F);
                } finally {
                    poseStack.popPose();
                }
            }
        } catch (Exception exception) {
            com.holotext.HologramTextEditorMod.LOGGER.error("Failed to render hologram highlights", exception);
        } finally {
            buffer.endBatch();
        }
    }

    private static boolean isPresent(HologramData data, Minecraft minecraft) {
        if (data.text == null || data.text.isBlank() || !data.dimension.equals(minecraft.level.dimension())) {
            return false;
        }
        BlockPos pos = BlockPos.containing(data.x, data.y, data.z);
        return minecraft.level.hasChunkAt(pos);
    }

    private static boolean isRenderable(HologramData data, Minecraft minecraft, Vec3 cameraPos) {
        if (!isPresent(data, minecraft)) {
            return false;
        }
        return data.position().distanceTo(cameraPos) <= data.viewDistance;
    }

    /**
     * Rebuilds a standard world-to-view transform from scratch. The event's
     * pose stack contents vary across Forge versions, so resetting it keeps the
     * math predictable.
     */
    private static void setupTransform(PoseStack poseStack, Camera camera, Vec3 cameraPos, HologramData data,
            Vec3 viewerEye) {
        poseStack.last().pose().identity();
        poseStack.last().normal().identity();
        poseStack.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
        poseStack.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180.0F));
        poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        poseStack.translate(data.x, data.y, data.z);
        HologramOrientation.apply(poseStack, data, viewerEye);
    }

    private static void drawRainbowLine(Font font, HologramLayout.Line line, int lineIndex, Matrix4f matrix,
            MultiBufferSource buffer, int alpha, float brightness, long now) {
        float x = -line.width() / 2.0F;
        String text = line.text();
        int charIndex = 0;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            String glyphText = new String(Character.toChars(codePoint));
            Component glyph = Component.literal(glyphText).withStyle(line.component().getStyle());
            float phase = lineIndex * 0.07F + charIndex * 0.045F;
            int rgb = HologramColors.rainbow(now, phase, brightness);
            font.drawInBatch(glyph, x, lineIndex * 9.0F, (alpha << 24) | rgb, false, matrix, buffer,
                    Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            x += font.width(glyph);
            offset += Character.charCount(codePoint);
            charIndex++;
        }
    }

    private static void applyAnimation(PoseStack poseStack, HologramData data, float entrance, float exit,
            boolean exiting) {
        HologramAnimation animation = exiting ? data.animationOut : data.animation;
        float progress = exiting ? exit : entrance;
        if (animation == HologramAnimation.SLIDE) {
            double distance = (1.0F - progress) * 0.6D;
            poseStack.translate(0.0D, exiting ? distance : -distance, 0.0D);
        } else if (animation == HologramAnimation.SCALE) {
            float scale = exiting ? 1.0F - 0.65F * progress : 0.35F + 0.65F * progress;
            poseStack.scale(scale, scale, scale);
        }
    }

    private static int scaleRgb(int color, float brightness) {
        float factor = Mth.clamp(brightness, 0.0F, 2.0F);
        int red = Mth.clamp((int) (((color >> 16) & 0xFF) * factor), 0, 255);
        int green = Mth.clamp((int) (((color >> 8) & 0xFF) * factor), 0, 255);
        int blue = Mth.clamp((int) ((color & 0xFF) * factor), 0, 255);
        return (red << 16) | (green << 8) | blue;
    }

    private static void drawBox(VertexConsumer consumer, Matrix4f matrix, float halfWidth, float halfHeight,
            float red, float green, float blue, float alpha) {
        float z = 0.01F;
        float x0 = -halfWidth;
        float x1 = halfWidth;
        float y0 = -halfHeight;
        float y1 = halfHeight;
        line(consumer, matrix, x0, y0, z, x1, y0, z, red, green, blue, alpha);
        line(consumer, matrix, x1, y0, z, x1, y1, z, red, green, blue, alpha);
        line(consumer, matrix, x1, y1, z, x0, y1, z, red, green, blue, alpha);
        line(consumer, matrix, x0, y1, z, x0, y0, z, red, green, blue, alpha);
    }

    private static void line(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float z0,
            float x1, float y1, float z1, float red, float green, float blue, float alpha) {
        consumer.vertex(matrix, x0, y0, z0).color(red, green, blue, alpha).normal(0.0F, 0.0F, 1.0F).endVertex();
        consumer.vertex(matrix, x1, y1, z1).color(red, green, blue, alpha).normal(0.0F, 0.0F, 1.0F).endVertex();
    }
}
