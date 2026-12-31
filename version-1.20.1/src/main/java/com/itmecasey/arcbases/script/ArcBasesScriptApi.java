package com.itmecasey.arcbases.script;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowAccess;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.DoorMode;
import com.itmecasey.arcbases.Names;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Typed scripting API exposed to ModJS as the global {@code ArcBases} (and to KubeJS via {@code global.ArcBases}).
 */
public final class ArcBasesScriptApi {
    private static final Logger LOG = LoggerFactory.getLogger("arcbases");
    private static final Map<String, List<ListenerEntry>> LISTENERS = new ConcurrentHashMap<>();

    private record ListenerEntry(String scriptType, Consumer<Map<String, Object>> callback) {
    }

    public static final class DoorView {
        private final Level level;
        private final BlockPos pos;
        private final ArcDoorBlockEntity door;

        DoorView(Level level, BlockPos pos, ArcDoorBlockEntity door) {
            this.level = level;
            this.pos = pos;
            this.door = door;
        }

        public int x() { return pos.getX(); }
        public int y() { return pos.getY(); }
        public int z() { return pos.getZ(); }
        public boolean isOpen() { return door.isOpen(); }
        public boolean isPowered() { return door.isPowered(); }
        public int energy() { return door.battery().amount(); }
        public int capacity() { return door.battery().capacity(); }
        public String mode() { return door.mode().id(); }
        public String color() { return door.glowColor().id(); }

        public void toggle() {
            door.toggleManual(level, pos);
        }

        public void setMode(String modeId) {
            DoorMode target = DoorMode.fromId(modeId);
            int guard = 0;
            while (door.mode() != target && guard++ < 4) {
                door.cycleMode();
            }
        }

        public void setColor(String dyeName) {
            door.setGlowColor(ArcGlowColor.fromDyeName(dyeName));
        }
    }

    public static final class WindowView {
        private final ServerLevel level;
        private final BlockPos pos;

        WindowView(ServerLevel level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        private ArcWindowSettings.Entry entry() {
            return ArcWindowSettings.get(level, pos);
        }

        public int x() { return pos.getX(); }
        public int y() { return pos.getY(); }
        public int z() { return pos.getZ(); }
        public String style() { return entry().style().name(); }
        public float opacity() { return entry().opacity(); }
        public String access() { return entry().access().name(); }
        public boolean isLocked() { return entry().locked(); }

        public void configure(String style, float opacity, String access, boolean locked) {
            ArcWindowSettings.applyServerConnected(
                    level,
                    pos,
                    ArcForcefieldStyle.fromName(style),
                    opacity,
                    ArcWindowAccess.fromName(access),
                    locked,
                    null,
                    entry().owner(),
                    true
            );
        }

        public void setColor(String dyeName) {
            ArcWindowSettings.Entry cur = entry();
            ArcWindowSettings.applyServerConnected(
                    level,
                    pos,
                    cur.style(),
                    cur.opacity(),
                    cur.access(),
                    cur.locked(),
                    ArcGlowColor.fromDyeName(dyeName),
                    cur.owner(),
                    true
            );
        }
    }

    private final String scriptType;

    public ArcBasesScriptApi(String scriptType) {
        this.scriptType = scriptType == null ? "SERVER" : scriptType;
    }

    public List<String> blocks() {
        return Names.BLOCKS;
    }

    public List<String> colors() {
        return Arrays.stream(ArcGlowColor.values()).map(ArcGlowColor::id).toList();
    }

    public List<String> windowStyles() {
        return Arrays.stream(ArcForcefieldStyle.values()).map(Enum::name).toList();
    }

    public List<String> windowAccessModes() {
        return Arrays.stream(ArcWindowAccess.values()).map(Enum::name).toList();
    }

    public DoorView doorAt(Level level, int x, int y, int z) {
        if (level == null) {
            return null;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (level.getBlockEntity(pos) instanceof ArcDoorBlockEntity be) {
            return new DoorView(level, pos, be);
        }
        if (level.getBlockEntity(pos.below()) instanceof ArcDoorBlockEntity lower) {
            return new DoorView(level, pos.below(), lower);
        }
        return null;
    }

    public WindowView windowAt(Level level, int x, int y, int z) {
        if (!(level instanceof ServerLevel sl)) {
            return null;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!ArcWindowSettings.isWindowBlock(sl.getBlockState(pos))) {
            return null;
        }
        return new WindowView(sl, pos);
    }

    public boolean on(String eventName, Consumer<Map<String, Object>> callback) {
        if (eventName == null || callback == null) {
            return false;
        }
        if (!"windowConfigure".equals(eventName) && !"doorToggle".equals(eventName)) {
            LOG.warn("[Arc Bases] Unknown ModJS event '{}'", eventName);
            return false;
        }
        LISTENERS.computeIfAbsent(eventName, k -> new CopyOnWriteArrayList<>())
                .add(new ListenerEntry(scriptType, callback));
        return true;
    }

    public static void clearListeners(String scriptType) {
        if (scriptType == null) {
            return;
        }
        for (List<ListenerEntry> list : LISTENERS.values()) {
            list.removeIf(e -> scriptType.equals(e.scriptType()));
        }
    }

    public static void clearAllListeners() {
        LISTENERS.clear();
    }

    public static void fireWindowConfigure(ServerLevel level, BlockPos pos, ArcWindowSettings.Entry entry) {
        List<ListenerEntry> list = LISTENERS.get("windowConfigure");
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<String, Object> payload = Map.of(
                "x", pos.getX(),
                "y", pos.getY(),
                "z", pos.getZ(),
                "style", entry.style().name(),
                "opacity", entry.opacity(),
                "access", entry.access().name(),
                "locked", entry.locked()
        );
        for (ListenerEntry l : list) {
            try {
                l.callback().accept(payload);
            } catch (RuntimeException | LinkageError err) {
                LOG.warn("[Arc Bases] Script listener error in windowConfigure: {}", err.toString());
            }
        }
    }

    public static void fireDoorToggle(Level level, BlockPos pos, boolean open) {
        List<ListenerEntry> list = LISTENERS.get("doorToggle");
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<String, Object> payload = Map.of(
                "x", pos.getX(),
                "y", pos.getY(),
                "z", pos.getZ(),
                "open", open
        );
        for (ListenerEntry l : list) {
            try {
                l.callback().accept(payload);
            } catch (RuntimeException | LinkageError err) {
                LOG.warn("[Arc Bases] Script listener error in doorToggle: {}", err.toString());
            }
        }
    }
}
