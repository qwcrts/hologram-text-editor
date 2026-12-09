package com.holotext;

import com.holotext.client.ClientInit;
import com.holotext.dev.HologramTestSetup;
import com.holotext.network.ModNetwork;
import com.holotext.server.HologramManager;
import com.holotext.server.HologramSelfTest;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(HologramConstants.MOD_ID)
public class HologramTextEditorMod {
    public static final Logger LOGGER = LoggerFactory.getLogger("HoloText");

    public HologramTextEditorMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(modBus);
        modBus.addListener(this::commonSetup);

        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(new HologramManager());
        MinecraftForge.EVENT_BUS.register(new HologramSelfTest());
        MinecraftForge.EVENT_BUS.register(new HologramTestSetup());

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientInit::init);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HoloText common setup complete");
    }
}
