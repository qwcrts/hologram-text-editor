package com.holotext.network;

import com.holotext.client.ClientHolograms;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class RemoveHologramPacket {
    private final UUID id;

    public RemoveHologramPacket(UUID id) {
        this.id = id;
    }

    public static void encode(RemoveHologramPacket message, FriendlyByteBuf buffer) {
        buffer.writeUUID(message.id);
    }

    public static RemoveHologramPacket decode(FriendlyByteBuf buffer) {
        return new RemoveHologramPacket(buffer.readUUID());
    }

    public static void handle(RemoveHologramPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHolograms.remove(message.id)));
        context.setPacketHandled(true);
    }
}
