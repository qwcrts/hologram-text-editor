package com.holotext.network;

import com.holotext.client.ClientHolograms;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class EditResultPacket {
    private final boolean success;
    private final Component message;

    public EditResultPacket(boolean success, Component message) {
        this.success = success;
        this.message = message;
    }

    public static void encode(EditResultPacket message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.success);
        buffer.writeComponent(message.message);
    }

    public static EditResultPacket decode(FriendlyByteBuf buffer) {
        return new EditResultPacket(buffer.readBoolean(), buffer.readComponent());
    }

    public static void handle(EditResultPacket message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHolograms.onEditResult(message.success, message.message)));
        context.setPacketHandled(true);
    }
}
