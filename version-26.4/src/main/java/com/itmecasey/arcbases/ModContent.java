package com.itmecasey.arcbases;

import com.itmecasey.arcbases.block.ArcBarbedWireBlock;
import com.itmecasey.arcbases.block.ArcCatwalkBlock;
import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcFacingBlock;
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
import com.itmecasey.arcbases.block.ArcShapeBlock;
import net.minecraft.world.phys.shapes.Shapes;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Every block, item, and block entity type registered by Arc Bases. */
public final class ModContent {
    public static final String MODID = ModInfo.ID;

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final ArcHullBlock ARC_HULL;
    public static final Block ARC_HULL_TRIM;
    public static final ArcFacingBlock ARC_CURVED_WALL;
    public static final ArcRampBlock ARC_RAMP;
    public static final ArcFacingBlock ARC_ROOF_PANEL;
    public static final ArcFacingBlock ARC_ROOF_RIDGE;
    public static final ArcFacingBlock ARC_ROOF_CORNER;
    public static final ArcFacingBlock ARC_ROOF_EAVE;
    public static final Block ARC_ROOF_SKYLIGHT;
    public static final Block ARC_SOLAR_ROOF;
    public static final ArcCatwalkBlock ARC_CATWALK;
    public static final ArcPillarBlock ARC_PILLAR;
    public static final ArcFloorHatchBlock ARC_FLOOR_HATCH;
    public static final ArcGrateBlock ARC_GRATE;
    public static final Block ARC_VENT_DUCT;
    public static final ArcLightStripBlock ARC_LIGHT_STRIP;
    public static final ArcFacingBlock ARC_CONSOLE;

    public static final ArcRibbonGlassBlock ARC_RIBBON_GLASS;
    public static final ArcRibbonPaneBlock ARC_RIBBON_PANE;

    public static final ArcElectricDoorBlock ARC_BULKHEAD_DOOR;
    public static final ArcElectricDoorBlock ARC_BLAST_SHUTTER;

    public static final ArcSandbagBlock ARC_SANDBAG;
    public static final ArcBarbedWireBlock ARC_BARBED_WIRE;
    public static final ArcJerseyBarrierBlock ARC_JERSEY_BARRIER;
    public static final ArcCoverBarricadeBlock ARC_COVER_BARRICADE;
    public static final ArcFacingBlock ARC_FORTRESS_WALL;
    public static final ArcFacingBlock ARC_WALL_BATTLEMENT;
    public static final Block ARC_TOWER_BASE;
    public static final Block ARC_TOWER_DECK;

    public static final BlockEntityType<ArcDoorBlockEntity> DOOR_ENTITY;

