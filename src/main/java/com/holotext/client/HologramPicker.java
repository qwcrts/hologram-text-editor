package com.holotext.client;

import com.holotext.data.HologramData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ray/plane picking against the flat text quad. Bounds are symmetric, so the
 * sign of the local axes does not matter here.
 */
public final class HologramPicker {
    public record PickResult(HologramData data, double distance) {
    }

    private HologramPicker() {
    }

    public static PickResult pick(Minecraft minecraft, double reach) {
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return null;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        Vec3 orientationEye = player.getEyePosition();
        Vec3 direction = new Vec3(camera.getLookVector());
        PickResult best = null;

        for (HologramData data : ClientHolograms.active()) {
            if (!data.dimension.equals(minecraft.level.dimension())) {
                continue;
            }
            Vec3 center = data.position();
            double centerDistance = center.distanceTo(eye);
            if (centerDistance > data.viewDistance) {
                continue;
            }
            Vec3 normal = planeNormal(data, orientationEye, center);
            double denominator = direction.dot(normal);
            if (Math.abs(denominator) < 1.0E-5D) {
                continue;
            }
            double t = center.subtract(eye).dot(normal) / denominator;
            if (t <= 0.0D || t > reach) {
                continue;
            }
            if (best != null && t >= best.distance()) {
                continue;
            }
            Vec3 hit = eye.add(direction.scale(t));
            HologramLayout layout = HologramLayout.of(minecraft.font, data.text, data);
            Vec3 offset = hit.subtract(center);
            Vec3 right = rightVector(data, orientationEye, center);
            Vec3 down = downVector(data, orientationEye, center);
            float halfWidth = layout.width() * data.size / 9.0F * 0.5F;
            float halfHeight = layout.height() * data.size / 9.0F * 0.5F;
            if (Math.abs(offset.dot(right)) > halfWidth + 0.03D
                    || Math.abs(offset.dot(down)) > halfHeight + 0.03D) {
                continue;
            }
            if (blockedByBlock(minecraft, eye, t)) {
                continue;
            }
            best = new PickResult(data, t);
        }
        return best;
    }

    private static boolean blockedByBlock(Minecraft minecraft, Vec3 eye, double textDistance) {
        HitResult hitResult = minecraft.hitResult;
        if (hitResult != null && hitResult.getType() == HitResult.Type.BLOCK
                && hitResult instanceof BlockHitResult blockHit) {
            double blockDistance = blockHit.getLocation().distanceTo(eye);
            return blockDistance < textDistance - 0.05D;
        }
        return false;
    }

    public static Vec3 planeNormal(HologramData data, Vec3 eye, Vec3 center) {
        return HologramOrientation.planeNormal(data, eye);
    }

    private static Vec3 rightVector(HologramData data, Vec3 eye, Vec3 center) {
        return HologramOrientation.rightVector(planeNormal(data, eye, center));
    }

    private static Vec3 downVector(HologramData data, Vec3 eye, Vec3 center) {
        return HologramOrientation.downVector(planeNormal(data, eye, center));
    }
}
