package com.holotext.network;

import com.holotext.HologramConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HologramConstants.MOD_ID, "main"),
            () -> HologramConstants.PROTOCOL,
            HologramConstants.PROTOCOL::equals,
            HologramConstants.PROTOCOL::equals);

    private ModNetwork() {
    }

    public static void register() {
        int index = 0;
        CHANNEL.registerMessage(index++, CreateHologramPacket.class, CreateHologramPacket::encode,
                CreateHologramPacket::decode, CreateHologramPacket::handle);
        CHANNEL.registerMessage(index++, UpdateHologramPacket.class, UpdateHologramPacket::encode,
                UpdateHologramPacket::decode, UpdateHologramPacket::handle);
        CHANNEL.registerMessage(index++, DeleteHologramPacket.class, DeleteHologramPacket::encode,
                DeleteHologramPacket::decode, DeleteHologramPacket::handle);
        CHANNEL.registerMessage(index++, SyncHologramsPacket.class, SyncHologramsPacket::encode,
                SyncHologramsPacket::decode, SyncHologramsPacket::handle);
        CHANNEL.registerMessage(index++, UpsertHologramPacket.class, UpsertHologramPacket::encode,
                UpsertHologramPacket::decode, UpsertHologramPacket::handle);
        CHANNEL.registerMessage(index++, RemoveHologramPacket.class, RemoveHologramPacket::encode,
                RemoveHologramPacket::decode, RemoveHologramPacket::handle);
        CHANNEL.registerMessage(index++, EditResultPacket.class, EditResultPacket::encode,
                EditResultPacket::decode, EditResultPacket::handle);
    }
}
