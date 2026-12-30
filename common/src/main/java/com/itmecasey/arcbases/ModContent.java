package com.itmecasey.arcbases;

import com.itmecasey.arcbases.block.ArcBarbedWireBlock;
import com.itmecasey.arcbases.block.ArcCatwalkBlock;
import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcFloorHatchBlock;
import com.itmecasey.arcbases.block.ArcGrateBlock;
import com.itmecasey.arcbases.block.ArcHullBlock;
import com.itmecasey.arcbases.block.ArcJerseyBarrierBlock;
import com.itmecasey.arcbases.block.ArcLightStripBlock;
import com.itmecasey.arcbases.block.ArcPillarBlock;
import com.itmecasey.arcbases.block.ArcRampBlock;
import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import com.itmecasey.arcbases.block.ArcSandbagBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Every block, item, and block entity type registered by Arc Bases. */
public final class ModContent {
    public static final String MODID = ModInfo.ID;

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final ArcHullBlock ARC_HULL;
    public static final ArcRampBlock ARC_RAMP;
    public static final ArcCatwalkBlock ARC_CATWALK;
    public static final ArcPillarBlock ARC_PILLAR;
    public static final ArcFloorHatchBlock ARC_FLOOR_HATCH;
    public static final ArcGrateBlock ARC_GRATE;
    public static final ArcLightStripBlock ARC_LIGHT_STRIP;

    public static final ArcRibbonGlassBlock ARC_RIBBON_GLASS;
    public static final ArcRibbonPaneBlock ARC_RIBBON_PANE;

    public static final ArcElectricDoorBlock ARC_BULKHEAD_DOOR;
    public static final ArcElectricDoorBlock ARC_BLAST_SHUTTER;

    public static final ArcSandbagBlock ARC_SANDBAG;
    public static final ArcBarbedWireBlock ARC_BARBED_WIRE;
    public static final ArcJerseyBarrierBlock ARC_JERSEY_BARRIER;
    public static final ArcCoverBarricadeBlock ARC_COVER_BARRICADE;

    public static final BlockEntityType<ArcDoorBlockEntity> DOOR_ENTITY;

    static {
        ARC_HULL = put(Names.ARC_HULL, new ArcHullBlock(
                blockProps(Names.ARC_HULL, MapColor.METAL, 4.0F, 120.0F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()));
        ARC_RAMP = put(Names.ARC_RAMP, new ArcRampBlock(
                blockProps(Names.ARC_RAMP, MapColor.METAL, 3.5F, 100.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        ARC_CATWALK = put(Names.ARC_CATWALK, new ArcCatwalkBlock(
                blockProps(Names.ARC_CATWALK, MapColor.METAL, 2.5F, 40.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        ARC_PILLAR = put(Names.ARC_PILLAR, new ArcPillarBlock(
                blockProps(Names.ARC_PILLAR, MapColor.METAL, 3.5F, 100.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        ARC_FLOOR_HATCH = put(Names.ARC_FLOOR_HATCH, new ArcFloorHatchBlock(
                blockProps(Names.ARC_FLOOR_HATCH, MapColor.METAL, 3.5F, 100.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        ARC_GRATE = put(Names.ARC_GRATE, new ArcGrateBlock(
                blockProps(Names.ARC_GRATE, MapColor.METAL, 2.5F, 40.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        ARC_LIGHT_STRIP = put(Names.ARC_LIGHT_STRIP, new ArcLightStripBlock(
                blockProps(Names.ARC_LIGHT_STRIP, MapColor.COLOR_CYAN, 1.5F, 18.0F, SoundType.GLASS).lightLevel(s -> 15).noOcclusion()));

        ARC_RIBBON_GLASS = put(Names.ARC_RIBBON_GLASS, new ArcRibbonGlassBlock(
                blockProps(Names.ARC_RIBBON_GLASS, MapColor.COLOR_LIGHT_BLUE, 1.8F, 24.0F, SoundType.GLASS)
                        .noOcclusion()
                        .lightLevel(s -> 6)
                        .isSuffocating((s, l, p) -> false)));
        ARC_RIBBON_PANE = put(Names.ARC_RIBBON_PANE, new ArcRibbonPaneBlock(
                blockProps(Names.ARC_RIBBON_PANE, MapColor.COLOR_LIGHT_BLUE, 1.5F, 20.0F, SoundType.GLASS)
                        .noOcclusion()
                        .lightLevel(s -> 5)));

        ARC_BULKHEAD_DOOR = put(Names.ARC_BULKHEAD_DOOR, new ArcElectricDoorBlock(
                blockProps(Names.ARC_BULKHEAD_DOOR, MapColor.METAL, 4.5F, 150.0F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(),
                false));
        ARC_BLAST_SHUTTER = put(Names.ARC_BLAST_SHUTTER, new ArcElectricDoorBlock(
                blockProps(Names.ARC_BLAST_SHUTTER, MapColor.METAL, 5.5F, 200.0F, SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(),
                true));

        ARC_SANDBAG = put(Names.ARC_SANDBAG, new ArcSandbagBlock(
                blockProps(Names.ARC_SANDBAG, MapColor.SAND, 1.6F, 120.0F, SoundType.WOOL).noOcclusion()));
        ARC_BARBED_WIRE = put(Names.ARC_BARBED_WIRE, new ArcBarbedWireBlock(
                blockProps(Names.ARC_BARBED_WIRE, MapColor.METAL, 2.0F, 12.0F, SoundType.CHAIN).noCollision().noOcclusion()
                        .lightLevel(s -> s.getValue(ArcBarbedWireBlock.POWERED) ? 5 : 0)));
        ARC_JERSEY_BARRIER = put(Names.ARC_JERSEY_BARRIER, new ArcJerseyBarrierBlock(
                blockProps(Names.ARC_JERSEY_BARRIER, MapColor.STONE, 4.0F, 180.0F, SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()));
        ARC_COVER_BARRICADE = put(Names.ARC_COVER_BARRICADE, new ArcCoverBarricadeBlock(
                blockProps(Names.ARC_COVER_BARRICADE, MapColor.METAL, 3.5F, 120.0F, SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                        .lightLevel(s -> 4)));

        DOOR_ENTITY = new BlockEntityType<>(ArcDoorBlockEntity::new, Set.of(ARC_BULKHEAD_DOOR, ARC_BLAST_SHUTTER));
    }

    private ModContent() {
    }

    public static Map<String, Block> blocks() {
        return BLOCKS;
    }

    public static Map<String, Item> items() {
        return ITEMS;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    private static <T extends Block> T put(String name, T block) {
        BLOCKS.put(name, block);
        ITEMS.put(name, new BlockItem(block, itemProps(name).useBlockDescriptionPrefix()));
        return block;
    }

    private static BlockBehaviour.Properties blockProps(String name, MapColor color, float destroyTime, float explosionResistance, SoundType sound) {
        return BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id(name)))
                .mapColor(color)
                .strength(destroyTime, explosionResistance)
                .sound(sound);
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }
}
