package com.holotext.network;

import com.holotext.client.ClientHolograms;
import com.holotext.data.HologramData;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class UpsertHologramPacket {
    private final HologramData data;
    private final boolean animate;

    public UpsertHologramPacket(HologramData data, boolean animate) {
        this.data = data;
        this.animate = animate;
    }

    public static void encode(UpsertHologramPacket message, FriendlyByteBuf buffer) {
        buffer.writeNbt(message.data.toNbt());
        buffer.writeBoolean(message.animate);
    }

    public static UpsertHologramPacket decode(FriendlyByteBuf buffer) {
        CompoundTag tag = buffer.readNbt();
        boolean animate = buffer.readBoolean();
        HologramData data = tag == null ? new HologramData() : HologramData.fromNbt(tag);
        return new UpsertHologramPacket(data, animate);
    }

    public static void handle(UpsertHologramPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHolograms.upsert(message.data, message.animate)));
        context.setPacketHandled(true);
    }
}
