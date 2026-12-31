package com.itmecasey.arcbases;

import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.arcbases.script.ArcBasesScriptApi;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server-authoritative per-window forcefield style, opacity, security access, lock state, and owner,
 * backed by per-dimension {@code SavedData} on the server and synced to clients via Barely Core payloads.
 * Color is always stored on {@code BlockState.COLOR} (never shadowed by a client-only override).
 */
public final class ArcWindowSettings {
    public static final ArcForcefieldStyle DEFAULT_STYLE = ArcForcefieldStyle.AURORA_VEIL;
    public static final float DEFAULT_OPACITY = 0.22F;
    public static final float MIN_OPACITY = 0.05F;
    public static final float MAX_OPACITY = 1.00F;
    public static final ArcWindowAccess DEFAULT_ACCESS = ArcWindowAccess.NOBODY;
    public static final int MAX_CONNECTED = 192;

    public record Entry(ArcForcefieldStyle style, float opacity, ArcWindowAccess access,
                        boolean locked, UUID owner) {
        public static final Entry DEFAULT = new Entry(DEFAULT_STYLE, DEFAULT_OPACITY, DEFAULT_ACCESS, false, null);

        public boolean isDefault() {
            return style == DEFAULT_STYLE
                    && Math.abs(opacity - DEFAULT_OPACITY) < 0.001F
                    && access == DEFAULT_ACCESS
                    && !locked
                    && owner == null;
        }
    }

    public interface ServerStore {
        Entry get(ServerLevel level, BlockPos pos);
        void putAll(ServerLevel level, Collection<BlockPos> positions, Entry entry);
        void remove(ServerLevel level, BlockPos pos);
        void syncDimensionToPlayer(ServerPlayer player);
    }

    private static final Map<Long, Entry> CLIENT_CACHE = new ConcurrentHashMap<>();
    private static volatile ServerStore serverStore;

