package com.itmecasey.arcbases.compat.smwti;

import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.ModInfo;
import com.itmecasey.arcbases.block.ArcDoorBlockEntity;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import com.itmecasey.smwti.api.ClientRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

@SmwtiPlugin(ModInfo.ID)
public final class ArcSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void registerClient(ClientRegistration reg) {
        reg.block((tooltip, view) -> {
            BlockState state = view.state();
            Block block = state.getBlock();
            if (block instanceof ArcElectricDoorBlock) {
                ArcDoorBlockEntity door = null;
                if (view.entity() instanceof ArcDoorBlockEntity be) {
                    door = be;
                } else if (view.level().getBlockEntity(view.pos().below()) instanceof ArcDoorBlockEntity lower) {
                    door = lower;
                }
                if (door != null) {
                    tooltip.add(Component.literal("Mode: " + door.mode().label()));
                    tooltip.add(Component.literal("State: " + (door.isOpen() ? "Open" : "Closed")));
                }
            } else if (block instanceof ArcRibbonGlassBlock || block instanceof ArcRibbonPaneBlock) {
                ArcWindowSettings.Entry win = ArcWindowSettings.get(view.level(), view.pos());
                int pct = Math.round(win.opacity() * 100.0F);
                tooltip.add(Component.literal("Style: " + win.style().label() + " (" + pct + "%)"));
                tooltip.add(Component.literal("Pass-Through: " + win.access().label()));
                if (win.locked()) {
                    tooltip.add(Component.literal("Break Lock: ON"));
                }
            }
        });
    }
}
