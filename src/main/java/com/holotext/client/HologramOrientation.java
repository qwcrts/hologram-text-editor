package com.holotext.client;

import com.holotext.data.HologramData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.world.phys.Vec3;

/**
 * Shared orientation math for rendering, picking and the GUI preview.
 */
public final class HologramOrientation {
    private HologramOrientation() {
    }

    public static boolean isFollowing(HologramData data, Vec3 viewerEye) {
        return data.isFollowActive(viewerEye);
    }

    public static Vec3 planeNormal(HologramData data, Vec3 viewerEye) {
        return data.facingNormal(viewerEye);
    }

    public static Vec3 rightVector(Vec3 normal) {
        Vec3 right = normal.cross(new Vec3(0.0D, 1.0D, 0.0D));
        return right.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    public static Vec3 downVector(Vec3 normal) {
        return normal.cross(rightVector(normal)).normalize();
    }

    /**
     * Rotates the local +Z axis of the pose so that it matches the text normal.
     * The caller has already translated to the text's world position.
     */
    public static void apply(PoseStack poseStack, HologramData data, Vec3 viewerEye) {
        Vec3 normal = planeNormal(data, viewerEye);
        float yaw = (float) Math.toDegrees(Math.atan2(-normal.x, normal.z));
        float pitch = (float) -Math.toDegrees(Math.asin(Math.max(-1.0D, Math.min(1.0D, normal.y))));
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
    }
}
