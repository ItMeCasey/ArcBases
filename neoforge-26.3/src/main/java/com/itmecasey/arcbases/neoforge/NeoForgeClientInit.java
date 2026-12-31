package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.client.ArcBasesClient;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;

public final class NeoForgeClientInit {
    private NeoForgeClientInit() {
    }

    public static void init(IEventBus modBus) {
        ArcGhostPreview.register(modBus);
        ArcBasesClient.init(screen -> Minecraft.getInstance().setScreenAndShow(screen));
    }
}
