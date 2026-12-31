package com.itmecasey.arcbases;

import com.itmecasey.arcbases.script.ModJsBridge;
import java.net.URL;
import java.net.URLClassLoader;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArcForcefieldStyleTest {
    @Test
    void styleLookupHandlesNamesAndOrdinalsSafely() {
        assertEquals(ArcForcefieldStyle.HEX_LATTICE, ArcForcefieldStyle.fromName("hex_lattice"));
        assertEquals(ArcForcefieldStyle.PRISMATIC_SHIMMER, ArcForcefieldStyle.fromOrdinal(2));
        assertEquals(ArcForcefieldStyle.AURORA_VEIL, ArcForcefieldStyle.fromName("unknown"));
        assertEquals(ArcForcefieldStyle.AURORA_VEIL, ArcForcefieldStyle.fromOrdinal(99));
        assertEquals(29, Names.BLOCKS.size());
    }

    @Test
    void modJsBridgeIsSafeWhenModJsAbsent() {
        ClassLoader empty = new URLClassLoader(new URL[0], null);
        assertFalse(ModJsBridge.install(empty));
    }
}
