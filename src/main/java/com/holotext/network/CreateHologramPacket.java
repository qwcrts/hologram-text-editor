package com.holotext.network;

import com.holotext.data.HologramData;
import com.holotext.server.HologramManager;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class CreateHologramPacket {
    private final CompoundTag data;

    public CreateHologramPacket(CompoundTag data) {
        this.data = data;
    }

    public CreateHologramPacket(HologramData data) {
        this(data.toNbt());
    }

    public static void encode(CreateHologramPacket message, FriendlyByteBuf buffer) {
        buffer.writeNbt(message.data);
    }

    public static CreateHologramPacket decode(FriendlyByteBuf buffer) {
        CompoundTag tag = buffer.readNbt();
        return new CreateHologramPacket(tag == null ? new CompoundTag() : tag);
    }

    public static void handle(CreateHologramPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                HologramManager.handleCreate(player, message.data);
            }
        });
        context.setPacketHandled(true);
    }
}
