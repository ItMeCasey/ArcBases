package com.itmecasey.arcbases.net;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcWindowAccess;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.ModInfo;
import net.minecraft.resources.Identifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Per-dimension persistent storage for Arc forcefield window settings (MC 26.x).
 */
public final class ArcWindowSavedData extends SavedData {
    public record StoredRecord(long pos, String style, float opacity, String access, boolean locked, String owner) {
        public static final Codec<StoredRecord> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.LONG.fieldOf("pos").forGetter(StoredRecord::pos),
                Codec.STRING.optionalFieldOf("style", ArcWindowSettings.DEFAULT_STYLE.name()).forGetter(StoredRecord::style),
                Codec.FLOAT.optionalFieldOf("opacity", ArcWindowSettings.DEFAULT_OPACITY).forGetter(StoredRecord::opacity),
                Codec.STRING.optionalFieldOf("access", ArcWindowSettings.DEFAULT_ACCESS.name()).forGetter(StoredRecord::access),
                Codec.BOOL.optionalFieldOf("locked", false).forGetter(StoredRecord::locked),
                Codec.STRING.optionalFieldOf("owner", "").forGetter(StoredRecord::owner)
        ).apply(inst, StoredRecord::new));
    }

    public static final Codec<ArcWindowSavedData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            StoredRecord.CODEC.listOf().optionalFieldOf("windows", List.of()).forGetter(ArcWindowSavedData::toRecords)
    ).apply(inst, ArcWindowSavedData::fromRecords));

    public static final SavedDataType<ArcWindowSavedData> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(ModInfo.ID, "windows"),
                    ArcWindowSavedData::new,
                    CODEC,
                    DataFixTypes.SAVED_DATA_COMMAND_STORAGE
            );

    private final Map<Long, ArcWindowSettings.Entry> entries = new HashMap<>();

    public ArcWindowSavedData() {
    }

    private static ArcWindowSavedData fromRecords(List<StoredRecord> records) {
        ArcWindowSavedData data = new ArcWindowSavedData();
        for (StoredRecord r : records) {
            UUID owner = null;
            if (r.owner() != null && !r.owner().isEmpty()) {
                try {
                    owner = UUID.fromString(r.owner());
                } catch (IllegalArgumentException ignored) {
                }
            }
            ArcWindowSettings.Entry e = new ArcWindowSettings.Entry(
                    ArcForcefieldStyle.fromName(r.style()),
                    ArcWindowSettings.clampOpacity(r.opacity()),
                    ArcWindowAccess.fromName(r.access()),
                    r.locked(),
                    owner
            );
            if (!e.isDefault()) {
                data.entries.put(r.pos(), e);
            }
        }
        return data;
    }

    private List<StoredRecord> toRecords() {
        List<StoredRecord> out = new ArrayList<>(entries.size());
        for (Map.Entry<Long, ArcWindowSettings.Entry> e : entries.entrySet()) {
            ArcWindowSettings.Entry val = e.getValue();
            if (!val.isDefault()) {
                out.add(new StoredRecord(
                        e.getKey(),
                        val.style().name(),
                        val.opacity(),
                        val.access().name(),
                        val.locked(),
                        val.owner() != null ? val.owner().toString() : ""
                ));
            }
        }
        return out;
    }

    public static ArcWindowSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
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
