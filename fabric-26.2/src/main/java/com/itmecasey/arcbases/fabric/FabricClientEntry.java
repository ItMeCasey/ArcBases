package com.itmecasey.arcbases.fabric;

import com.itmecasey.arcbases.client.ArcBasesClient;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcBasesClient.init(screen -> Minecraft.getInstance().setScreenAndShow(screen));
    }
}
