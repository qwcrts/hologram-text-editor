package com.holotext.client;

import com.holotext.ModRegistry;
import com.holotext.data.HologramAnimation;
import com.holotext.data.HologramData;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Client-side mirror of the server's hologram table for the current dimension.
 */
public final class ClientHolograms {
    public record EditResult(boolean success, Component message) {
    }

    private static final Map<UUID, HologramData> ACTIVE = new HashMap<>();
    private static final Map<UUID, Boolean> IN_RANGE = new HashMap<>();
    private static final Map<UUID, Long> ENTERED_AT = new HashMap<>();
    private static final Map<UUID, Long> EXIT_AT = new HashMap<>();
    private static ResourceKey<Level> dimension = Level.OVERWORLD;
    private static Consumer<EditResult> pendingResult;

    private ClientHolograms() {
    }

    public static Collection<HologramData> active() {
        return ACTIVE.values();
    }

    public static HologramData get(UUID id) {
        return ACTIVE.get(id);
    }

    public static ResourceKey<Level> dimension() {
        return dimension;
    }

    public static void applySync(ResourceKey<Level> newDimension, List<HologramData> holograms) {
        ACTIVE.clear();
        IN_RANGE.clear();
        ENTERED_AT.clear();
        EXIT_AT.clear();
        dimension = newDimension;
        for (HologramData data : holograms) {
            ACTIVE.put(data.id, data.copy());
            IN_RANGE.put(data.id, false);
            ENTERED_AT.put(data.id, 0L);
        }
    }

    public static void upsert(HologramData data, boolean animate) {
        if (data == null || data.id == null) {
            return;
        }
        ACTIVE.put(data.id, data.copy());
        if (animate) {
            IN_RANGE.put(data.id, false);
            ENTERED_AT.put(data.id, Util.getMillis());
            EXIT_AT.remove(data.id);
        } else {
            IN_RANGE.putIfAbsent(data.id, false);
            ENTERED_AT.putIfAbsent(data.id, 0L);
        }
    }

    public static void remove(UUID id) {
        ACTIVE.remove(id);
        IN_RANGE.remove(id);
        ENTERED_AT.remove(id);
        EXIT_AT.remove(id);
    }

    public static void clear() {
        ACTIVE.clear();
        IN_RANGE.clear();
        ENTERED_AT.clear();
        EXIT_AT.clear();
        pendingResult = null;
    }

    public static void setPendingResult(Consumer<EditResult> callback) {
        pendingResult = callback;
    }

    public static void onEditResult(boolean success, Component message) {
        Consumer<EditResult> callback = pendingResult;
        pendingResult = null;
        if (callback != null) {
            callback.accept(new EditResult(success, message));
        }
    }

    /**
     * Updates the in-range state, resetting the entrance timer when the text
     * becomes visible again and starting the exit timer when it leaves.
     */
    public static void updateVisibility(HologramData data, boolean visible, long now) {
        if (data == null || data.id == null) {
            return;
        }
        boolean was = Boolean.TRUE.equals(IN_RANGE.get(data.id));
        IN_RANGE.put(data.id, visible);
        if (visible) {
            if (!was || !ENTERED_AT.containsKey(data.id) || ENTERED_AT.getOrDefault(data.id, 0L) <= 0L) {
                ENTERED_AT.put(data.id, now);
                EXIT_AT.remove(data.id);
            }
        } else if (was) {
            EXIT_AT.put(data.id, now);
        }
    }

    public static boolean isVisible(UUID id) {
        return Boolean.TRUE.equals(IN_RANGE.get(id));
    }

    public static boolean isExitActive(HologramData data, long now) {
        if (data == null || data.id == null || data.animationOut == HologramAnimation.NONE) {
            return false;
        }
        Long exit = EXIT_AT.get(data.id);
        return exit != null && now - exit < durationMillis(data);
    }

    /** 0..1 eased entrance progress. */
    public static float entranceProgress(HologramData data, long now) {
        Long entered = ENTERED_AT.get(data.id);
        if (entered == null || entered <= 0L) {
            return 1.0F;
        }
        return easeOut(Math.min(1.0F, (now - entered) / (float) durationMillis(data)));
    }

    /** 0..1 eased exit progress; 1 when no exit is running. */
    public static float exitProgress(HologramData data, long now) {
        Long exit = EXIT_AT.get(data.id);
        if (exit == null) {
            return 1.0F;
        }
        return easeOut(Math.min(1.0F, (now - exit) / (float) durationMillis(data)));
    }

    private static int durationMillis(HologramData data) {
        return Math.max(1, Math.round(data.animationDuration * 1000.0F));
    }

    private static float easeOut(float linear) {
        float inverse = 1.0F - linear;
        return 1.0F - inverse * inverse * inverse;
    }

    public static boolean isHoldingEditor(Player player) {
        return player != null && (player.getMainHandItem().is(ModRegistry.HOLOGRAM_EDITOR.get())
                || player.getOffhandItem().is(ModRegistry.HOLOGRAM_EDITOR.get()));
    }

    public static boolean canInteract() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.screen == null && isHoldingEditor(minecraft.player);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }
}
