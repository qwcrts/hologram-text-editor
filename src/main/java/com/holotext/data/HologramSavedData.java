package com.holotext.data;

import com.holotext.HologramConstants;
import com.holotext.HologramTextEditorMod;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * World-scoped authoritative store. All dimensions share this single SavedData so
 * a player can travel between dimensions without losing entries.
 */
public class HologramSavedData extends SavedData {
    private final Map<UUID, HologramData> holograms = new HashMap<>();

    public static HologramSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(HologramSavedData::load,
                HologramSavedData::new, HologramConstants.DATA_NAME);
    }

    public static HologramSavedData load(CompoundTag tag) {
        HologramSavedData data = new HologramSavedData();
        int version = tag.getInt("Version");
        if (version != HologramConstants.DATA_VERSION) {
            HologramTextEditorMod.LOGGER.warn("Ignoring hologram data with unsupported version {}", version);
            return data;
        }
        ListTag list = tag.getList("Holograms", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            try {
                HologramData hologram = HologramData.fromNbt(list.getCompound(i));
                if (hologram.id != null) {
                    data.holograms.put(hologram.id, hologram);
                }
            } catch (Exception exception) {
                HologramTextEditorMod.LOGGER.warn("Skipping malformed hologram entry {}", i, exception);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Version", HologramConstants.DATA_VERSION);
        ListTag list = new ListTag();
        for (HologramData hologram : this.holograms.values()) {
            list.add(hologram.toNbt());
        }
        tag.put("Holograms", list);
        return tag;
    }

    public HologramData get(UUID id) {
        return this.holograms.get(id);
    }

    public void put(HologramData data) {
        if (data.id != null) {
            this.holograms.put(data.id, data);
            this.setDirty();
        }
    }

    public void remove(UUID id) {
        if (this.holograms.remove(id) != null) {
            this.setDirty();
        }
    }

    public Collection<HologramData> all() {
        return Collections.unmodifiableCollection(this.holograms.values());
    }

    public List<HologramData> forDimension(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        return this.holograms.values().stream().filter(data -> data.dimension.equals(dimension)).toList();
    }
}
