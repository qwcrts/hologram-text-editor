package com.holotext.server;

import com.holotext.HologramConstants;
import com.holotext.ModRegistry;
import com.holotext.data.HologramData;
import com.holotext.data.HologramSavedData;
import com.holotext.network.EditResultPacket;
import com.holotext.network.ModNetwork;
import com.holotext.network.RemoveHologramPacket;
import com.holotext.network.SyncHologramsPacket;
import com.holotext.network.UpsertHologramPacket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Authoritative handling for all create/update/delete requests. Everything is
 * validated and persisted here; clients only ever receive copies.
 */
public class HologramManager {
    private static final class RateWindow {
        long windowStart;
        int count;
    }

    private static final Map<UUID, RateWindow> RATE_WINDOWS = new HashMap<>();

    public static HologramSavedData store(MinecraftServer server) {
        return HologramSavedData.get(server);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncAll(player);
        }
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncAll(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RATE_WINDOWS.remove(player.getUUID());
        }
    }

    private static boolean allow(ServerPlayer player) {
        long now = System.currentTimeMillis();
        RateWindow window = RATE_WINDOWS.computeIfAbsent(player.getUUID(), ignored -> new RateWindow());
        if (now - window.windowStart >= 1000L) {
            window.windowStart = now;
            window.count = 0;
        }
        window.count++;
        return window.count <= HologramConstants.RATE_LIMIT_PER_SECOND;
    }

    public static void syncAll(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        List<HologramData> list = new ArrayList<>();
        for (HologramData data : store(server).forDimension(player.level().dimension())) {
            list.add(data.copy());
        }
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncHologramsPacket(player.level().dimension(), list));
    }

    public static void handleCreate(ServerPlayer player, CompoundTag tag) {
        if (!isHoldingEditor(player)) {
            sendResult(player, false, Component.translatable("holotext.error.not_holding"));
            return;
        }
        if (!allow(player)) {
            sendResult(player, false, Component.translatable("holotext.error.rate_limited"));
            return;
        }
        HologramData data;
        try {
            data = HologramData.fromNbt(tag);
        } catch (Exception exception) {
            sendResult(player, false, Component.translatable("holotext.error.invalid"));
            return;
        }
        data.id = UUID.randomUUID();
        // The player's current dimension is authoritative.
        data.dimension = player.level().dimension();
        data.clamp();
        Component error = data.validate();
        if (error != null) {
            sendResult(player, false, error);
            return;
        }
        if (!withinEditDistance(player, data)) {
            sendResult(player, false, Component.translatable("holotext.error.too_far"));
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        store(server).put(data);
        broadcastUpsert(server, data, true);
        sendResult(player, true, Component.translatable("holotext.result.created"));
    }

    public static void handleUpdate(ServerPlayer player, CompoundTag tag) {
        if (!isHoldingEditor(player)) {
            sendResult(player, false, Component.translatable("holotext.error.not_holding"));
            return;
        }
        if (!allow(player)) {
            sendResult(player, false, Component.translatable("holotext.error.rate_limited"));
            return;
        }
        UUID id;
        HologramData incoming;
        try {
            incoming = HologramData.fromNbt(tag);
            id = incoming.id;
        } catch (Exception exception) {
            sendResult(player, false, Component.translatable("holotext.error.invalid"));
            return;
        }
        if (id == null) {
            sendResult(player, false, Component.translatable("holotext.error.invalid"));
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        HologramSavedData store = store(server);
        HologramData existing = store.get(id);
        if (existing == null) {
            sendResult(player, false, Component.translatable("holotext.error.not_found"));
            return;
        }
        if (!existing.dimension.equals(player.level().dimension())) {
            sendResult(player, false, Component.translatable("holotext.error.wrong_dimension"));
            return;
        }
        if (!withinEditDistance(player, existing)) {
            sendResult(player, false, Component.translatable("holotext.error.too_far"));
            return;
        }
        incoming.dimension = existing.dimension;
        incoming.clamp();
        Component error = incoming.validate();
        if (error != null) {
            sendResult(player, false, error);
            return;
        }
        if (!withinEditDistance(player, incoming)) {
            sendResult(player, false, Component.translatable("holotext.error.too_far"));
            return;
        }
        store.put(incoming);
        broadcastUpsert(server, incoming, true);
        sendResult(player, true, Component.translatable("holotext.result.saved"));
    }

    public static void handleDelete(ServerPlayer player, UUID id) {
        if (!isHoldingEditor(player)) {
            sendResult(player, false, Component.translatable("holotext.error.not_holding"));
            return;
        }
        if (!allow(player)) {
            sendResult(player, false, Component.translatable("holotext.error.rate_limited"));
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        HologramSavedData store = store(server);
        HologramData existing = store.get(id);
        if (existing == null) {
            sendResult(player, false, Component.translatable("holotext.error.not_found"));
            return;
        }
        if (!existing.dimension.equals(player.level().dimension()) || !withinEditDistance(player, existing)) {
            sendResult(player, false, Component.translatable("holotext.error.too_far"));
            return;
        }
        store.remove(id);
        broadcastRemove(server, existing);
        sendResult(player, true, Component.translatable("holotext.result.deleted"));
    }

    private static boolean isHoldingEditor(ServerPlayer player) {
        return player.getMainHandItem().is(ModRegistry.HOLOGRAM_EDITOR.get())
                || player.getOffhandItem().is(ModRegistry.HOLOGRAM_EDITOR.get());
    }

    private static boolean withinEditDistance(ServerPlayer player, HologramData data) {
        double limit = HologramConstants.MAX_EDIT_DISTANCE * HologramConstants.MAX_EDIT_DISTANCE;
        return player.distanceToSqr(data.x, data.y, data.z) <= limit;
    }

    private static void broadcastUpsert(MinecraftServer server, HologramData data, boolean animate) {
        for (ServerPlayer target : server.getPlayerList().getPlayers()) {
            if (target.level().dimension().equals(data.dimension)) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> target),
                        new UpsertHologramPacket(data, animate));
            }
        }
    }

    private static void broadcastRemove(MinecraftServer server, HologramData data) {
        for (ServerPlayer target : server.getPlayerList().getPlayers()) {
            if (target.level().dimension().equals(data.dimension)) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> target),
                        new RemoveHologramPacket(data.id));
            }
        }
    }

    public static void sendResult(ServerPlayer player, boolean success, Component message) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new EditResultPacket(success, message));
    }
}
