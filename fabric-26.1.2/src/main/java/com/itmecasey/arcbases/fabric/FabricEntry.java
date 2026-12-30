package com.itmecasey.arcbases.fabric;

import com.itmecasey.arcbases.ArcBases;
import net.fabricmc.api.ModInitializer;

public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        ArcBases.init();
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.arcbases.fabric.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but SelfTest is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
