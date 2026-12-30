package com.itmecasey.arcbases.compat;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Optional integration bridge for Arc Effects.
 * Uses pure reflection so Arc Bases has zero hard dependency on Arc Effects:
 * - When Arc Effects is installed: plays the dedicated {@code preset("trail")} Catmull-Rom smooth ribbon
 *   effect through curved anchor points across connected Arc Ribbon Glass blocks, {@code beam("wave", "lightning")}
 *   arcs on powered shock wire, and energy ring pulses on electric doors.
 * - When absent: falls back cleanly to vanilla {@link ParticleTypes#ELECTRIC_SPARK}.
 */
public final class ArcEffectsCompat {
    private static final Handles HANDLES = detect();

    private record Handles(
            Method preset,
            Method beam,
            Method anchorAt,
            Method color,
            Method width,
            Method intensity,
            Method speed,
            Method life,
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
            return new Handles(
                    api.getMethod("preset", String.class),
                    api.getMethod("beam", String.class, String.class),
                    anchor.getMethod("at", Vec3.class),
                    builder.getMethod("color", int.class),
                    builder.getMethod("width", float.class),
                    builder.getMethod("intensity", float.class),
                    builder.getMethod("speed", float.class),
                    builder.getMethod("life", int.class),
                    builder.getMethod("from", anchor),
                    builder.getMethod("to", anchor),
                    builder.getMethod("play", ServerLevel.class)
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isPresent() {
        return HANDLES != null;
    }

    /** Plays the dedicated Arc Effects {@code trail} ribbon effect waving across neighboring ribbon glass blocks. */
    public static void emitRibbonWave(ServerLevel level, BlockPos start, BlockPos end, int rgb) {
        if (HANDLES == null) {
            return;
        }
        try {
            Vec3 a = new Vec3(start.getX() + 0.5, start.getY() + 0.5, start.getZ() + 0.5);
            Vec3 b = new Vec3(end.getX() + 0.5, end.getY() + 0.5, end.getZ() + 0.5);
            Vec3 mid = a.add(b).scale(0.5);
            double wave = (level.getGameTime() % 40 < 20 ? 0.18 : -0.18);
            Vec3 ctrl = mid.add(0.0, wave, 0.0);

            Object builder = HANDLES.preset.invoke(null, "trail");
            builder = HANDLES.color.invoke(builder, rgb);
            builder = HANDLES.width.invoke(builder, 0.85F);
            builder = HANDLES.intensity.invoke(builder, 0.9F);
            builder = HANDLES.speed.invoke(builder, 1.0F);
            builder = HANDLES.life.invoke(builder, 32);
            builder = HANDLES.from.invoke(builder, HANDLES.anchorAt.invoke(null, a));
            builder = HANDLES.to.invoke(builder, HANDLES.anchorAt.invoke(null, ctrl));
            builder = HANDLES.to.invoke(builder, HANDLES.anchorAt.invoke(null, b));
            HANDLES.play.invoke(builder, level);
        } catch (Throwable ignored) {
            // Optional compat never crashes gameplay if Arc Effects API changes.
        }
    }

    /** Spawns crisp electric shock arcs/sparks for powered barbed wire. */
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

    /** Spawns a subtle cyan energy pulse when an electric door switches mode or slides open. */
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
            b = HANDLES.color.invoke(b, rgb);
            b = HANDLES.width.invoke(b, width);
            b = HANDLES.intensity.invoke(b, intensity);
            b = HANDLES.speed.invoke(b, speed);
            b = HANDLES.life.invoke(b, lifeTicks);
            b = HANDLES.from.invoke(b, HANDLES.anchorAt.invoke(null, fromPos));
            b = HANDLES.to.invoke(b, HANDLES.anchorAt.invoke(null, toPos));
            HANDLES.play.invoke(b, level);
        } catch (Throwable ignored) {
            // Optional compat never crashes gameplay if Arc Effects API changes.
        }
    }
}
