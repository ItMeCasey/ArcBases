package com.itmecasey.arcbases.forge;

import com.itmecasey.arcbases.ArcBases;
import com.itmecasey.arcbases.ModInfo;
import net.minecraftforge.fml.common.Mod;

@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        ArcBases.init();
    }
}
