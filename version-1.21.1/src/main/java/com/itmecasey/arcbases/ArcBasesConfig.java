package com.itmecasey.arcbases;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.util.function.Supplier;

/** Shared Arc Bases configuration backed by Barely Core's native config system. */
public final class ArcBasesConfig {
    private static Supplier<Integer> doorEnergyCapacity = () -> 10000;
    private static Supplier<Integer> doorEnergyPerMove = () -> 20;
    private static Supplier<Double> doorProximityRadius = () -> 3.5;
    private static Supplier<Double> barbedWireDamage = () -> 2.0;
    private static Supplier<Double> shockFenceBonusDamage = () -> 3.0;
    private static Supplier<Boolean> enableRibbonAnimation = () -> true;

    private ArcBasesConfig() {
    }

    public static void register() {
        BarelyCoreConfigs.Builder builder = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, "arcbases.toml");
        builder.push("doors");
        doorEnergyCapacity = builder
                .comment("Maximum FE energy buffer inside each Arc bulkhead door or blast shutter.")
                .define("doorEnergyCapacity", 10000, 100, 1_000_000);
        doorEnergyPerMove = builder
                .comment("FE energy consumed each time an electric door opens or closes.")
                .define("doorEnergyPerMove", 20, 0, 10_000);
        doorProximityRadius = builder
                .comment("Detection radius in blocks for doors set to Proximity mode.")
                .define("doorProximityRadius", 3.5, 1.0, 12.0);
        builder.pop();

        builder.push("defenses");
        barbedWireDamage = builder
                .comment("Base contact damage dealt by Arc barbed wire to entities.")
                .define("barbedWireDamage", 2.0, 0.0, 20.0);
        shockFenceBonusDamage = builder
                .comment("Extra shock damage dealt by barbed wire when powered by redstone.")
                .define("shockFenceBonusDamage", 3.0, 0.0, 20.0);
        builder.pop();

        builder.push("visuals");
        enableRibbonAnimation = builder
                .comment("Animate the waving glowing ribbons inside Arc Ribbon Glass.")
                .define("enableRibbonAnimation", true);
        builder.pop();

        builder.register();
    }

    public static int doorEnergyCapacity() {
        return doorEnergyCapacity.get();
    }

    public static int doorEnergyPerMove() {
        return doorEnergyPerMove.get();
    }

    public static double doorProximityRadius() {
        return doorProximityRadius.get();
    }

    public static float barbedWireDamage() {
        return barbedWireDamage.get().floatValue();
    }

    public static float shockFenceBonusDamage() {
        return shockFenceBonusDamage.get().floatValue();
    }

    public static boolean enableRibbonAnimation() {
        return enableRibbonAnimation.get();
    }
}
