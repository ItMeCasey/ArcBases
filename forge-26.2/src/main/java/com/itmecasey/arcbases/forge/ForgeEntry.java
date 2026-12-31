package com.itmecasey.arcbases.forge;

import com.itmecasey.arcbases.ArcBases;
import com.itmecasey.arcbases.ModInfo;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        ArcBases.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientInit.init();
        }
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.arcbases.forge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but SelfTest is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
