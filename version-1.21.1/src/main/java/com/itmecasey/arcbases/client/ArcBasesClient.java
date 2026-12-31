package com.itmecasey.arcbases.client;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.ModInfo;
import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcFacingBlock;
import com.itmecasey.arcbases.block.ArcHullBlock;
import com.itmecasey.arcbases.block.ArcLightStripBlock;
import com.itmecasey.arcbases.block.ArcPlacementRotation;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Shared client bootstrap across 1.20.1 / 1.21.1 loaders.
 */
public final class ArcBasesClient {
    // core-bypass: passed directly to BarelyCoreClient.keyMapping
    private static final KeyMapping ROTATE_KEY = new KeyMapping(
            "key.arcbases.rotate",
            InputConstants.KEY_R,
            "key.categories.arcbases"
    );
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
        BarelyCoreClient.keyMapping(ROTATE_KEY, mc -> {
            if (mc.player != null && !mc.player.isSpectator()) {
                int next = ArcPlacementRotation.stepClient(mc.player.isShiftKeyDown() ? 3 : 1);
                ArcEffectsCompat.sendRotationSync(next);
            }
        });

        BarelyCoreClient.blockColor(propColor(ArcHullBlock.COLOR), () -> ModContent.ARC_HULL);
        BarelyCoreClient.blockColor(propColor(ArcFacingBlock.COLOR),
                () -> ModContent.ARC_CURVED_WALL,
                () -> ModContent.ARC_ROOF_RIDGE,
                () -> ModContent.ARC_ROOF_EAVE,
                () -> ModContent.ARC_CONSOLE,
                () -> ModContent.ARC_FORTRESS_WALL,
                () -> ModContent.ARC_WALL_BATTLEMENT,
                () -> ModContent.ARC_VENT_DUCT);
        BarelyCoreClient.blockColor(propColor(ArcLightStripBlock.COLOR), () -> ModContent.ARC_LIGHT_STRIP);
        BarelyCoreClient.blockColor(propColor(ArcCoverBarricadeBlock.COLOR), () -> ModContent.ARC_COVER_BARRICADE);
        BarelyCoreClient.blockColor(doorColor(),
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
            ArcPlacementRotation.resetClient();
            ArcWindowSettings.clearClient();
            ArcForcefieldClient.clear();
        });
    }

    private static BlockColor propColor(EnumProperty<ArcGlowColor> prop) {
        return (state, level, pos, tintIndex) -> {
            if (tintIndex != 0 || !state.hasProperty(prop)) {
                return 0xFFFFFFFF;
            }
            ArcGlowColor c = state.getValue(prop);
            return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : c.baseRgb();
        };
    }

    private static BlockColor doorColor() {
        return (state, level, pos, tintIndex) -> {
            if (tintIndex == 0 && level != null && pos != null) {
                BlockPos bePos = (state.hasProperty(ArcElectricDoorBlock.HALF)
                        && state.getValue(ArcElectricDoorBlock.HALF) == DoubleBlockHalf.UPPER)
                        ? pos.below() : pos;
                if (level.getBlockEntity(bePos) instanceof ArcDoorBlockEntity be) {
                    ArcGlowColor c = be.glowColor();
                    return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : c.baseRgb();
                }
            }
            return 0xFFFFFFFF;
        };
    }
}
