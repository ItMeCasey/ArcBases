package com.itmecasey.arcbases.compat;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcWindowAccess;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional integration bridge for Arc Effects.
 * Uses pure reflection so Arc Bases has zero hard dependency on Arc Effects.
 */
public final class ArcEffectsCompat {
    private static final Logger LOG = LoggerFactory.getLogger("arcbases");
    private static final Handles HANDLES = detect();
    private static final int MAX_SPAN = 32;
    private static volatile boolean forcefieldActive;
    private static volatile Consumer<BlockPos> forcefieldDirtyHook;
    private static volatile Consumer<BlockPos> forcefieldSettingsHook;
    private static volatile Consumer<BlockPos> windowConfigOpener;
    private static volatile WindowUpdateSender windowUpdateSender;
    private static volatile IntConsumer rotationSyncSender;

    @FunctionalInterface
    public interface WindowUpdateSender {
        void send(BlockPos pos, ArcForcefieldStyle style, int opacityPct,
                  ArcWindowAccess access, boolean locked, int colorIndex);
    }

    public static void setForcefieldClientBridge(boolean active, Consumer<BlockPos> dirtyHook,
                                                 Consumer<BlockPos> settingsHook) {
        forcefieldActive = active;
        forcefieldDirtyHook = dirtyHook;
        forcefieldSettingsHook = settingsHook;
    }

    public static void notifyForcefieldSettings(BlockPos pos) {
        Consumer<BlockPos> hook = forcefieldSettingsHook;
        if (hook != null && pos != null) {
            hook.accept(pos);
        }
    }

    public static void setWindowConfigOpener(Consumer<BlockPos> opener) {
        windowConfigOpener = opener;
    }

    public static void openWindowConfig(BlockPos pos) {
        Consumer<BlockPos> opener = windowConfigOpener;
        if (opener != null && pos != null) {
            opener.accept(pos);
        }
    }

    public static void setWindowUpdateSender(WindowUpdateSender sender) {
        windowUpdateSender = sender;
    }

    public static void sendWindowUpdate(BlockPos pos, ArcForcefieldStyle style, int opacityPct,
                                        ArcWindowAccess access, boolean locked, int colorIndex) {
        WindowUpdateSender sender = windowUpdateSender;
        if (sender != null && pos != null) {
            sender.send(pos, style, opacityPct, access, locked, colorIndex);
        }
    }

    public static void setRotationSyncSender(IntConsumer sender) {
        rotationSyncSender = sender;
    }

    public static void sendRotationSync(int turns) {
        IntConsumer sender = rotationSyncSender;
        if (sender != null) {
            sender.accept(turns);
        }
    }

    public static boolean isForcefieldActive() {
        return forcefieldActive;
    }

    public static void markForcefieldDirty(BlockPos pos) {
        Consumer<BlockPos> hook = forcefieldDirtyHook;
        if (hook != null && pos != null) {
            hook.accept(pos);
        }
    }

    private record Handles(
            Method preset,
            Method beam,
            Method anchorAt,
            Method color,
            Method width,
            Method intensity,
            Method speed,
            Method life,
            Method silent,
            Method from,
            Method to,
            Method play
    ) {
    }

    private ArcEffectsCompat() {
    }

    private static Handles detect() {
        try {
            ClassLoader cl = ArcEffectsCompat.class.getClassLoader();
            Class<?> api = Class.forName("com.itmecasey.arceffects.api.ArcEffects", false, cl);
            Class<?> builder = Class.forName("com.itmecasey.arceffects.api.ArcEffects$Builder", false, cl);
            Class<?> anchor = Class.forName("com.itmecasey.arceffects.api.Anchor", false, cl);
            Handles h = new Handles(
                    api.getMethod("preset", String.class),
                    api.getMethod("beam", String.class, String.class),
                    anchor.getMethod("at", Vec3.class),
                    builder.getMethod("color", int.class),
                    builder.getMethod("width", float.class),
                    builder.getMethod("intensity", float.class),
                    builder.getMethod("speed", float.class),
                    builder.getMethod("life", int.class),
                    builder.getMethod("silent"),
                    builder.getMethod("from", anchor),
                    builder.getMethod("to", anchor),
                    builder.getMethod("play", ServerLevel.class)
            );
            LOG.info("[Arc Bases] Arc Effects detected — smooth 'trail' ribbons enabled!");
            return h;
        } catch (Throwable t) {
            LOG.info("[Arc Bases] Arc Effects not detected ({}) — using vanilla fallback.", t.getClass().getSimpleName());
            return null;
        }
    }

    public static boolean isPresent() {
        return HANDLES != null;
    }

