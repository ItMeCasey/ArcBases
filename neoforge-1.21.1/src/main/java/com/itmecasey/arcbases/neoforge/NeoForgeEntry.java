package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.ArcBases;
import com.itmecasey.arcbases.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        ArcBases.init();
    }
}
