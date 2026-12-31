package com.itmecasey.arcbases.client;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.ModInfo;
import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcFacingBlock;
import com.itmecasey.arcbases.block.ArcHullBlock;
import com.itmecasey.arcbases.block.ArcLightStripBlock;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Shared client bootstrap across NeoForge, Forge, and Fabric on MC 26.x.
 */
public final class ArcBasesClient {
    private static boolean initialized;

    private ArcBasesClient() {
    }

    @SuppressWarnings("unchecked")
    public static void init(Consumer<Screen> screenOpener) {
        if (initialized) {
            return;
        }
        initialized = true;

        BarelyCoreClient.configScreen(ModInfo.ID);

        BarelyCoreClient.blockTint(propTint(ArcHullBlock.COLOR), () -> ModContent.ARC_HULL);
        BarelyCoreClient.blockTint(propTint(ArcFacingBlock.COLOR),
                () -> ModContent.ARC_CURVED_WALL,
                () -> ModContent.ARC_ROOF_RIDGE,
                () -> ModContent.ARC_ROOF_EAVE,
                () -> ModContent.ARC_CONSOLE,
                () -> ModContent.ARC_FORTRESS_WALL,
                () -> ModContent.ARC_WALL_BATTLEMENT,
                () -> (net.minecraft.world.level.block.Block) ModContent.ARC_VENT_DUCT);
        BarelyCoreClient.blockTint(propTint(ArcLightStripBlock.COLOR), () -> ModContent.ARC_LIGHT_STRIP);
        BarelyCoreClient.blockTint(propTint(ArcCoverBarricadeBlock.COLOR), () -> ModContent.ARC_COVER_BARRICADE);
        BarelyCoreClient.blockTint(doorTint(),
                () -> ModContent.ARC_BULKHEAD_DOOR,
                () -> ModContent.ARC_BLAST_SHUTTER);

        ArcEffectsCompat.setForcefieldClientBridge(
                ArcForcefieldClient.isPresent(),
                ArcForcefieldClient::markDirty,
                ArcForcefieldClient::markSettingsUpdated
        );
        ArcEffectsCompat.setWindowConfigOpener(pos -> screenOpener.accept(new ArcWindowConfigScreen(pos)));

        BarelyCoreClient.tick(mc -> ArcForcefieldClient.onClientTick());
        BarelyCoreClient.clientLeave(() -> {
            ArcWindowSettings.clearClient();
            ArcForcefieldClient.clear();
        });
    }

    private static BlockTintSource propTint(EnumProperty<ArcGlowColor> prop) {
        return new BlockTintSource() {
            final Set<Property<?>> props = Set.of(prop);

            @Override
            public int color(BlockState state) {
                ArcGlowColor c = state.getValue(prop);
                return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : (0xFF000000 | c.baseRgb());
            }

            @Override
            public Set<Property<?>> relevantProperties() {
                return props;
            }
        };
    }

    private static BlockTintSource doorTint() {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return 0xFFFFFFFF;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof ArcDoorBlockEntity be) {
                    ArcGlowColor c = be.glowColor();
                    return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : (0xFF000000 | c.baseRgb());
                }
                return 0xFFFFFFFF;
            }
        };
    }
}
