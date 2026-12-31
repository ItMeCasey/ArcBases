package com.itmecasey.arcbases.client;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Clean, zero-thrash client reflection bridge for Arc Effects {@code ForcefieldApi} (2026.12.7+).
 */
public final class ArcForcefieldClient {
    private static final Logger LOG = LoggerFactory.getLogger("arcbases");
    private static final Handles HANDLES = detect();
    private static final Direction[] ALL_DIRS = Direction.values();
    private static final Direction[] DIRS_X_PLANE = {Direction.UP, Direction.DOWN, Direction.WEST, Direction.EAST};
    private static final Direction[] DIRS_Z_PLANE = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH};
    private static final Direction[] DIRS_Y_PLANE = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
    private static final int MAX_COMPONENT_CELLS = 192;

    private static final Set<BlockPos> ALL_TRACKED = new HashSet<>();
    private static final Set<BlockPos> DIRTY = new HashSet<>();
    private static final Set<Long> SCANNED_CHUNKS = new HashSet<>();
    private static final Map<BlockPos, UUID> POS_TO_ID = new HashMap<>();
    private static final Map<UUID, Set<BlockPos>> ID_TO_CELLS = new HashMap<>();
    private static final Map<UUID, ComponentMeta> ID_TO_META = new HashMap<>();
    private static final int CHUNK_SCAN_RADIUS = 4;

    private record ComponentMeta(Object orientation, ArcGlowColor color, ArcWindowSettings.Entry settings) {
    }

    private static ClientLevel lastLevel;
    private static int ticksInLevel;

    private record Handles(
            Method show,
            Method update,
            Method remove,
            Method clear,
            Method count,
            Method preset,
            Method color,
            Method secondaryColor,
            Method edgeColor,
            Method opacity,
            Method intensity,
            Method thickness,
            Constructor<?> cellCtor,
            Map<ArcForcefieldStyle, Object> styles,
            Object orientNS,
            Object orientEW,
            Object orientHZ,
            Object orientVolume
    ) {
    }

    private ArcForcefieldClient() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Handles detect() {
        try {
            ClassLoader cl = ArcForcefieldClient.class.getClassLoader();
            Class<?> api = Class.forName("com.itmecasey.arceffects.api.client.ForcefieldApi", false, cl);
            Class<?> shader = Class.forName("com.itmecasey.arceffects.client.ForcefieldShader", false, cl);
            Class<?> cfg = Class.forName("com.itmecasey.arceffects.core.ForcefieldConfig", false, cl);
            Class<?> styleCls = Class.forName("com.itmecasey.arceffects.core.ForcefieldConfig$Style", false, cl);
            Class<?> cellCls = Class.forName("com.itmecasey.arceffects.core.ForcefieldMesh$Cell", false, cl);
            Class<?> orientCls = Class.forName("com.itmecasey.arceffects.core.ForcefieldMesh$Orientation", false, cl);

            Map<ArcForcefieldStyle, Object> styleMap = new EnumMap<>(ArcForcefieldStyle.class);
            for (ArcForcefieldStyle s : ArcForcefieldStyle.values()) {
                styleMap.put(s, Enum.valueOf((Class<Enum>) styleCls, s.enumName()));
            }
            Handles h = new Handles(
                    api.getMethod("show", UUID.class, Collection.class, orientCls, cfg),
                    api.getMethod("update", UUID.class, cfg),
                    api.getMethod("remove", UUID.class),
                    api.getMethod("clear"),
                    shader.getMethod("count"),
                    cfg.getMethod("preset", styleCls),
                    cfg.getMethod("color", int.class),
                    cfg.getMethod("secondaryColor", int.class),
                    cfg.getMethod("edgeColor", int.class),
                    cfg.getMethod("opacity", float.class),
                    cfg.getMethod("intensity", float.class),
                    cfg.getMethod("thickness", float.class),
                    cellCls.getConstructor(int.class, int.class, int.class),
                    styleMap,
                    Enum.valueOf((Class<Enum>) orientCls, "NORTH_SOUTH"),
                    Enum.valueOf((Class<Enum>) orientCls, "EAST_WEST"),
                    Enum.valueOf((Class<Enum>) orientCls, "HORIZONTAL"),
                    Enum.valueOf((Class<Enum>) orientCls, "VOLUME")
            );
            LOG.info("[Arc Bases] Arc Effects ForcefieldApi detected — seamless forcefield windows enabled!");
            return h;
        } catch (Throwable t) {
            LOG.info("[Arc Bases] Arc Effects ForcefieldApi not available ({}) — using built-in model.",
                    t.getClass().getSimpleName());
            return null;
        }
    }

    public static boolean isPresent() {
        return HANDLES != null;
    }

    public static void markDirty(BlockPos pos) {
        if (HANDLES == null || pos == null) {
            return;
        }
        BlockPos imm = pos.immutable();
        DIRTY.add(imm);
        for (Direction d : ALL_DIRS) {
            DIRTY.add(imm.relative(d));
        }
    }

    public static void markSettingsUpdated(BlockPos pos) {
        if (HANDLES == null || pos == null) {
            return;
        }
        UUID id = POS_TO_ID.get(pos.immutable());
        if (id == null) {
            markDirty(pos);
            return;
        }
        ComponentMeta meta = ID_TO_META.get(id);
        Set<BlockPos> cells = ID_TO_CELLS.get(id);
        if (meta == null || cells == null || cells.isEmpty()) {
            markDirty(pos);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        ArcWindowSettings.Entry settings = ArcWindowSettings.getClient(pos);
        ArcGlowColor color = getBlockColor(level.getBlockState(pos));
        try {
            Object cfg = buildConfig(color, settings);
            HANDLES.update.invoke(null, id, cfg);
            ID_TO_META.put(id, new ComponentMeta(meta.orientation(), color, settings));
        } catch (Throwable t) {
            markDirty(pos);
        }
    }

    public static void clear() {
        DIRTY.clear();
        ALL_TRACKED.clear();
        SCANNED_CHUNKS.clear();
        POS_TO_ID.clear();
        ID_TO_CELLS.clear();
        ID_TO_META.clear();
        lastLevel = null;
        ticksInLevel = 0;
        if (HANDLES != null) {
            try {
                HANDLES.clear.invoke(null);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void onClientTick() {
        if (HANDLES == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            if (lastLevel != null) {
                clear();
            }
            return;
        }
        if (level != lastLevel) {
            clear();
            lastLevel = level;
            ticksInLevel = 0;
        }
        ticksInLevel++;
        if (ticksInLevel == 5 || (ticksInLevel % 20) == 0) {
            scanLoadedChunksAround(level, mc.player.getBlockX() >> 4, mc.player.getBlockZ() >> 4);
        }
        if (!ID_TO_CELLS.isEmpty() && queryCount() == 0) {
            repushAll();
        }
        if ((ticksInLevel % 20) == 0 && !ALL_TRACKED.isEmpty()) {
            Iterator<BlockPos> it = ALL_TRACKED.iterator();
            while (it.hasNext()) {
                BlockPos p = it.next();
                if (!level.isLoaded(p)) {
                    it.remove();
                    UUID staleId = POS_TO_ID.get(p);
                    if (staleId != null) {
                        evictComponent(staleId);
                    }
                } else if (!isForcefieldBlock(level.getBlockState(p))) {
                    DIRTY.add(p);
                }
            }
        }
        if (DIRTY.isEmpty()) {
            return;
        }
        rebuildDirty(level);
    }

    private static void evictComponent(UUID id) {
        Set<BlockPos> oldCells = ID_TO_CELLS.remove(id);
        ID_TO_META.remove(id);
        if (oldCells != null) {
            for (BlockPos c : oldCells) {
                if (id.equals(POS_TO_ID.get(c))) {
                    POS_TO_ID.remove(c);
                }
                ALL_TRACKED.remove(c);
            }
        }
        try {
            HANDLES.remove.invoke(null, id);
        } catch (Throwable ignored) {
        }
    }

    private static void scanLoadedChunksAround(ClientLevel level, int centerCx, int centerCz) {
        Iterator<Long> cit = SCANNED_CHUNKS.iterator();
        while (cit.hasNext()) {
            long key = cit.next();
            int cx = (int) (key >> 32);
            int cz = (int) key;
            if (level.getChunkSource().getChunkNow(cx, cz) == null) {
                cit.remove();
            }
        }
        int newlyFound = 0;
        for (int dx = -CHUNK_SCAN_RADIUS; dx <= CHUNK_SCAN_RADIUS; dx++) {
            for (int dz = -CHUNK_SCAN_RADIUS; dz <= CHUNK_SCAN_RADIUS; dz++) {
                int cx = centerCx + dx;
                int cz = centerCz + dz;
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
                if (!SCANNED_CHUNKS.add(key)) {
                    continue;
                }
                int baseX = cx << 4;
                int baseZ = cz << 4;
                int minY = level.getMinBuildHeight();
                LevelChunkSection[] sections = chunk.getSections();
                for (int s = 0; s < sections.length; s++) {
                    LevelChunkSection section = sections[s];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }
                    int baseY = minY + (s << 4);
                    for (int ly = 0; ly < 16; ly++) {
                        for (int lz = 0; lz < 16; lz++) {
                            for (int lx = 0; lx < 16; lx++) {
                                if (isForcefieldBlock(section.getBlockState(lx, ly, lz))) {
                                    BlockPos imm = new BlockPos(baseX + lx, baseY + ly, baseZ + lz);
                                    if (ALL_TRACKED.add(imm)) {
                                        DIRTY.add(imm);
                                        newlyFound++;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (newlyFound > 0) {
            LOG.debug("[Arc Bases] Forcefield chunk scan (tick {}) found {} new window blocks (total={})",
                    ticksInLevel, newlyFound, ALL_TRACKED.size());
        }
    }

    private static void repushAll() {
        int pushed = 0;
        for (Map.Entry<UUID, Set<BlockPos>> e : ID_TO_CELLS.entrySet()) {
            ComponentMeta meta = ID_TO_META.get(e.getKey());
            if (meta != null && pushComponent(e.getKey(), e.getValue(), meta.orientation(), meta.color(), meta.settings())) {
                pushed++;
            }
        }
        if (pushed > 0) {
            LOG.debug("[Arc Bases] Re-pushed {} forcefield component(s) after level init clear", pushed);
        }
    }

    private static void rebuildDirty(ClientLevel level) {
        Set<BlockPos> seeds = new HashSet<>(DIRTY);
        DIRTY.clear();

        for (BlockPos p : seeds) {
            if (level.isLoaded(p)) {
                if (isForcefieldBlock(level.getBlockState(p))) {
                    ALL_TRACKED.add(p.immutable());
                } else {
                    ALL_TRACKED.remove(p);
                }
            }
        }

        Set<UUID> affectedIds = new HashSet<>();
        for (BlockPos p : seeds) {
            UUID id = POS_TO_ID.get(p);
            if (id != null) {
                affectedIds.add(id);
            }
        }
        for (UUID id : affectedIds) {
            Set<BlockPos> oldCells = ID_TO_CELLS.remove(id);
            ID_TO_META.remove(id);
            if (oldCells != null) {
                seeds.addAll(oldCells);
                for (BlockPos c : oldCells) {
                    if (id.equals(POS_TO_ID.get(c))) {
                        POS_TO_ID.remove(c);
                    }
                }
            }
            try {
                HANDLES.remove.invoke(null, id);
            } catch (Throwable ignored) {
            }
        }

        Set<BlockPos> visited = new HashSet<>();
        int pushed = 0;
        for (BlockPos seed : seeds) {
            if (visited.contains(seed) || POS_TO_ID.containsKey(seed) || !level.isLoaded(seed)) {
                continue;
            }
            BlockState st = level.getBlockState(seed);
            if (!isForcefieldBlock(st)) {
                continue;
            }
            Block targetBlock = st.getBlock();
            boolean isPane = targetBlock instanceof ArcRibbonPaneBlock;
            Direction.Axis paneAxis = isPane ? st.getValue(ArcRibbonPaneBlock.AXIS) : null;
            ArcGlowColor targetColor = getBlockColor(st);

            Set<BlockPos> component = floodFill(level, seed, targetBlock, paneAxis, targetColor, visited);
            if (component.isEmpty()) {
                continue;
            }

            for (BlockPos c : component) {
                UUID existing = POS_TO_ID.get(c);
                if (existing != null) {
                    Set<BlockPos> stale = ID_TO_CELLS.remove(existing);
                    ID_TO_META.remove(existing);
                    if (stale != null) {
                        for (BlockPos sc : stale) {
                            if (existing.equals(POS_TO_ID.get(sc))) {
                                POS_TO_ID.remove(sc);
                            }
                        }
                    }
                    try {
                        HANDLES.remove.invoke(null, existing);
                    } catch (Throwable ignored) {
                    }
                }
            }

            Object orient = isPane
                    ? switch (paneAxis) {
                        case X -> HANDLES.orientNS;
                        case Z -> HANDLES.orientEW;
                        case Y -> HANDLES.orientHZ;
                    }
                    : HANDLES.orientVolume;
            ArcWindowSettings.Entry winSettings = pickSettings(component);
            UUID compId = UUID.randomUUID();
            if (pushComponent(compId, component, orient, targetColor, winSettings)) {
                ID_TO_CELLS.put(compId, component);
                ID_TO_META.put(compId, new ComponentMeta(orient, targetColor, winSettings));
                for (BlockPos c : component) {
                    POS_TO_ID.put(c, compId);
                }
                pushed++;
            }
        }
        if (pushed > 0 || !affectedIds.isEmpty()) {
            LOG.debug("[Arc Bases] Updated {} component(s), removed {} old (total active={})",
                    pushed, affectedIds.size(), ID_TO_CELLS.size());
        }
    }

    private static ArcWindowSettings.Entry pickSettings(Set<BlockPos> cells) {
        BlockPos best = null;
        for (BlockPos p : cells) {
            if (best == null || p.compareTo(best) < 0) {
                best = p;
            }
        }
        return best != null ? ArcWindowSettings.getClient(best) : ArcWindowSettings.Entry.DEFAULT;
    }

    private static Set<BlockPos> floodFill(ClientLevel level, BlockPos seed,
                                           Block targetBlock, Direction.Axis paneAxis,
                                           ArcGlowColor targetColor, Set<BlockPos> visited) {
        Direction[] dirs = paneAxis == null
                ? ALL_DIRS
                : switch (paneAxis) {
                    case X -> DIRS_X_PLANE;
                    case Z -> DIRS_Z_PLANE;
                    case Y -> DIRS_Y_PLANE;
                };
        Set<BlockPos> result = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(seed);
        visited.add(seed);
        while (!queue.isEmpty() && result.size() < MAX_COMPONENT_CELLS) {
            BlockPos cur = queue.poll();
            result.add(cur);
            for (Direction d : dirs) {
                BlockPos next = cur.relative(d);
                if (visited.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                BlockState ns = level.getBlockState(next);
                if (ns.getBlock() == targetBlock
                        && (paneAxis == null || ns.getValue(ArcRibbonPaneBlock.AXIS) == paneAxis)
                        && getBlockColor(ns) == targetColor) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return result;
    }

    private static Object buildConfig(ArcGlowColor glow, ArcWindowSettings.Entry settings) throws Exception {
        Object styleEnum = HANDLES.styles.getOrDefault(
                settings.style(), HANDLES.styles.get(ArcForcefieldStyle.AURORA_VEIL));
        Object cfg = HANDLES.preset.invoke(null, styleEnum);
        cfg = HANDLES.color.invoke(cfg, glow.baseRgb());
        cfg = HANDLES.secondaryColor.invoke(cfg, glow.highlightRgb());
        cfg = HANDLES.edgeColor.invoke(cfg, glow.highlightRgb());
        cfg = HANDLES.opacity.invoke(cfg, ArcWindowSettings.clampOpacity(settings.opacity()));
        cfg = HANDLES.intensity.invoke(cfg, 1.0F + settings.opacity() * 0.65F);
        return cfg;
    }

    private static boolean pushComponent(UUID id, Set<BlockPos> positions,
                                         Object orientation, ArcGlowColor glow,
                                         ArcWindowSettings.Entry settings) {
        try {
            List<Object> cells = new ArrayList<>(positions.size());
            for (BlockPos p : positions) {
                cells.add(HANDLES.cellCtor.newInstance(p.getX(), p.getY(), p.getZ()));
            }
            Object cfg = buildConfig(glow, settings);
            HANDLES.show.invoke(null, id, cells, orientation, cfg);
            return true;
        } catch (Throwable t) {
            LOG.warn("[Arc Bases] Failed to push Arc Effects forcefield: {}", t.toString());
            return false;
        }
    }

    private static int queryCount() {
        try {
            return (int) HANDLES.count.invoke(null);
        } catch (Throwable t) {
            return -1;
        }
    }

    private static boolean isForcefieldBlock(BlockState state) {
        Block b = state.getBlock();
        return b instanceof ArcRibbonGlassBlock || b instanceof ArcRibbonPaneBlock;
    }

    private static ArcGlowColor getBlockColor(BlockState state) {
        if (state.getBlock() instanceof ArcRibbonGlassBlock) {
            return state.getValue(ArcRibbonGlassBlock.COLOR);
        }
        if (state.getBlock() instanceof ArcRibbonPaneBlock) {
            return state.getValue(ArcRibbonPaneBlock.COLOR);
        }
        return ArcGlowColor.CYAN;
    }
}
