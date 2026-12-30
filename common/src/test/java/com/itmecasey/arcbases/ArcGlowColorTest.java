package com.itmecasey.arcbases;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ArcGlowColorTest {
    @Test
    void defaultCyanMatchesArcPalette() {
        assertEquals(0x2EC4D6, ArcGlowColor.CYAN.baseRgb());
        assertEquals(ArcGlowColor.CYAN, ArcGlowColor.fromDyeName("unknown"));
    }

    @Test
    void resolvesEveryDyeColorByName() {
        for (ArcGlowColor color : ArcGlowColor.values()) {
            assertEquals(color, ArcGlowColor.fromDyeName(color.id()));
        }
    }
}
