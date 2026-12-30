package com.itmecasey.arcbases.block;

import net.minecraft.core.Direction;

/**
 * Shared placement rotation state for Arc Bases directional blocks (copied from TechLights).
 * Pressing R (or Shift+R) rotates the preview ghost in 90-degree increments and applies the same
 * offset when placing the block.
 */
public final class ArcPlacementRotation {
    private static int turns;

    private ArcPlacementRotation() {
    }

    public static int getTurns() {
        return turns;
    }

    public static void setTurns(int value) {
        turns = ((value % 4) + 4) % 4;
    }

    public static void step(int delta) {
        setTurns(turns + delta);
    }

    public static Direction apply(Direction base) {
        Direction result = base;
        for (int i = 0; i < turns; i++) {
            result = result.getClockWise();
        }
        return result;
    }
}
