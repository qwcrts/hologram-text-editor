package com.holotext.dev;

import com.holotext.ModRegistry;
import com.holotext.client.ClientHolograms;
import com.holotext.client.gui.HologramEditorScreen;
import com.holotext.data.HologramData;
import com.holotext.network.CreateHologramPacket;
import com.holotext.network.ModNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Automated in-process smoke test for the editor interaction. Active only when
 * {@code -Dholotext.clienttest=true}. It waits for the quick-play world, triggers Shift+Right-Click,
 * opens the editor, writes text, saves, and reports whether the hologram arrived from the server.
 */
public final class HologramClientTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("HoloTextTest");
    private static final boolean ENABLED = Boolean.getBoolean("holotext.clienttest");

    private int phase;
    private int ticks;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        this.ticks++;
        switch (this.phase) {
            case 0 -> {
                if (this.ticks > 60 && minecraft.screen == null) {
                    boolean holding = ClientHolograms.isHoldingEditor(minecraft.player);
                    LOGGER.info("[HoloText] client test ready, holding editor={}, pos={}", holding,
                            minecraft.player.blockPosition());
                    minecraft.options.keyShift.setDown(true);
                    this.phase = 1;
                    this.ticks = 0;
                }
            }
            case 1 -> {
                if (this.ticks >= 2) {
                    KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
                    LOGGER.info("[HoloText] client test sent Shift+Right-Click");
                    this.phase = 2;
                    this.ticks = 0;
                }
            }
            case 2 -> {
                if (this.ticks >= 3) {
                    minecraft.options.keyShift.setDown(false);
                    if (minecraft.screen instanceof HologramEditorScreen) {
                        LOGGER.info("[HoloText] client test editor opened");
                        this.phase = 3;
                    } else {
                        LOGGER.error("[HoloText] client test FAIL: editor did not open, screen={}",
                                minecraft.screen == null ? "null" : minecraft.screen.getClass().getName());
                        this.phase = 99;
                    }
                    this.ticks = 0;
                }
            }
            case 3 -> {
                if (this.ticks >= 5) {
                    MultiLineEditBox textArea = null;
                    Button save = null;
                    for (GuiEventListener listener : minecraft.screen.children()) {
                        if (listener instanceof MultiLineEditBox box) {
                            textArea = box;
                        } else if (listener instanceof Button button && isSaveButton(button)) {
                            save = button;
                        }
                    }
                    if (textArea == null || save == null) {
                        LOGGER.error("[HoloText] client test FAIL: widgets missing textArea={} save={}",
                                textArea != null, save != null);
                        this.phase = 99;
                    } else {
                        if (minecraft.screen instanceof HologramEditorScreen editor) {
                            editor.setFocused(textArea);
                        }
                        textArea.setValue("全息文本测试\nHoloText test");
                        save.onPress();
                        LOGGER.info("[HoloText] client test filled text and pressed save");
                        this.phase = 4;
                    }
                    this.ticks = 0;
                }
            }
            case 4 -> {
                if (this.ticks >= 40) {
                    int count = ClientHolograms.active().size();
                    if (minecraft.screen == null && count > 0) {
                        LOGGER.info("[HoloText] client test PASS: holograms={}, screen closed", count);
                        this.phase = 5;
                    } else {
                        LOGGER.error("[HoloText] client test FAIL: holograms={}, screen={}", count,
                                minecraft.screen == null ? "null" : minecraft.screen.getClass().getName());
                        this.phase = 99;
                    }
                    this.ticks = 0;
                }
            }
            case 5 -> {
                if (this.ticks >= 10) {
                    createRainbowHologram(minecraft);
                    this.phase = 6;
                    this.ticks = 0;
                }
            }
            case 6 -> {
                if (this.ticks >= 40) {
                    int count = ClientHolograms.active().size();
                    LOGGER.info("[HoloText] client test rainbow/follow holograms={}", count);
                    if (count < 2) {
                        LOGGER.error("[HoloText] client test FAIL: rainbow hologram missing, count={}", count);
                        this.phase = 99;
                    } else {
                        HologramData top = new HologramData();
                        top.setOrientationFromFace(Direction.UP, 45.0F);
                        boolean orientationOk = Math.abs(top.pitch) < 1.0E-4F
                                && Math.abs(Mth.wrapDegrees(top.yaw - 45.0F)) < 1.0E-4F;
                        LOGGER.info("[HoloText] client test top-face orientation yaw={}, pitch={}, ok={}",
                                top.yaw, top.pitch, orientationOk);
                        if (!orientationOk) {
                            LOGGER.error("[HoloText] client test FAIL: top-face orientation");
                        }
                        HologramData follow = ClientHolograms.active().stream()
                                .filter(data -> data.follow).findFirst().orElse(null);
                        boolean followOk = follow != null && follow.followRange == 16.0F
                                && follow.isFollowActive(minecraft.player.getEyePosition());
                        LOGGER.info("[HoloText] client test follow range={}, active={}, ok={}",
                                follow == null ? -1.0F : follow.followRange,
                                follow != null && follow.isFollowActive(minecraft.player.getEyePosition()), followOk);
                        if (!followOk) {
                            LOGGER.error("[HoloText] client test FAIL: follow range");
                        }
                        this.phase = 7;
                        this.ticks = 0;
                    }
                }
            }
            case 7 -> {
                // Give the world screenshot a few seconds while the rainbow hologram is visible.
                if (this.ticks >= 120) {
                    if (!ClientHolograms.active().isEmpty()) {
                        minecraft.setScreen(new HologramEditorScreen(
                                ClientHolograms.active().iterator().next().copy(), false));
                        this.phase = 8;
                    } else {
                        this.phase = 99;
                    }
                    this.ticks = 0;
                }
            }
            case 8 -> {
                if (this.ticks >= 5) {
                    Button styleTab = findButton(minecraft.screen, "Style", "样式");
                    if (styleTab != null) {
                        styleTab.onPress();
                        LOGGER.info("[HoloText] client test style tab opened for GUI screenshot");
                        this.phase = 9;
                    } else {
                        LOGGER.warn("[HoloText] client test style tab not found");
                        this.phase = 99;
                    }
                    this.ticks = 0;
                }
            }
            case 9 -> {
                if (this.ticks >= 5) {
                    Button fontButton = findButton(minecraft.screen, "Choose font...", "选择字体……");
                    if (fontButton != null) {
                        fontButton.onPress();
                        LOGGER.info("[HoloText] client test opened font picker");
                    } else {
                        LOGGER.warn("[HoloText] client test font picker button not found");
                    }
                    this.phase = 10;
                    this.ticks = 0;
                }
            }
            case 10 -> {
                if (this.ticks >= 5) {
                    if (minecraft.screen instanceof com.holotext.client.gui.FontSelectScreen) {
                        LOGGER.info("[HoloText] client test font picker PASS");
                    } else {
                        LOGGER.error("[HoloText] client test FAIL: font picker screen={}",
                                minecraft.screen == null ? "null" : minecraft.screen.getClass().getName());
                    }
                    this.phase = 99;
                    this.ticks = 0;
                }
            }
            default -> {
            }
        }
    }

    private static void createRainbowHologram(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        Vec3 look = minecraft.player.getLookAngle();
        Vec3 pos = minecraft.player.position().add(look.scale(4.0D)).add(0.0D, 1.4D, 0.0D);
        HologramData data = new HologramData();
        data.id = UUID.randomUUID();
        data.dimension = minecraft.level.dimension();
        data.setPosition(pos);
        data.text = "彩虹彩虹 Rainbow\nFollow test";
        data.size = 0.7F;
        data.color = 0xFFAA00;
        data.bgColor = 0x101020;
        data.bgOpacity = 0.35F;
        data.rainbowText = true;
        data.rainbowBg = true;
        data.follow = true;
        data.animation = com.holotext.data.HologramAnimation.FADE;
        data.viewDistance = 64;
        ModNetwork.CHANNEL.sendToServer(new CreateHologramPacket(data));
        LOGGER.info("[HoloText] client test created rainbow/follow hologram at {}", pos);
    }

    private static Button findButton(net.minecraft.client.gui.screens.Screen screen, String... labels) {
        if (screen == null) {
            return null;
        }
        for (GuiEventListener listener : screen.children()) {
            if (listener instanceof Button button) {
                String text = button.getMessage().getString();
                for (String label : labels) {
                    if (text.equals(label)) {
                        return button;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSaveButton(Button button) {
        String text = button.getMessage().getString();
        return text.equals("Save") || text.equals("保存");
    }
}