    static {
        ARC_HULL = put(Names.ARC_HULL, new ArcHullBlock(
                blockProps(Names.ARC_HULL, MapColor.METAL, 4.0F, 120.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_HULL_TRIM = put(Names.ARC_HULL_TRIM, new Block(
                blockProps(Names.ARC_HULL_TRIM, MapColor.METAL, 4.0F, 120.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_CURVED_WALL = put(Names.ARC_CURVED_WALL, new ArcFacingBlock(
                blockProps(Names.ARC_CURVED_WALL, MapColor.METAL, 4.0F, 120.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_RAMP = put(Names.ARC_RAMP, new ArcRampBlock(
                blockProps(Names.ARC_RAMP, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_ROOF_PANEL = put(Names.ARC_ROOF_PANEL, new ArcFacingBlock(
                blockProps(Names.ARC_ROOF_PANEL, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_ROOF_RIDGE = put(Names.ARC_ROOF_RIDGE, new ArcFacingBlock(
                blockProps(Names.ARC_ROOF_RIDGE, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion(),
                Block.box(0, 0, 0, 16, 10, 16)));
        ARC_ROOF_CORNER = put(Names.ARC_ROOF_CORNER, new ArcFacingBlock(
                blockProps(Names.ARC_ROOF_CORNER, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_ROOF_EAVE = put(Names.ARC_ROOF_EAVE, new ArcFacingBlock(
                blockProps(Names.ARC_ROOF_EAVE, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion(),
                Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(0, 0, 8, 16, 10, 16)),
                Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(0, 0, 0, 8, 10, 16)),
                Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 10, 8)),
                Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(8, 0, 0, 16, 10, 16))));
        ARC_ROOF_SKYLIGHT = put(Names.ARC_ROOF_SKYLIGHT, new ArcShapeBlock(
                blockProps(Names.ARC_ROOF_SKYLIGHT, MapColor.COLOR_LIGHT_BLUE, 2.0F, 32.0F, BlockSoundSets.GLASS).lightLevel(s -> 10).noOcclusion(),
                Block.box(0, 9.6, 0, 16, 16, 16)));
        ARC_SOLAR_ROOF = put(Names.ARC_SOLAR_ROOF, new ArcShapeBlock(
                blockProps(Names.ARC_SOLAR_ROOF, MapColor.COLOR_BLUE, 3.5F, 80.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion(),
                Block.box(0, 0, 0, 16, 9.6, 16)));
        ARC_CATWALK = put(Names.ARC_CATWALK, new ArcCatwalkBlock(
                blockProps(Names.ARC_CATWALK, MapColor.METAL, 2.5F, 40.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_PILLAR = put(Names.ARC_PILLAR, new ArcPillarBlock(
                blockProps(Names.ARC_PILLAR, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_FLOOR_HATCH = put(Names.ARC_FLOOR_HATCH, new ArcFloorHatchBlock(
                blockProps(Names.ARC_FLOOR_HATCH, MapColor.METAL, 3.5F, 100.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_GRATE = put(Names.ARC_GRATE, new ArcGrateBlock(
                blockProps(Names.ARC_GRATE, MapColor.METAL, 2.5F, 40.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_VENT_DUCT = put(Names.ARC_VENT_DUCT, new ArcFacingBlock(
                blockProps(Names.ARC_VENT_DUCT, MapColor.METAL, 3.0F, 60.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()));
        ARC_LIGHT_STRIP = put(Names.ARC_LIGHT_STRIP, new ArcLightStripBlock(
                blockProps(Names.ARC_LIGHT_STRIP, MapColor.COLOR_CYAN, 1.5F, 18.0F, BlockSoundSets.GLASS).lightLevel(s -> 15).noOcclusion()));
        ARC_CONSOLE = put(Names.ARC_CONSOLE, new ArcFacingBlock(
                blockProps(Names.ARC_CONSOLE, MapColor.METAL, 3.5F, 80.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().lightLevel(s -> 8).noOcclusion()));

        ARC_RIBBON_GLASS = put(Names.ARC_RIBBON_GLASS, new ArcRibbonGlassBlock(
                blockProps(Names.ARC_RIBBON_GLASS, MapColor.COLOR_LIGHT_BLUE, 1.8F, 24.0F, BlockSoundSets.GLASS)
                        .noOcclusion()
                        .randomTicks()
                        .lightLevel(s -> 6)
                        .isSuffocating((s, l, p) -> false)));
        ARC_RIBBON_PANE = put(Names.ARC_RIBBON_PANE, new ArcRibbonPaneBlock(
                blockProps(Names.ARC_RIBBON_PANE, MapColor.COLOR_LIGHT_BLUE, 1.5F, 20.0F, BlockSoundSets.GLASS)
                        .noOcclusion()
                        .lightLevel(s -> 5)));

        ARC_BULKHEAD_DOOR = put(Names.ARC_BULKHEAD_DOOR, new ArcElectricDoorBlock(
                blockProps(Names.ARC_BULKHEAD_DOOR, MapColor.METAL, 4.5F, 150.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(),
                false));
        ARC_BLAST_SHUTTER = put(Names.ARC_BLAST_SHUTTER, new ArcElectricDoorBlock(
                blockProps(Names.ARC_BLAST_SHUTTER, MapColor.METAL, 5.5F, 200.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion(),
                true));

        ARC_SANDBAG = put(Names.ARC_SANDBAG, new ArcSandbagBlock(
                blockProps(Names.ARC_SANDBAG, MapColor.SAND, 1.6F, 120.0F, BlockSoundSets.WOOL).noOcclusion()));
        ARC_BARBED_WIRE = put(Names.ARC_BARBED_WIRE, new ArcBarbedWireBlock(
                blockProps(Names.ARC_BARBED_WIRE, MapColor.METAL, 2.0F, 12.0F, BlockSoundSets.CHAIN).noCollision().noOcclusion()
                        .lightLevel(s -> s.getValue(ArcBarbedWireBlock.POWERED) ? 5 : 0)));
        ARC_JERSEY_BARRIER = put(Names.ARC_JERSEY_BARRIER, new ArcJerseyBarrierBlock(
                blockProps(Names.ARC_JERSEY_BARRIER, MapColor.STONE, 4.0F, 180.0F, BlockSoundSets.STONE).requiresCorrectToolForDrops().noOcclusion()));
        ARC_COVER_BARRICADE = put(Names.ARC_COVER_BARRICADE, new ArcCoverBarricadeBlock(
                blockProps(Names.ARC_COVER_BARRICADE, MapColor.METAL, 3.5F, 120.0F, BlockSoundSets.IRON).requiresCorrectToolForDrops().noOcclusion()
                        .lightLevel(s -> 4)));
        ARC_FORTRESS_WALL = put(Names.ARC_FORTRESS_WALL, new ArcFacingBlock(
                blockProps(Names.ARC_FORTRESS_WALL, MapColor.METAL, 4.5F, 180.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_WALL_BATTLEMENT = put(Names.ARC_WALL_BATTLEMENT, new ArcFacingBlock(
                blockProps(Names.ARC_WALL_BATTLEMENT, MapColor.METAL, 4.0F, 150.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_TOWER_BASE = put(Names.ARC_TOWER_BASE, new Block(
                blockProps(Names.ARC_TOWER_BASE, MapColor.METAL, 4.5F, 180.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));
        ARC_TOWER_DECK = put(Names.ARC_TOWER_DECK, new Block(
                blockProps(Names.ARC_TOWER_DECK, MapColor.METAL, 4.0F, 150.0F, BlockSoundSets.NETHERITE_BLOCK).requiresCorrectToolForDrops().lightLevel(s -> 8).noOcclusion()));

        DOOR_ENTITY = BarelyCoreRegistrations.blockEntityType(ArcDoorBlockEntity::new, ARC_BULKHEAD_DOOR, ARC_BLAST_SHUTTER);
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

    private static BlockBehaviour.Properties blockProps(String name, MapColor color, float destroyTime, float explosionResistance, ResourceKey<BlockSoundSet> sound) {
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
