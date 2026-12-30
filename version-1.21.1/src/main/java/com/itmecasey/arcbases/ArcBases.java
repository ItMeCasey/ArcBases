package com.itmecasey.arcbases;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;

/** Shared mod initialization written once against Barely Core. */
public final class ArcBases {
    private ArcBases() {
    }

    public static void init() {
        ArcBasesConfig.register();

        register(Registries.BLOCK, Names.BLOCKS, name -> () -> ModContent.blocks().get(name));
        register(Registries.ITEM, Names.BLOCKS, name -> () -> ModContent.items().get(name));
        register(Registries.BLOCK_ENTITY_TYPE, List.of("door"), name -> () -> ModContent.DOOR_ENTITY);

        BarelyCoreTabs.register(ModContent.MODID, "main",
                Component.translatable("itemGroup.arcbases"),
                () -> ModContent.items().get(Names.ARC_HULL),
                output -> ModContent.items().values().forEach(output::accept));

        BarelyCoreStorages.exposeEnergy(() -> ModContent.DOOR_ENTITY, (door, side) -> door.battery());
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
