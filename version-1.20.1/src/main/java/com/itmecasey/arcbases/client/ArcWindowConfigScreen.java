package com.itmecasey.arcbases.client;

import com.itmecasey.arcbases.ArcForcefieldStyle;
import com.itmecasey.arcbases.ArcGlowColor;
import com.itmecasey.arcbases.ArcWindowAccess;
import com.itmecasey.arcbases.ArcWindowSettings;
import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import com.itmecasey.arcbases.compat.ArcEffectsCompat;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreScreen;
import com.itmecasey.barelycore.api.client.widget.ColorPicker;
import com.itmecasey.barelycore.api.client.widget.Dropdown;
import com.itmecasey.barelycore.api.client.widget.SectionHeader;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Barely Core GUI builder screen for Arc Forcefield Glass & Panes.
 * Changes sync immediately to the server via Barely Core payloads and update real BlockState color.
 */
public final class ArcWindowConfigScreen extends CoreScreen {
    private static final int PANEL_W = 196;
    private static final int PANEL_H = 238;
    private static final String[] DYE_NAMES = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    private final BlockPos targetPos;
    private ArcForcefieldStyle style;
    private int opacityPct;
    private ArcWindowAccess access;
    private boolean locked;
    private int colorIndex;
    private TextButton lockButton;

    public ArcWindowConfigScreen(BlockPos targetPos) {
        super(Component.literal("Arc Window"), PANEL_W, PANEL_H);
        this.targetPos = targetPos.immutable();
        ArcWindowSettings.Entry cur = ArcWindowSettings.getClient(this.targetPos);
        this.style = cur.style();
        this.opacityPct = Math.round(cur.opacity() * 100.0F);
        this.access = cur.access();
        this.locked = cur.locked();
        this.colorIndex = detectColorIndex();
    }

    private int detectColorIndex() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            BlockState st = mc.level.getBlockState(targetPos);
            ArcGlowColor glow = null;
            if (st.getBlock() instanceof ArcRibbonGlassBlock) {
                glow = st.getValue(ArcRibbonGlassBlock.COLOR);
            } else if (st.getBlock() instanceof ArcRibbonPaneBlock) {
                glow = st.getValue(ArcRibbonPaneBlock.COLOR);
            }
            if (glow != null) {
                for (int i = 0; i < DYE_NAMES.length; i++) {
                    if (DYE_NAMES[i].equals(glow.id())) {
                        return i;
                    }
                }
            }
        }
        return 9;
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft() + 10;
        int w = PANEL_W - 20;
        int y = panelTop() + 24;

        addRenderableWidget(new SectionHeader(x, y, w, Component.literal("Style")));
        y += SectionHeader.HEIGHT + 2;
        List<Component> styleOptions = Arrays.stream(ArcForcefieldStyle.values())
                .map(s -> (Component) Component.literal(s.label()))
                .toList();
        addRenderableWidget(new Dropdown(
                x, y, w, styleOptions,
                () -> style.ordinal(),
                idx -> {
                    style = ArcForcefieldStyle.values()[idx];
                    pushUpdate(-1);
                },
                Component.literal("Style")
        ));
        y += Dropdown.HEIGHT + 8;

        addRenderableWidget(new SectionHeader(x, y, w, Component.literal("Opacity")));
        y += SectionHeader.HEIGHT + 2;
        addRenderableWidget(new ValueSlider(
                x, y, w, 5, 100,
                () -> opacityPct,
                val -> {
                    opacityPct = val;
                    pushUpdate(-1);
                },
                Component.literal("Opacity")
        ));
        y += ValueSlider.HEIGHT + 8;

        addRenderableWidget(new SectionHeader(x, y, w, Component.literal("Color")));
        y += SectionHeader.HEIGHT + 2;
        addRenderableWidget(new ColorPicker(
                x + (w - 103) / 2, y,
                () -> colorIndex,
                idx -> {
                    colorIndex = idx;
                    pushUpdate(idx);
                },
                Component.literal("Color")
        ));
        y += 28;

        addRenderableWidget(new SectionHeader(x, y, w, Component.literal("Pass-Through")));
        y += SectionHeader.HEIGHT + 2;
        List<Component> accessOptions = Arrays.stream(ArcWindowAccess.values())
                .map(a -> (Component) Component.literal(a.label()))
                .toList();
        addRenderableWidget(new Dropdown(
                x, y, w, accessOptions,
                () -> access.ordinal(),
                idx -> {
                    access = ArcWindowAccess.values()[idx];
                    pushUpdate(-1);
                },
                Component.literal("Pass-Through")
        ));
        y += Dropdown.HEIGHT + 8;

        lockButton = addRenderableWidget(new TextButton(x, y, w, lockLabel(), () -> {
            locked = !locked;
            lockButton.setMessage(lockLabel());
            pushUpdate(-1);
        }));
        y += TextButton.HEIGHT + 8;

        addRenderableWidget(new TextButton(panelLeft() + (PANEL_W - 60) / 2, y, 60, Component.literal("Done"), this::onClose));
    }

    private Component lockLabel() {
        return Component.literal(locked ? "Break Lock: ON" : "Break Lock: OFF");
    }

    private void pushUpdate(int changedColorIdx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && ArcWindowSettings.canEdit(mc.level, targetPos, mc.player)) {
            ArcWindowSettings.previewClientConnected(mc.level, targetPos, style, opacityPct / 100.0F, access, locked,
                    mc.player.getUUID());
        }
        ArcEffectsCompat.sendWindowUpdate(targetPos, style, opacityPct, access, locked, changedColorIdx);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        String pct = opacityPct + "%";
        canvas.text(Component.literal(pct), panelLeft() + PANEL_W - 10 - font.width(pct),
                panelTop() + 24 + SectionHeader.HEIGHT + 2 + Dropdown.HEIGHT + 8, canvas.color(Theme.Color.ACCENT));
    }
}