    public static void emitConnectedRibbons(ServerLevel level, BlockPos pos, Block block, int rgb) {
        if (HANDLES == null) {
            return;
        }
        if (!level.getBlockState(pos.west()).is(block) && level.getBlockState(pos.east()).is(block)) {
            BlockPos end = scan(level, pos, block, Direction.EAST);
            emitRibbonSpan(level, pos, end, Direction.UP, rgb);
        }
        if (!level.getBlockState(pos.north()).is(block) && level.getBlockState(pos.south()).is(block)) {
            BlockPos end = scan(level, pos, block, Direction.SOUTH);
            emitRibbonSpan(level, pos, end, Direction.UP, rgb);
        }
        if (!level.getBlockState(pos.above()).is(block) && level.getBlockState(pos.below()).is(block)) {
            BlockPos end = scan(level, pos, block, Direction.DOWN);
            emitRibbonSpan(level, pos, end, Direction.EAST, rgb);
        }
    }

    private static BlockPos scan(ServerLevel level, BlockPos start, Block block, Direction dir) {
        BlockPos cur = start;
        for (int i = 0; i < MAX_SPAN; i++) {
            BlockPos next = cur.relative(dir);
            if (!level.getBlockState(next).is(block)) {
                break;
            }
            cur = next;
        }
        return cur;
    }

    private static void emitRibbonSpan(ServerLevel level, BlockPos start, BlockPos end, Direction waveAxis, int rgb) {
        try {
            Vec3 a = Vec3.atCenterOf(start);
            Vec3 b = Vec3.atCenterOf(end);
            int dist = Math.max(1, start.distManhattan(end));
            int segments = Math.max(3, Math.min(14, dist * 2));
            double phase = (level.getGameTime() % 64) / 64.0 * Math.PI * 2.0;
            double amp = 0.22;
            Vec3 waveVec = new Vec3(waveAxis.getStepX(), waveAxis.getStepY(), waveAxis.getStepZ());

            List<Vec3> pts = new ArrayList<>(segments + 1);
            for (int i = 0; i <= segments; i++) {
                double t = (double) i / segments;
                double wave = Math.sin(t * Math.PI * 2.0 * Math.max(1.0, dist * 0.35) + phase) * amp;
                pts.add(a.lerp(b, t).add(waveVec.scale(wave)));
            }

            Object builder = HANDLES.preset.invoke(null, "trail");
            builder = HANDLES.silent.invoke(builder);
            builder = HANDLES.color.invoke(builder, rgb);
            builder = HANDLES.width.invoke(builder, 1.55F);
            builder = HANDLES.intensity.invoke(builder, 1.35F);
            builder = HANDLES.speed.invoke(builder, 1.0F);
            builder = HANDLES.life.invoke(builder, 46);
            builder = HANDLES.from.invoke(builder, HANDLES.anchorAt.invoke(null, pts.get(0)));
            for (int i = 1; i < pts.size(); i++) {
                builder = HANDLES.to.invoke(builder, HANDLES.anchorAt.invoke(null, pts.get(i)));
            }
            HANDLES.play.invoke(builder, level);
        } catch (Throwable t) {
            LOG.warn("[Arc Bases] Failed to emit Arc Effects ribbon span: {}", t.toString());
        }
    }

    public static void emitShockSparks(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        if (HANDLES != null) {
            playBeam(level, "wave", "lightning", 0x2EC4D6,
                    new Vec3(x - 0.35, y - 0.15, z - 0.35),
                    new Vec3(x + 0.35, y + 0.25, z + 0.35),
                    0.55F, 1.1F, 1.8F, 10);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, HANDLES != null ? 6 : 4, 0.3, 0.25, 0.3, 0.04);
    }

    public static void emitDoorPulse(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.0;
        double z = pos.getZ() + 0.5;
        if (HANDLES != null) {
            playBeam(level, "straight", "rings", 0x2EC4D6,
                    new Vec3(x, y - 0.6, z),
                    new Vec3(x, y + 0.6, z),
                    0.65F, 0.9F, 1.3F, 14);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, HANDLES != null ? 4 : 2, 0.35, 0.4, 0.35, 0.01);
    }

    private static void playBeam(ServerLevel level, String path, String style, int rgb,
                                 Vec3 fromPos, Vec3 toPos, float width, float intensity, float speed, int lifeTicks) {
        try {
            Object b = HANDLES.beam.invoke(null, path, style);
            b = HANDLES.silent.invoke(b);
            b = HANDLES.color.invoke(b, rgb);
            b = HANDLES.width.invoke(b, width);
            b = HANDLES.intensity.invoke(b, intensity);
            b = HANDLES.speed.invoke(b, speed);
            b = HANDLES.life.invoke(b, lifeTicks);
            b = HANDLES.from.invoke(b, HANDLES.anchorAt.invoke(null, fromPos));
            b = HANDLES.to.invoke(b, HANDLES.anchorAt.invoke(null, toPos));
            HANDLES.play.invoke(b, level);
        } catch (Throwable ignored) {
        }
    }
}
