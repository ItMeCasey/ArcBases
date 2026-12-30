package com.itmecasey.arcbases.fabric;

import com.itmecasey.arcbases.ArcBases;
import net.fabricmc.api.ModInitializer;

public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        ArcBases.init();
    }
}
