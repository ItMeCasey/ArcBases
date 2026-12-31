package com.itmecasey.arcbases;

import com.itmecasey.arcbases.net.ArcWindowNet;
import com.itmecasey.arcbases.script.KubeJsBridge;
import com.itmecasey.arcbases.script.ModJsBridge;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import com.itmecasey.barelycore.api.viewer.BarelyCoreViewers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Shared mod initialization written once against Barely Core. */
public final class ArcBases {
    private ArcBases() {
    }

    public static void init() {
        ArcBasesConfig.register();
        ArcWindowNet.register();

        register(Registries.BLOCK, Names.BLOCKS, name -> () -> ModContent.blocks().get(name));
        register(Registries.ITEM, Names.BLOCKS, name -> () -> ModContent.items().get(name));
        register(Registries.BLOCK_ENTITY_TYPE, List.of("door"), name -> () -> ModContent.DOOR_ENTITY);

        BarelyCoreTabs.register(ModContent.MODID, "main",
                Component.translatable("itemGroup.arcbases"),
                () -> ModContent.items().get(Names.ARC_HULL),
                output -> ModContent.items().values().forEach(output::accept));

        BarelyCoreStorages.exposeEnergy(() -> ModContent.DOOR_ENTITY, (door, side) -> door.battery());

        BarelyCoreEvents.blockBreak((level, player, pos, state) -> {
            if (ArcWindowSettings.isWindowBlock(state)) {
                if (ArcWindowSettings.isLocked(level, pos)) {
                    return false;
                }
                ArcWindowSettings.onBlockBroken(level, pos);
            }
            return true;
        });

        BarelyCoreEvents.playerJoin(player -> {
            com.itmecasey.arcbases.block.ArcPlacementRotation.clearServer(player.getUUID());
            syncWindowsToPlayer(player);
        });
        BarelyCoreEvents.playerChangeDimension(ArcBases::syncWindowsToPlayer);
        BarelyCoreEvents.playerRespawn((player, conqueredEnd) -> syncWindowsToPlayer(player));

        BarelyCoreViewers.itemInfo("arcbases:arc_ribbon_glass",
                "Seamless perimeter-framed energy forcefield glass block. Right-click with dye to recolor; sneak + right-click with an empty hand to configure style, opacity, pass-through, and break lock.");
        BarelyCoreViewers.itemInfo("arcbases:arc_ribbon_pane",
                "Thin 16x16x2 framed energy forcefield window and horizontal skylight. Press R to cycle orientation; sneak + right-click with an empty hand to open the Arc Window settings screen.");
        BarelyCoreViewers.itemInfo("arcbases:arc_bulkhead_door",
                "Two-block-tall powered sliding bulkhead door. Accepts FE or redstone; sneak + right-click to cycle Proximity, Redstone, and Locked modes.");
        BarelyCoreViewers.itemInfo("arcbases:arc_blast_shutter",
                "Two-block-tall reinforced vertical blast shutter. Accepts FE or redstone; sneak + right-click to cycle Proximity, Redstone, and Locked modes.");
        BarelyCoreViewers.itemInfo("arcbases:arc_barbed_wire",
                "Perimeter barbed wire that slows and damages intruders; deals bonus electric shock damage when powered by redstone.");

        ModJsBridge.install();
        KubeJsBridge.install(BarelyCoreMods.gameDir());
    }

    private static void syncWindowsToPlayer(ServerPlayer player) {
        if (player != null && player.level() instanceof ServerLevel sl) {
            ArcWindowSettings.get(sl, player.blockPosition());
            ArcWindowNet.syncPlayer(player);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(ResourceKey<? extends Registry> registry, List<String> names,
                                 Function<String, Supplier<?>> values) {
        List<Entry> entries = new ArrayList<>();
        for (String name : names) {
            Supplier<?> value = values.apply(name);
            entries.add(new Entry(ModContent.MODID, name,
                    (Function<ResourceLocation, Object>) id -> value.get()));
        }
        BarelyCoreRegistrations.registerAll((ResourceKey) registry, (Iterable) entries);
    }
}
