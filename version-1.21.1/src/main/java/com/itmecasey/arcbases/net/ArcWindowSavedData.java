package com.itmecasey.arcbases.net;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcWindowAccess;
import com.itmecasey.arcbases.ArcWindowSettings;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class ArcWindowSavedData extends SavedData {
    public static final Factory<ArcWindowSavedData> FACTORY =
            new Factory<>(ArcWindowSavedData::new, ArcWindowSavedData::load, null);

    private final Map<Long, ArcWindowSettings.Entry> entries = new HashMap<>();

    public ArcWindowSavedData() {
    }

    public static ArcWindowSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ArcWindowSavedData data = new ArcWindowSavedData();
        ListTag list = tag.getList("windows", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag row = list.getCompound(i);
            long pos = row.getLong("pos");
            String ownerStr = row.getString("owner");
            UUID owner = null;
            if (!ownerStr.isEmpty()) {
                try {
                    owner = UUID.fromString(ownerStr);
                } catch (IllegalArgumentException ignored) {
                }
            }
            ArcWindowSettings.Entry e = new ArcWindowSettings.Entry(
                    ArcForcefieldStyle.fromName(row.getString("style")),
                    ArcWindowSettings.clampOpacity(row.contains("opacity") ? row.getFloat("opacity") : ArcWindowSettings.DEFAULT_OPACITY),
                    ArcWindowAccess.fromName(row.getString("access")),
                    row.getBoolean("locked"),
                    owner
            );
            if (!e.isDefault()) {
                data.entries.put(pos, e);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<Long, ArcWindowSettings.Entry> e : entries.entrySet()) {
            ArcWindowSettings.Entry val = e.getValue();
            if (!val.isDefault()) {
                CompoundTag row = new CompoundTag();
                row.putLong("pos", e.getKey());
                row.putString("style", val.style().name());
                row.putFloat("opacity", val.opacity());
                row.putString("access", val.access().name());
                row.putBoolean("locked", val.locked());
                if (val.owner() != null) {
                    row.putString("owner", val.owner().toString());
                }
                list.add(row);
            }
        }
        tag.put("windows", list);
        return tag;
    }

    public static ArcWindowSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "arcbases_windows");
    }

    public ArcWindowSettings.Entry getEntry(BlockPos pos) {
        return entries.getOrDefault(pos.asLong(), ArcWindowSettings.Entry.DEFAULT);
    }

    public Map<Long, ArcWindowSettings.Entry> allEntries() {
        return entries;
    }

    public void putAll(Collection<BlockPos> positions, ArcWindowSettings.Entry entry) {
        boolean changed = false;
        for (BlockPos p : positions) {
            long key = p.asLong();
            if (entry.isDefault()) {
                if (entries.remove(key) != null) {
                    changed = true;
                }
            } else {
                ArcWindowSettings.Entry prev = entries.put(key, entry);
                if (!entry.equals(prev)) {
                    changed = true;
                }
            }
        }
        if (changed) {
            setDirty();
        }
    }

    public boolean removeEntry(BlockPos pos) {
        if (entries.remove(pos.asLong()) != null) {
            setDirty();
            return true;
        }
        return false;
    }
}
