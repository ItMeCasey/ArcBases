package com.itmecasey.arcbases.net;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowAccess;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.ModInfo;
import com.itmecasey.arcbases.block.ArcPlacementRotation;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: BarelyCorePayloads playToClient/playToServer requires CustomPacketPayload type on 1.21.1+
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Barely Core network synchronization for Arc forcefield window settings (MC 26.x).
 */
public final class ArcWindowNet {
    private static final int MAX_SYNC_BATCH = 512;
    private static final double MAX_EDIT_DIST_SQR = 100.0;
    private static final String[] DYE_NAMES = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    public record PackedEntry(long pos, byte style, byte opacityPct, byte access, boolean locked, boolean hasOwner, UUID owner) {
    }

    public record WindowSyncPayload(boolean fullClear, List<PackedEntry> entries, List<Long> removals)
            implements CustomPacketPayload { // core-bypass: BarelyCorePayloads payload record
        public static final Type<WindowSyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "window_sync"));

        public static final StreamCodec<RegistryFriendlyByteBuf, WindowSyncPayload> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    buf.writeBoolean(msg.fullClear);
                    int count = Math.min(MAX_SYNC_BATCH, msg.entries.size());
                    buf.writeVarInt(count);
                    for (int i = 0; i < count; i++) {
                        PackedEntry e = msg.entries.get(i);
                        buf.writeLong(e.pos);
                        buf.writeByte(e.style);
                        buf.writeByte(e.opacityPct);
                        buf.writeByte(e.access);
                        buf.writeBoolean(e.locked);
                        boolean hasOwner = e.hasOwner && e.owner != null;
                        buf.writeBoolean(hasOwner);
                        if (hasOwner) {
                            buf.writeUUID(e.owner);
                        }
                    }
                    int remCount = Math.min(MAX_SYNC_BATCH, msg.removals.size());
                    buf.writeVarInt(remCount);
                    for (int i = 0; i < remCount; i++) {
                        buf.writeLong(msg.removals.get(i));
                    }
                },
                buf -> {
                    boolean fullClear = buf.readBoolean();
                    int count = Math.max(0, Math.min(MAX_SYNC_BATCH, buf.readVarInt()));
                    List<PackedEntry> entries = new ArrayList<>(count);
                    for (int i = 0; i < count; i++) {
                        long pos = buf.readLong();
                        byte style = buf.readByte();
                        byte opacityPct = buf.readByte();
                        byte access = buf.readByte();
                        boolean locked = buf.readBoolean();
                        boolean hasOwner = buf.readBoolean();
                        UUID owner = hasOwner ? buf.readUUID() : null;
                        entries.add(new PackedEntry(pos, style, opacityPct, access, locked, hasOwner, owner));
                    }
                    int remCount = Math.max(0, Math.min(MAX_SYNC_BATCH, buf.readVarInt()));
                    List<Long> removals = new ArrayList<>(remCount);
                    for (int i = 0; i < remCount; i++) {
                        removals.add(buf.readLong());
                    }
                    return new WindowSyncPayload(fullClear, entries, removals);
                }
        );

        @Override
        // core-bypass: BarelyCorePayloads payload record
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WindowUpdatePayload(BlockPos pos, byte style, byte opacityPct, byte access, boolean locked, byte colorIndex)
            implements CustomPacketPayload { // core-bypass: BarelyCorePayloads payload record
        public static final Type<WindowUpdatePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "window_update"));

        public static final StreamCodec<RegistryFriendlyByteBuf, WindowUpdatePayload> CODEC = StreamCodec.of(
                (buf, msg) -> {
                    buf.writeBlockPos(msg.pos);
                    buf.writeByte(msg.style);
                    buf.writeByte(msg.opacityPct);
                    buf.writeByte(msg.access);
                    buf.writeBoolean(msg.locked);
                    buf.writeByte(msg.colorIndex);
                },
                buf -> new WindowUpdatePayload(
                        buf.readBlockPos(),
                        buf.readByte(),
                        buf.readByte(),
                        buf.readByte(),
                        buf.readBoolean(),
                        buf.readByte()
                )
        );

        @Override
        // core-bypass: BarelyCorePayloads payload record
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RotationSyncPayload(byte turns) implements CustomPacketPayload { // core-bypass: BarelyCorePayloads payload record
        public static final Type<RotationSyncPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "window_rotation"));

        public static final StreamCodec<RegistryFriendlyByteBuf, RotationSyncPayload> CODEC = StreamCodec.of(
                (buf, msg) -> buf.writeByte(msg.turns),
                buf -> new RotationSyncPayload(buf.readByte())
        );

        @Override
        // core-bypass: BarelyCorePayloads payload record
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private ArcWindowNet() {
    }

    public static void register() {
        BarelyCorePayloads.playToClient(WindowSyncPayload.TYPE, WindowSyncPayload.CODEC, (msg, player) -> {
            Map<Long, ArcWindowSettings.Entry> updates = new HashMap<>(msg.entries().size());
            for (PackedEntry pe : msg.entries()) {
                int pct = Math.max(5, Math.min(100, Byte.toUnsignedInt(pe.opacityPct())));
                updates.put(pe.pos(), new ArcWindowSettings.Entry(
                        ArcForcefieldStyle.fromOrdinal(pe.style()),
                        pct / 100.0F,
                        ArcWindowAccess.fromOrdinal(pe.access()),
                        pe.locked(),
                        pe.owner()
                ));
            }
            ArcWindowSettings.applyClientSync(msg.fullClear(), updates, msg.removals());
        });

        BarelyCorePayloads.playToServer(WindowUpdatePayload.TYPE, WindowUpdatePayload.CODEC, (msg, player) -> {
            if (player == null || !(player.level() instanceof ServerLevel sl)) {
                return;
            }
            BlockPos pos = msg.pos();
            if (player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_EDIT_DIST_SQR) {
                return;
            }
            int pct = Math.max(5, Math.min(100, Byte.toUnsignedInt(msg.opacityPct())));
            ArcGlowColor color = (msg.colorIndex() >= 0 && msg.colorIndex() < DYE_NAMES.length)
                    ? ArcGlowColor.fromDyeName(DYE_NAMES[msg.colorIndex()])
                    : null;
            boolean applied = ArcWindowSettings.applyServerConnected(
                    sl,
                    pos,
                    ArcForcefieldStyle.fromOrdinal(msg.style()),
                    pct / 100.0F,
                    ArcWindowAccess.fromOrdinal(msg.access()),
                    msg.locked(),
                    color,
                    player.getUUID(),
                    player.isCreative()
            );
            if (!applied && sl.isLoaded(pos)) {
                ArcWindowSettings.Entry auth = ArcWindowSavedData.get(sl).getEntry(pos);
                if (auth.isDefault()) {
                    BarelyCorePayloads.sendToPlayer(player,
                            new WindowSyncPayload(false, Collections.emptyList(), Collections.singletonList(pos.asLong())));
                } else {
                    BarelyCorePayloads.sendToPlayer(player,
                            new WindowSyncPayload(false, Collections.singletonList(pack(pos.asLong(), auth)), Collections.emptyList()));
                }
            }
        });

        BarelyCorePayloads.playToServer(RotationSyncPayload.TYPE, RotationSyncPayload.CODEC, (msg, player) -> {
            if (player != null) {
                ArcPlacementRotation.setServerTurns(player.getUUID(), Byte.toUnsignedInt(msg.turns()));
            }
        });

        ArcWindowSettings.setServerStore(new ArcWindowSettings.ServerStore() {
            @Override
            public ArcWindowSettings.Entry get(ServerLevel level, BlockPos pos) {
                return ArcWindowSavedData.get(level).getEntry(pos);
            }

            @Override
            public void putAll(ServerLevel level, Collection<BlockPos> positions, ArcWindowSettings.Entry entry) {
                ArcWindowSavedData data = ArcWindowSavedData.get(level);
                data.putAll(positions, entry);
                List<PackedEntry> packed = new ArrayList<>(positions.size());
                List<Long> removals = new ArrayList<>();
                if (entry.isDefault()) {
                    for (BlockPos p : positions) {
                        removals.add(p.asLong());
                    }
                } else {
                    for (BlockPos p : positions) {
                        packed.add(pack(p.asLong(), entry));
                    }
                }
                broadcastToDimension(level, false, packed, removals);
            }

            @Override
            public void remove(ServerLevel level, BlockPos pos) {
                ArcWindowSavedData data = ArcWindowSavedData.get(level);
                if (data.removeEntry(pos)) {
                    broadcastToDimension(level, false, Collections.emptyList(), Collections.singletonList(pos.asLong()));
                }
            }

            @Override
            public void syncDimensionToPlayer(ServerPlayer player) {
                if (!(player.level() instanceof ServerLevel sl)) {
                    return;
                }
                Map<Long, ArcWindowSettings.Entry> all = ArcWindowSavedData.get(sl).allEntries();
                if (all.isEmpty()) {
                    BarelyCorePayloads.sendToPlayer(player,
                            new WindowSyncPayload(true, Collections.emptyList(), Collections.emptyList()));
                    return;
                }
                List<PackedEntry> batch = new ArrayList<>(Math.min(MAX_SYNC_BATCH, all.size()));
                boolean first = true;
                for (Map.Entry<Long, ArcWindowSettings.Entry> e : all.entrySet()) {
                    batch.add(pack(e.getKey(), e.getValue()));
                    if (batch.size() >= MAX_SYNC_BATCH) {
                        BarelyCorePayloads.sendToPlayer(player,
                                new WindowSyncPayload(first, new ArrayList<>(batch), Collections.emptyList()));
                        batch.clear();
                        first = false;
                    }
                }
                if (!batch.isEmpty()) {
                    BarelyCorePayloads.sendToPlayer(player,
                            new WindowSyncPayload(first, batch, Collections.emptyList()));
                }
            }
        });

        ArcEffectsCompat.setWindowUpdateSender((pos, style, opacityPct, access, locked, colorIndex) ->
                BarelyCorePayloads.sendToServer(new WindowUpdatePayload(
                        pos,
                        (byte) style.ordinal(),
                        (byte) Math.max(5, Math.min(100, opacityPct)),
                        (byte) access.ordinal(),
                        locked,
                        (byte) colorIndex
                ))
        );
        ArcEffectsCompat.setRotationSyncSender(turns ->
                BarelyCorePayloads.sendToServer(new RotationSyncPayload((byte) (turns & 3)))
        );
    }

    public static void syncPlayer(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel sl)) {
            return;
        }
        Map<Long, ArcWindowSettings.Entry> all = ArcWindowSavedData.get(sl).allEntries();
        if (all.isEmpty()) {
            BarelyCorePayloads.sendToPlayer(player,
                    new WindowSyncPayload(true, Collections.emptyList(), Collections.emptyList()));
            return;
        }
        List<PackedEntry> batch = new ArrayList<>(Math.min(MAX_SYNC_BATCH, all.size()));
        boolean first = true;
        for (Map.Entry<Long, ArcWindowSettings.Entry> e : all.entrySet()) {
            batch.add(pack(e.getKey(), e.getValue()));
            if (batch.size() >= MAX_SYNC_BATCH) {
                BarelyCorePayloads.sendToPlayer(player,
                        new WindowSyncPayload(first, new ArrayList<>(batch), Collections.emptyList()));
                batch.clear();
                first = false;
            }
        }
        if (!batch.isEmpty()) {
            BarelyCorePayloads.sendToPlayer(player,
                    new WindowSyncPayload(first, batch, Collections.emptyList()));
        }
    }

    private static PackedEntry pack(long pos, ArcWindowSettings.Entry entry) {
        int pct = Math.max(5, Math.min(100, Math.round(entry.opacity() * 100.0F)));
        return new PackedEntry(
                pos,
                (byte) entry.style().ordinal(),
                (byte) pct,
                (byte) entry.access().ordinal(),
                entry.locked(),
                entry.owner() != null,
                entry.owner()
        );
    }

    private static void broadcastToDimension(ServerLevel level, boolean fullClear,
                                             List<PackedEntry> entries, List<Long> removals) {
        if (entries.isEmpty() && removals.isEmpty() && !fullClear) {
            return;
        }
        WindowSyncPayload payload = new WindowSyncPayload(fullClear, entries, removals);
        for (ServerPlayer p : level.players()) {
            BarelyCorePayloads.sendToPlayer(p, payload);
        }
    }
}
