package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcFacingBlock;
import com.itmecasey.arcbases.block.ArcHullBlock;
import com.itmecasey.arcbases.block.ArcLightStripBlock;
import java.util.List;
import java.util.Set;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Registers client tint handlers for dyeable Arc Bases hull and glowing accent blocks. */
public final class ArcGlowColors {
    private ArcGlowColors() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ArcGlowColors::onRegisterColors);
    }

    private static void onRegisterColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(hullTint()), ModContent.ARC_HULL);
        event.register(List.of(propTint(ArcFacingBlock.COLOR)),
                ModContent.ARC_CURVED_WALL,
                ModContent.ARC_ROOF_RIDGE,
                ModContent.ARC_ROOF_EAVE,
                ModContent.ARC_CONSOLE,
                ModContent.ARC_FORTRESS_WALL,
                ModContent.ARC_WALL_BATTLEMENT,
                ModContent.ARC_VENT_DUCT);
        event.register(List.of(propTint(ArcLightStripBlock.COLOR)), ModContent.ARC_LIGHT_STRIP);
        event.register(List.of(propTint(ArcCoverBarricadeBlock.COLOR)), ModContent.ARC_COVER_BARRICADE);
        event.register(List.of(doorTint()), ModContent.ARC_BULKHEAD_DOOR, ModContent.ARC_BLAST_SHUTTER);
    }

    private static BlockTintSource propTint(EnumProperty<ArcGlowColor> prop) {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                ArcGlowColor c = state.getValue(prop);
                return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : (0xFF000000 | c.baseRgb());
            }

            final Set<Property<?>> props = Set.of(prop);

            @Override
            public Set<Property<?>> relevantProperties() {
                return props;
            }
        };
    }

    private static BlockTintSource hullTint() {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                ArcGlowColor c = state.getValue(ArcHullBlock.COLOR);
                return c == ArcGlowColor.CYAN ? 0xFFFFFFFF : (0xFF000000 | c.baseRgb());
            }

            final Set<Property<?>> props = Set.of(ArcHullBlock.COLOR);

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
