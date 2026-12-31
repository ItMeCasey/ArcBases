package com.itmecasey.arcbases.forge;

import com.itmecasey.arcbases.client.ArcBasesClient;
import net.minecraft.client.Minecraft;

public final class ForgeClientInit {
    private ForgeClientInit() {
    }

    public static void init() {
        ArcBasesClient.init(screen -> Minecraft.getInstance().setScreenAndShow(screen));
    }
}
