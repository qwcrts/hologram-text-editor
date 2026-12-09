package com.holotext.dev;

import com.holotext.HologramConstants;
import com.holotext.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Developer-only setup used by the automated client smoke test. Never active unless
 * {@code -Dholotext.clienttest=true} is passed to the game JVM.
 */
public final class HologramTestSetup {
    private static final Logger LOGGER = LoggerFactory.getLogger("HoloTextTest");
    private static final boolean ENABLED = Boolean.getBoolean("holotext.clienttest");

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!ENABLED || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!"Dev".equals(player.getGameProfile().getName())) {
            return;
        }
        player.setGameMode(GameType.CREATIVE);
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(ModRegistry.HOLOGRAM_EDITOR.get()));

        for (int x = -2; x <= 2; x++) {
            for (int z = 0; z <= 5; z++) {
                level.setBlockAndUpdate(new BlockPos(x, 4, z), Blocks.STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(new BlockPos(0, 5, 0), Blocks.STONE.defaultBlockState());
        player.teleportTo(level, 0.5D, 5.0D, 4.5D, 180.0F, 18.0F);
        LOGGER.info("[HoloText] client test setup complete at {}", player.blockPosition());
    }
}
