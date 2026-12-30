package com.itmecasey.arcbases;

/**
 * Pure state-transition logic for Arc electric doors (bulkhead doors and blast shutters).
 * Kept free of Minecraft imports so it can be thoroughly unit-tested.
 */
public final class DoorStateLogic {
    /** Status strip colors returned for the electric door indicator bar. */
    public enum StatusColor {
        CYAN(0x2EC4D6),   // powered, armed/ready
        GREEN(0x3BE37A),  // powered, open
        AMBER(0xF5B53D),  // redstone override or manual override
        RED(0xFA3E60);    // locked or unpowered

        private final int rgb;

        StatusColor(int rgb) {
            this.rgb = rgb;
        }

        public int rgb() {
            return rgb;
        }
    }

    public record Decision(boolean shouldOpen, StatusColor statusColor) {
    }

    private DoorStateLogic() {
    }

    /**
     * Computes whether an electric door should be open and what status color its strip should show.
     *
     * @param powered       true when the door has FE power in its buffer
     * @param mode          current {@link DoorMode}
     * @param redstoneOn    true when receiving a redstone signal
     * @param manualOpen    true when manually overridden open by owner
     * @param nearbyAllowed true when an allowed player (owner/creative) is within proximity range
     */
    public static Decision evaluate(boolean powered, DoorMode mode, boolean redstoneOn, boolean manualOpen, boolean nearbyAllowed) {
        if (!powered) {
            if (manualOpen || redstoneOn) {
                return new Decision(true, StatusColor.AMBER);
            }
            return new Decision(false, StatusColor.RED);
        }

        if (manualOpen) {
            return new Decision(true, StatusColor.AMBER);
        }

        return switch (mode) {
            case PROXIMITY -> {
                if (redstoneOn) {
                    yield new Decision(true, StatusColor.AMBER);
                }
                if (nearbyAllowed) {
                    yield new Decision(true, StatusColor.GREEN);
                }
                yield new Decision(false, StatusColor.CYAN);
            }
            case REDSTONE -> redstoneOn
                    ? new Decision(true, StatusColor.AMBER)
                    : new Decision(false, StatusColor.CYAN);
            case LOCKED -> redstoneOn
                    ? new Decision(true, StatusColor.AMBER)
                    : new Decision(false, StatusColor.RED);
        };
    }

    /**
     * Advances a door's normalized open progress toward the target state.
     *
     * @param current current progress in [0, 1]
     * @param open    target open state
     * @param speed   delta per tick (e.g. 0.14F)
     */
    public static float stepProgress(float current, boolean open, float speed) {
        float target = open ? 1.0F : 0.0F;
        if (current < target) {
            return Math.min(target, current + speed);
        }
        if (current > target) {
            return Math.max(target, current - speed);
        }
        return current;
    }
}
