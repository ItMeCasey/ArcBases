package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.ArcBases;
import com.itmecasey.arcbases.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        ArcBases.init();
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.arcbases.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
