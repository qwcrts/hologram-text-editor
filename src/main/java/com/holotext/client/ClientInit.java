package com.holotext.client;

import com.holotext.dev.HologramClientTest;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Client-only event wiring. Loaded through DistExecutor from the mod constructor.
 */
public final class ClientInit {
    private ClientInit() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new HologramRenderer());
        MinecraftForge.EVENT_BUS.register(new HologramInputHandler());
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientHolograms.clear());
        if (Boolean.getBoolean("holotext.clienttest")) {
            MinecraftForge.EVENT_BUS.register(new HologramClientTest());
        }
    }
}
