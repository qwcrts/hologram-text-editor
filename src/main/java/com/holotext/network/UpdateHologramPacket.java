package com.holotext.network;

import com.holotext.data.HologramData;
import com.holotext.server.HologramManager;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class UpdateHologramPacket {
    private final CompoundTag data;

    public UpdateHologramPacket(CompoundTag data) {
        this.data = data;
    }

    public UpdateHologramPacket(HologramData data) {
        this(data.toNbt());
    }

    public static void encode(UpdateHologramPacket message, FriendlyByteBuf buffer) {
        buffer.writeNbt(message.data);
    }

    public static UpdateHologramPacket decode(FriendlyByteBuf buffer) {
        CompoundTag tag = buffer.readNbt();
        return new UpdateHologramPacket(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(UpdateHologramPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                HologramManager.handleUpdate(player, message.data);
            }
        });
        context.setPacketHandled(true);
    }
}
