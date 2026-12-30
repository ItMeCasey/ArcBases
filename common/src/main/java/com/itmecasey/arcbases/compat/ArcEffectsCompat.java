package com.itmecasey.arcbases.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

/**
 * Optional integration bridge for Arc Effects.
 * Arc Bases has zero hard dependency on Arc Effects: when absent, vanilla fallback sparks run cleanly.
 */
public final class ArcEffectsCompat {
    private static final boolean PRESENT = detect();

    private ArcEffectsCompat() {
    }

    private static boolean detect() {
        try {
            Class.forName("com.itmecasey.arceffects.ModInfo", false, ArcEffectsCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean isPresent() {
        return PRESENT;
    }

    /** Spawns crisp electric shock sparks for powered barbed wire or door power events. */
    public static void emitShockSparks(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        int count = PRESENT ? 8 : 4;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, count, 0.3, 0.25, 0.3, 0.04);
    }

    /** Spawns a subtle cyan energy puff when a door mode switches or slides open. */
    public static void emitDoorPulse(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.0;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, PRESENT ? 6 : 2, 0.35, 0.4, 0.35, 0.01);
    }
}
