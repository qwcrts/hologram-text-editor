package com.holotext.client;

import com.holotext.HologramConstants;
import com.holotext.client.gui.HologramEditorScreen;
import com.holotext.data.HologramData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class HologramInputHandler {
    @SubscribeEvent
    public void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || minecraft.level == null) {
            return;
        }
        if (!minecraft.player.isShiftKeyDown() || !ClientHolograms.isHoldingEditor(minecraft.player)) {
            return;
        }

        HologramPicker.PickResult picked = HologramPicker.pick(minecraft, HologramConstants.PICK_REACH);
        if (picked != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
            minecraft.setScreen(new HologramEditorScreen(picked.data().copy(), false));
            return;
        }

        HitResult hitResult = minecraft.hitResult;
        if (hitResult instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            HologramData data = new HologramData();
            data.dimension = minecraft.player.level().dimension();
            Vec3 center = Vec3.atCenterOf(blockHit.getBlockPos().relative(blockHit.getDirection()));
            data.setPosition(center);
            data.setOrientationFromFace(blockHit.getDirection(), minecraft.player.getYRot(), center,
                    minecraft.player.getEyePosition());
            event.setCanceled(true);
            event.setSwingHand(false);
            minecraft.setScreen(new HologramEditorScreen(data, true));
        }
    }
}
