package com.holotext.network;

import com.holotext.server.HologramManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class DeleteHologramPacket {
    private final UUID id;

    public DeleteHologramPacket(UUID id) {
        this.id = id;
    }

    public static void encode(DeleteHologramPacket message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.id);
    }

    public static DeleteHologramPacket decode(FriendlyByteBuf buffer) {
        return new DeleteHologramPacket(buffer.readUUID());
    }

    public static void handle(DeleteHologramPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                HologramManager.handleDelete(player, message.id);
            }
        });
        context.setPacketHandled(true);
    }
}
