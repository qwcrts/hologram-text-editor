package com.holotext.server;

import com.holotext.HologramConstants;
import com.holotext.HologramTextEditorMod;
import com.holotext.data.HologramAnimation;
import com.holotext.data.HologramData;
import com.holotext.data.HologramSavedData;
import com.holotext.network.CreateHologramPacket;
import com.holotext.network.DeleteHologramPacket;
import com.holotext.network.EditResultPacket;
import com.holotext.network.RemoveHologramPacket;
import com.holotext.network.SyncHologramsPacket;
import com.holotext.network.UpsertHologramPacket;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Headless smoke tests for persistence and packet codecs. Enabled with
 * {@code -Dholotext.selftest=true}; exits the server with status 1 on failure
 * when {@code -Dholotext.selftest.exit=true} is also set.
 */
public class HologramSelfTest {
    private final List<String> failures = new ArrayList<>();

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("holotext.selftest")) {
            return;
        }
        this.failures.clear();
        testDataRoundTrip();
        testOrientation();
        testSavedDataRoundTrip();
        testPacketCodecs();
        testValidation();
        if (this.failures.isEmpty()) {
            HologramTextEditorMod.LOGGER.info("[HoloText] selftest PASS");
            System.out.println("[HoloText] selftest PASS");
        } else {
            HologramTextEditorMod.LOGGER.error("[HoloText] selftest FAIL: {}", this.failures);
            System.out.println("[HoloText] selftest FAIL: " + this.failures);
        }
        if (Boolean.getBoolean("holotext.selftest.exit")) {
            event.getServer().execute(() -> event.getServer().halt(!this.failures.isEmpty()));
        }
    }

    private void testDataRoundTrip() {
        HologramData data = sample();
        HologramData back = HologramData.fromNbt(data.toNbt());
        check("id", data.id.equals(back.id));
        check("dimension", data.dimension.equals(back.dimension));
        check("position", data.x == back.x && data.y == back.y && data.z == back.z);
        check("text", data.text.equals(back.text));
        check("size", data.size == back.size);
        check("color", data.color == back.color);
        check("brightness", data.brightness == back.brightness);
        check("opacity", data.opacity == back.opacity);
        check("bgColor", data.bgColor == back.bgColor);
        check("bgOpacity", data.bgOpacity == back.bgOpacity);
        check("font", data.font.equals(back.font));
        check("orientation", data.yaw == back.yaw && data.pitch == back.pitch);
        check("follow", data.follow == back.follow);
        check("followRange", data.followRange == back.followRange);
        check("rainbowText", data.rainbowText == back.rainbowText);
        check("rainbowBg", data.rainbowBg == back.rainbowBg);
        check("bold", data.bold == back.bold);
        check("italic", data.italic == back.italic);
        check("underline", data.underline == back.underline);
        check("strikethrough", data.strikethrough == back.strikethrough);
        check("animation", data.animation == back.animation);
        check("animationOut", data.animationOut == back.animationOut);
        check("animationDuration", data.animationDuration == back.animationDuration);
        check("viewDistance", data.viewDistance == back.viewDistance);
    }

    private void testOrientation() {
        Vec3 origin = Vec3.ZERO;
        HologramData top = new HologramData();
        top.setPosition(origin);
        top.setOrientationFromFace(Direction.UP, 30.0F, origin, new Vec3(10.0D, 0.0D, 0.0D));
        check("top face pitch", Math.abs(top.pitch) < 1.0E-4F);
        check("top face yaw", Math.abs(Mth.wrapDegrees(top.yaw + 90.0F)) < 1.0E-4F);

        HologramData bottom = new HologramData();
        bottom.setPosition(origin);
        bottom.setOrientationFromFace(Direction.DOWN, 30.0F, origin, new Vec3(0.0D, 10.0D, 0.0D));
        check("bottom face pitch", Math.abs(bottom.pitch) < 1.0E-4F);
        check("bottom face yaw fallback", Math.abs(Mth.wrapDegrees(bottom.yaw - 30.0F)) < 1.0E-4F);

        HologramData side = new HologramData();
        side.setOrientationFromFace(Direction.NORTH, 0.0F);
        check("side face yaw", Math.abs(Mth.wrapDegrees(side.yaw - 180.0F)) < 1.0E-4F);
        check("side face pitch", Math.abs(side.pitch) < 1.0E-4F);

        HologramData follow = new HologramData();
        follow.follow = true;
        follow.followRange = 16.0F;
        check("follow in range", follow.isFollowActive(new Vec3(0.0D, 0.0D, 10.0D)));
        check("follow out of range", !follow.isFollowActive(new Vec3(0.0D, 0.0D, 20.0D)));

        HologramData aimed = new HologramData();
        aimed.setPosition(origin);
        aimed.faceToward(new Vec3(10.0D, 0.0D, 0.0D));
        check("face toward yaw", Math.abs(Mth.wrapDegrees(aimed.yaw + 90.0F)) < 1.0E-4F);
        check("face toward pitch", Math.abs(aimed.pitch) < 1.0E-4F);
    }

    private void testSavedDataRoundTrip() {
        HologramData data = sample();
        HologramSavedData saved = new HologramSavedData();
        saved.put(data);
        CompoundTag tag = saved.save(new CompoundTag());
        HologramSavedData loaded = HologramSavedData.load(tag);
        HologramData back = loaded.get(data.id);
        check("saveddata loaded", back != null);
        if (back != null) {
            check("saveddata text", data.text.equals(back.text));
            check("saveddata dimension", data.dimension.equals(back.dimension));
        }
        check("saveddata size", loaded.all().size() == 1);
    }

    private void testPacketCodecs() {
        HologramData data = sample();
        CompoundTag tag = data.toNbt();

        FriendlyByteBuf createBuffer = new FriendlyByteBuf(Unpooled.buffer());
        CreateHologramPacket.encode(new CreateHologramPacket(tag), createBuffer);
        CreateHologramPacket create = CreateHologramPacket.decode(createBuffer);
        check("create packet", createBuffer.readableBytes() == 0);
        check("create packet text", HologramData.fromNbt(readCreate(create)).text.equals(data.text));

        FriendlyByteBuf upsertBuffer = new FriendlyByteBuf(Unpooled.buffer());
        UpsertHologramPacket.encode(new UpsertHologramPacket(data, true), upsertBuffer);
        UpsertHologramPacket upsert = UpsertHologramPacket.decode(upsertBuffer);
        check("upsert packet", upsertBuffer.readableBytes() == 0);

        FriendlyByteBuf syncBuffer = new FriendlyByteBuf(Unpooled.buffer());
        SyncHologramsPacket.encode(new SyncHologramsPacket(Level.OVERWORLD, List.of(data)), syncBuffer);
        SyncHologramsPacket sync = SyncHologramsPacket.decode(syncBuffer);
        check("sync packet", syncBuffer.readableBytes() == 0);

        FriendlyByteBuf removeBuffer = new FriendlyByteBuf(Unpooled.buffer());
        RemoveHologramPacket.encode(new RemoveHologramPacket(data.id), removeBuffer);
        RemoveHologramPacket remove = RemoveHologramPacket.decode(removeBuffer);
        check("remove packet", removeBuffer.readableBytes() == 0);

        FriendlyByteBuf deleteBuffer = new FriendlyByteBuf(Unpooled.buffer());
        DeleteHologramPacket.encode(new DeleteHologramPacket(data.id), deleteBuffer);
        DeleteHologramPacket delete = DeleteHologramPacket.decode(deleteBuffer);
        check("delete packet", deleteBuffer.readableBytes() == 0);

        FriendlyByteBuf resultBuffer = new FriendlyByteBuf(Unpooled.buffer());
        EditResultPacket.encode(new EditResultPacket(true, Component.translatable("holotext.result.saved")),
                resultBuffer);
        EditResultPacket result = EditResultPacket.decode(resultBuffer);
        check("edit result packet", resultBuffer.readableBytes() == 0);
    }

    private static CompoundTag readCreate(CreateHologramPacket packet) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CreateHologramPacket.encode(packet, buffer);
        CreateHologramPacket decoded = CreateHologramPacket.decode(buffer);
        FriendlyByteBuf reEncode = new FriendlyByteBuf(Unpooled.buffer());
        CreateHologramPacket.encode(decoded, reEncode);
        return reEncode.readNbt();
    }

    private void testValidation() {
        HologramData empty = sample();
        empty.text = "   ";
        check("reject empty", empty.validate() != null);

        HologramData tooLong = sample();
        tooLong.text = "x".repeat(HologramConstants.MAX_TEXT + 1);
        check("reject too long", tooLong.validate() != null);

        HologramData badFont = sample();
        badFont.font = "not a resource location";
        check("reject bad font", badFont.validate() != null);

        HologramData good = sample();
        check("accept sample", good.validate() == null);
    }

    private static HologramData sample() {
        HologramData data = new HologramData();
        data.id = UUID.randomUUID();
        data.dimension = Level.OVERWORLD;
        data.x = 12.5D;
        data.y = 65.25D;
        data.z = -3.75D;
        data.text = "全息文本\nHoloText";
        data.size = 0.75F;
        data.color = 0xFFD700;
        data.brightness = 1.4F;
        data.opacity = 0.8F;
        data.bgColor = 0x102030;
        data.bgOpacity = 0.35F;
        data.font = "minecraft:uniform";
        data.yaw = 45.0F;
        data.pitch = -10.0F;
        data.follow = true;
        data.followRange = 24.0F;
        data.rainbowText = true;
        data.rainbowBg = true;
        data.bold = true;
        data.italic = true;
        data.underline = true;
        data.strikethrough = true;
        data.animation = HologramAnimation.FADE;
        data.animationOut = HologramAnimation.SLIDE;
        data.animationDuration = 2.5F;
        data.viewDistance = 96;
        return data;
    }

    private void check(String name, boolean condition) {
        if (!condition) {
            this.failures.add(name);
        }
    }
}