    private static final Direction[] ALL_DIRS = Direction.values();
    private static final Direction[] DIRS_X_PLANE = {Direction.UP, Direction.DOWN, Direction.WEST, Direction.EAST};
    private static final Direction[] DIRS_Z_PLANE = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH};
    private static final Direction[] DIRS_Y_PLANE = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

    private ArcWindowSettings() {
    }

    public static void setServerStore(ServerStore store) {
        serverStore = store;
    }

    public static Entry get(BlockGetter level, BlockPos pos) {
        if (pos == null) {
            return Entry.DEFAULT;
        }
        if (level instanceof ServerLevel sl) {
            ServerStore store = serverStore;
            if (store != null) {
                return store.get(sl, pos);
            }
        }
        return getClient(pos);
    }

    public static Entry getClient(BlockPos pos) {
        if (pos == null) {
            return Entry.DEFAULT;
        }
        return CLIENT_CACHE.getOrDefault(pos.asLong(), Entry.DEFAULT);
    }

    public static boolean isLocked(BlockGetter level, BlockPos pos) {
        return get(level, pos).locked();
    }

    public static boolean canEdit(BlockGetter level, BlockPos pos, Player player) {
        if (player == null) {
            return false;
        }
        if (player.isCreative()) {
            return true;
        }
        Entry existing = get(level, pos);
        if (existing.owner() != null) {
            return existing.owner().equals(player.getUUID());
        }
        return !existing.locked();
    }

    public static void clearClient() {
        CLIENT_CACHE.clear();
    }

    public static void applyClientSync(boolean fullClear, Map<Long, Entry> updates, Collection<Long> removals) {
        if (fullClear) {
            Set<Long> prevKeys = new HashSet<>(CLIENT_CACHE.keySet());
            CLIENT_CACHE.clear();
            for (Long oldKey : prevKeys) {
                ArcEffectsCompat.markForcefieldDirty(BlockPos.of(oldKey));
            }
        }
        if (removals != null) {
            for (Long key : removals) {
                CLIENT_CACHE.remove(key);
                ArcEffectsCompat.markForcefieldDirty(BlockPos.of(key));
            }
        }
        if (updates != null && !updates.isEmpty()) {
            for (Map.Entry<Long, Entry> e : updates.entrySet()) {
                CLIENT_CACHE.put(e.getKey(), e.getValue());
            }
            if (fullClear) {
                for (Long key : updates.keySet()) {
                    ArcEffectsCompat.markForcefieldDirty(BlockPos.of(key));
                }
            } else {
                for (Long key : updates.keySet()) {
                    ArcEffectsCompat.notifyForcefieldSettings(BlockPos.of(key));
                }
            }
        }
    }

    public static float clampOpacity(float v) {
        return Math.max(MIN_OPACITY, Math.min(MAX_OPACITY, v));
    }

    public static boolean isWindowBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof ArcRibbonGlassBlock || b instanceof ArcRibbonPaneBlock;
    }

    public static Direction[] dirsFor(BlockState state) {
        if (state.getBlock() instanceof ArcRibbonPaneBlock) {
            return switch (state.getValue(ArcRibbonPaneBlock.AXIS)) {
                case X -> DIRS_X_PLANE;
                case Z -> DIRS_Z_PLANE;
                case Y -> DIRS_Y_PLANE;
            };
        }
        return ALL_DIRS;
    }

    public static boolean sameWindow(BlockState base, BlockState candidate) {
        if (!candidate.is(base.getBlock())) {
            return false;
        }
        if (base.getBlock() instanceof ArcRibbonPaneBlock) {
            return candidate.getValue(ArcRibbonPaneBlock.AXIS) == base.getValue(ArcRibbonPaneBlock.AXIS);
        }
        return true;
    }

    /** Plane-constrained flood-fill returning all connected window positions around {@code start}. */
    public static Set<BlockPos> collectConnected(Level level, BlockPos start) {
        if (level == null || start == null) {
            return Collections.emptySet();
        }
        BlockState startState = level.getBlockState(start);
        if (!isWindowBlock(startState)) {
            return Collections.emptySet();
        }
        Direction[] dirs = dirsFor(startState);
        Set<BlockPos> visited = new LinkedHashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos root = start.immutable();
        queue.add(root);
        visited.add(root);
        while (!queue.isEmpty() && visited.size() < MAX_CONNECTED) {
            BlockPos cur = queue.poll();
            for (Direction d : dirs) {
                BlockPos next = cur.relative(d).immutable();
                if (!visited.contains(next) && level.isLoaded(next)
                        && sameWindow(startState, level.getBlockState(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    /** Records placer UUID and inherits style/opacity/access/locked from an adjacent plane-matching window. */
    public static void onBlockPlaced(Level level, BlockPos pos, UUID placer) {
        if (level == null || pos == null) {
            return;
        }
        BlockState self = level.getBlockState(pos);
        if (!isWindowBlock(self)) {
            return;
        }
        if (level instanceof ServerLevel sl) {
            ServerStore store = serverStore;
            if (store != null) {
                Entry base = Entry.DEFAULT;
                for (Direction d : dirsFor(self)) {
                    BlockPos n = pos.relative(d);
                    if (sameWindow(self, sl.getBlockState(n))) {
                        Entry ne = store.get(sl, n);
                        if (!ne.isDefault()) {
                            base = ne;
                            break;
                        }
                    }
                }
                UUID owner = base.owner() != null ? base.owner() : placer;
                Entry created = new Entry(base.style(), base.opacity(), base.access(), base.locked(), owner);
                store.putAll(sl, Collections.singletonList(pos.immutable()), created);
            }
        } else {
            ArcEffectsCompat.markForcefieldDirty(pos);
        }
    }

    public static void onBlockBroken(Level level, BlockPos pos) {
        if (level instanceof ServerLevel sl && pos != null) {
            ServerStore store = serverStore;
            if (store != null) {
                store.remove(sl, pos);
            }
        } else if (level != null && level.isClientSide() && pos != null) {
            CLIENT_CACHE.remove(pos.asLong());
            ArcEffectsCompat.markForcefieldDirty(pos);
        }
    }

    /** Server-side application of style, opacity, access, lock, and optional BlockState color across a connected window. */
    public static boolean applyServerConnected(ServerLevel level, BlockPos start,
                                               ArcForcefieldStyle style, float opacity,
                                               ArcWindowAccess access, boolean locked,
                                               ArcGlowColor newColor, UUID actor, boolean isCreative) {
        if (level == null || start == null || !level.isLoaded(start)) {
            return false;
        }
        BlockState startState = level.getBlockState(start);
        if (!isWindowBlock(startState)) {
            return false;
        }
        ServerStore store = serverStore;
        if (store == null) {
            return false;
        }
        Entry existing = store.get(level, start);
        if (!isCreative && ((existing.owner() != null && !existing.owner().equals(actor))
                || (existing.owner() == null && existing.locked()))) {
            return false;
        }
        UUID owner = existing.owner() != null ? existing.owner() : actor;
        Entry updated = new Entry(style, clampOpacity(opacity), access, locked, owner);
        Set<BlockPos> connected = collectConnected(level, start);
        if (connected.isEmpty()) {
            return false;
        }
        if (newColor != null) {
            for (BlockPos cur : connected) {
                BlockState cs = level.getBlockState(cur);
                if (cs.getBlock() instanceof ArcRibbonGlassBlock && cs.getValue(ArcRibbonGlassBlock.COLOR) != newColor) {
                    level.setBlock(cur, cs.setValue(ArcRibbonGlassBlock.COLOR, newColor), Block.UPDATE_ALL);
                } else if (cs.getBlock() instanceof ArcRibbonPaneBlock && cs.getValue(ArcRibbonPaneBlock.COLOR) != newColor) {
                    level.setBlock(cur, cs.setValue(ArcRibbonPaneBlock.COLOR, newColor), Block.UPDATE_ALL);
                }
            }
        }
        store.putAll(level, connected, updated);
        ArcBasesScriptApi.fireWindowConfigure(level, start, updated);
        return true;
    }

    /** Optimistic client-side preview while dragging GUI controls; authoritative state arrives from server sync. */
    public static void previewClientConnected(Level level, BlockPos start,
                                              ArcForcefieldStyle style, float opacity,
                                              ArcWindowAccess access, boolean locked, UUID fallbackOwner) {
        if (level == null || start == null) {
            return;
        }
        Entry existing = getClient(start);
        UUID owner = existing.owner() != null ? existing.owner() : fallbackOwner;
        Entry updated = new Entry(style, clampOpacity(opacity), access, locked, owner);
        Set<BlockPos> connected = collectConnected(level, start);
        for (BlockPos p : connected) {
            CLIENT_CACHE.put(p.asLong(), updated);
        }
        ArcEffectsCompat.notifyForcefieldSettings(start);
    }
}
