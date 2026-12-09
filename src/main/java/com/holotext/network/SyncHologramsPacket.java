package com.holotext.network;

import com.holotext.client.ClientHolograms;
import com.holotext.data.HologramData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class SyncHologramsPacket {
    private final ResourceKey<Level> dimension;
    private final List<HologramData> holograms;

    public SyncHologramsPacket(ResourceKey<Level> dimension, List<HologramData> holograms) {
        this.dimension = dimension;
        this.holograms = holograms;
    }

    public static void encode(SyncHologramsPacket message, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(message.dimension.location());
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (HologramData data : message.holograms) {
            list.add(data.toNbt());
        }
        root.put("Holograms", list);
        buffer.writeNbt(root);
    }

    public static SyncHologramsPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation location = buffer.readResourceLocation();
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
        CompoundTag root = buffer.readNbt();
        List<HologramData> holograms = new ArrayList<>();
        if (root != null) {
            ListTag list = root.getList("Holograms", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                try {
                    HologramData data = HologramData.fromNbt(list.getCompound(i));
                    if (data.id != null) {
                        holograms.add(data);
                    }
                } catch (Exception ignored) {
                    // Malformed entry: skip it rather than dropping the whole sync.
                }
            }
        }
        return new SyncHologramsPacket(dimension, holograms);
    }

    public static void handle(SyncHologramsPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHolograms.applySync(message.dimension, message.holograms)));
        context.setPacketHandled(true);
    }
}
