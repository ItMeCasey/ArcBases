package com.itmecasey.arcbases.fabric;

import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.client.ArcBasesClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcBasesClient.init(screen -> Minecraft.getInstance().setScreen(screen));
        BlockRenderLayerMap.INSTANCE.putBlocks(
                RenderType.translucent(),
                ModContent.ARC_ROOF_SKYLIGHT,
                ModContent.ARC_TOWER_DECK,
                ModContent.ARC_RIBBON_GLASS,
                ModContent.ARC_RIBBON_PANE
        );
    }
}
