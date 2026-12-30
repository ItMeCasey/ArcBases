package com.itmecasey.arcbases.neoforge.dev;

import com.itmecasey.arcbases.ModContent;
import com.itmecasey.arcbases.ModInfo;
import com.itmecasey.arcbases.Names;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcHullBlock;
import com.itmecasey.arcbases.block.ArcSandbagBlock;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. */
public final class SelfTest {
    private static int failures;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(SelfTest::run);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void run(MinecraftServer server) {
        failures = 0;
        try {
            ServerLevel level = server.overworld();
            check("server started with " + ModInfo.ID + " loaded", level != null);
            check("all 29 blocks registered", ModContent.blocks().size() == Names.BLOCKS.size() && Names.BLOCKS.size() == 29);
            check("all 29 items registered", ModContent.items().size() == Names.BLOCKS.size());

            BlockPos base = new BlockPos(0, 120, 0);

            // Auto-connect test on Arc Hull
            level.setBlock(base, ModContent.ARC_HULL.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.east(), ModContent.ARC_HULL.defaultBlockState(), Block.UPDATE_ALL);
            BlockState hullA = level.getBlockState(base);
            BlockState hullB = level.getBlockState(base.east());
            check("arc_hull auto-connects east-west", hullA.getValue(ArcHullBlock.EAST) && hullB.getValue(ArcHullBlock.WEST));
            check("arc_hull keeps unattached sides false", !hullA.getValue(ArcHullBlock.NORTH) && !hullA.getValue(ArcHullBlock.UP));

            // Ribbon glass placement
            BlockPos glassPos = base.offset(0, 0, 2);
            level.setBlock(glassPos, ModContent.ARC_RIBBON_GLASS.defaultBlockState(), Block.UPDATE_ALL);
            check("arc_ribbon_glass places", level.getBlockState(glassPos).is(ModContent.ARC_RIBBON_GLASS));

            // Electric bulkhead door placement + block entity + energy receive
            BlockPos doorPos = base.offset(2, 0, 2);
            level.setBlock(doorPos, ModContent.ARC_BULKHEAD_DOOR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(doorPos.above(), ModContent.ARC_BULKHEAD_DOOR.defaultBlockState().setValue(ArcElectricDoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
            boolean hasDoorBe = level.getBlockEntity(doorPos) instanceof ArcDoorBlockEntity;
            check("arc_bulkhead_door creates block entity", hasDoorBe);
            if (hasDoorBe) {
                ArcDoorBlockEntity be = (ArcDoorBlockEntity) level.getBlockEntity(doorPos);
                int received = be.battery().insert(500, false);
                check("arc_bulkhead_door accepts FE energy", received == 500 && be.isPowered());
            }

            // Sandbag stacking test
            BlockPos bagPos = base.offset(4, 0, 0);
            level.setBlock(bagPos, ModContent.ARC_SANDBAG.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(bagPos, ModContent.ARC_SANDBAG.defaultBlockState().setValue(ArcSandbagBlock.STACKED, true), Block.UPDATE_ALL);
            check("arc_sandbag supports stacked state", level.getBlockState(bagPos).getValue(ArcSandbagBlock.STACKED));

            // Cleanup test blocks
            level.removeBlock(base, false);
            level.removeBlock(base.east(), false);
            level.removeBlock(glassPos, false);
            level.removeBlock(doorPos.above(), false);
            level.removeBlock(doorPos, false);
            level.removeBlock(bagPos, false);
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
