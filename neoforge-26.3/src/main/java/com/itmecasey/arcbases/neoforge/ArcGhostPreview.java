package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcFacingBlock;
import com.itmecasey.arcbases.block.ArcFloorHatchBlock;
import com.itmecasey.arcbases.block.ArcJerseyBarrierBlock;
import com.itmecasey.arcbases.block.ArcPlacementRotation;
import com.itmecasey.arcbases.block.ArcRampBlock;
import com.itmecasey.arcbases.block.ArcRibbonGlassBlock;
import com.itmecasey.arcbases.block.ArcRibbonPaneBlock;
import com.itmecasey.arcbases.block.ArcSandbagBlock;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
// core-bypass: temporary until shared ghost preview + rotate key move into BarelyCore
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * Renders a TRUE semi-transparent ghost preview of the actual 3D block model
 * with per-BlockState caching so building incurs near-zero per-frame GC overhead.
 */
public final class ArcGhostPreview {
    // core-bypass: temporary until shared ghost preview + rotate key move into BarelyCore
    private static final KeyMapping ROTATE_KEY = new KeyMapping(
            "key.arcbases.rotate",
            InputConstants.KEY_R,
            KeyMapping.Category.MISC
    );
    private static final float GHOST_ALPHA = 0.45F;
    private static final Direction[] DIRS = Direction.values();
    private static final QuadInstance GHOST_QUAD = createGhostQuad();
    private static final Map<BlockState, CachedPreview> CACHE = new IdentityHashMap<>();
    private static boolean rotateWasDown;

    private record CachedPreview(List<BlockStateModelPart> parts, float arrowY) {
    }

    private static QuadInstance createGhostQuad() {
        QuadInstance qi = new QuadInstance();
        qi.setColor(0x72B8E6FF);
        qi.setLightCoords(0x00F000F0);
        qi.setOverlayCoords(OverlayTexture.NO_OVERLAY);
        return qi;
    }

    private ArcGhostPreview() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ArcGhostPreview::onRegisterKeys);
        // core-bypass: SubmitCustomGeometryEvent has no BarelyCore hook yet
        NeoForge.EVENT_BUS.addListener(ArcGhostPreview::onSubmitGeometry);
    }

    // core-bypass: temporary until shared ghost preview + rotate key move into BarelyCore
    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ROTATE_KEY);
    }

    @SuppressWarnings("deprecation")
    private static CachedPreview getPreview(Minecraft mc, BlockState state, BlockPos pos) {
        CachedPreview cached = CACHE.get(state);
        if (cached != null) {
            return cached;
        }
        BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        List<AABB> boxes = state.getShape(mc.level, pos, CollisionContext.of(mc.player)).toAabbs();
        double maxY = 1.0;
        if (!boxes.isEmpty()) {
            maxY = 0.0;
            for (int i = 0; i < boxes.size(); i++) {
                double by = boxes.get(i).maxY;
                if (by > maxY) {
                    maxY = by;
                }
            }
        }
        cached = new CachedPreview(List.copyOf(parts), (float) maxY + 0.04F);
        CACHE.put(state, cached);
        return cached;
    }

    private static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        boolean down = ROTATE_KEY.isDown();
        boolean pressed = down && !rotateWasDown;
        rotateWasDown = down;

        if (!mc.mouseHandler.isMouseGrabbed() || !mc.isWindowActive() || mc.player == null || mc.level == null
                || mc.player.isSpectator()) {
            return;
        }
        ItemStack stack = mc.player.getMainHandItem();
        BlockItem held = null;
        if (stack.getItem() instanceof BlockItem bi && isPreviewable(bi.getBlock())) {
            held = bi;
        } else if (stack.isEmpty()) {
            ItemStack off = mc.player.getOffhandItem();
            if (off.getItem() instanceof BlockItem offBi && isPreviewable(offBi.getBlock())) {
                stack = off;
                held = offBi;
            }
        }
        if (held == null) {
            return;
        }
        Block block = held.getBlock();
        boolean rotatable = isRotatable(block);
        if (pressed && rotatable) {
            ArcPlacementRotation.step(mc.player.isShiftKeyDown() ? 3 : 1);
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        Direction face = hit.getDirection();
        BlockPos pos = hit.getBlockPos().relative(face);
        if (!mc.player.mayUseItemAt(pos, face, stack)) {
            return;
        }
        Direction base = face.getAxis().isHorizontal() ? face : mc.player.getDirection().getOpposite();
        Direction facing = ArcPlacementRotation.apply(base);
        BlockState state = block.defaultBlockState();
        if (block instanceof ArcFacingBlock) {
            state = state.setValue(ArcFacingBlock.FACING, facing);
        } else if (block instanceof ArcRampBlock) {
            state = state.setValue(ArcRampBlock.FACING, facing);
        } else if (block instanceof ArcFloorHatchBlock) {
            state = state.setValue(ArcFloorHatchBlock.FACING, facing);
        } else if (block instanceof ArcElectricDoorBlock) {
            state = state.setValue(ArcElectricDoorBlock.FACING, facing);
        } else if (block instanceof ArcRibbonPaneBlock) {
            Direction.Axis axis = null;
            BlockState clickedState = mc.level.getBlockState(hit.getBlockPos());
            if (clickedState.is(block)) {
                axis = clickedState.getValue(ArcRibbonPaneBlock.AXIS);
            }
            if (axis == null) {
                for (Direction d : DIRS) {
                    BlockState ns = mc.level.getBlockState(pos.relative(d));
                    if (ns.is(block)) {
                        axis = ns.getValue(ArcRibbonPaneBlock.AXIS);
                        break;
                    }
                }
            }
            if (axis == null) {
                int rot = ArcPlacementRotation.getTurns();
                if (rot == 1) {
                    axis = Direction.Axis.X;
                } else if (rot == 2) {
                    axis = Direction.Axis.Z;
                } else if (rot == 3) {
                    axis = Direction.Axis.Y;
                } else if (Math.abs(mc.player.getXRot()) > 45.0F) {
                    axis = Direction.Axis.Y;
                } else {
                    axis = facing.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
                }
            }
            state = state.setValue(ArcRibbonPaneBlock.AXIS, axis);
        }

        CachedPreview preview = getPreview(mc, state, pos);
        if (preview.parts.isEmpty()) {
            return;
        }
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poses = event.getPoseStack();

        poses.pushPose();
        poses.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);

        event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.translucentMovingBlock(), (pose, vc) -> {
            VertexConsumer ghostVc = new GhostAlphaConsumer(vc, GHOST_ALPHA);
            List<BlockStateModelPart> parts = preview.parts;
            for (int p = 0; p < parts.size(); p++) {
                BlockStateModelPart part = parts.get(p);
                for (int i = 0; i < DIRS.length; i++) {
                    var quads = part.getQuads(DIRS[i]);
                    for (int q = 0; q < quads.size(); q++) {
                        ghostVc.putBakedQuad(pose, quads.get(q), GHOST_QUAD);
                    }
                }
                var quads = part.getQuads(null);
                for (int q = 0; q < quads.size(); q++) {
                    ghostVc.putBakedQuad(pose, quads.get(q), GHOST_QUAD);
                }
            }
        });

        if (rotatable) {
            final Direction arrowDir = facing;
            final float arrowY = preview.arrowY;
            event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.lightning(), (pose, vc) -> {
                drawArrow(vc, pose.pose(), arrowDir, arrowY);
            });
        }
        poses.popPose();
    }

    private static boolean isRotatable(Block block) {
        return block instanceof ArcFacingBlock
                || block instanceof ArcRampBlock
                || block instanceof ArcFloorHatchBlock
                || block instanceof ArcElectricDoorBlock
                || block instanceof ArcRibbonPaneBlock;
    }

    private static boolean isPreviewable(Block block) {
        return isRotatable(block)
                || block instanceof ArcJerseyBarrierBlock
                || block instanceof ArcCoverBarricadeBlock
                || block instanceof ArcSandbagBlock
                || block instanceof ArcRibbonGlassBlock
                || block instanceof ArcRibbonPaneBlock;
    }

    private static void drawArrow(VertexConsumer vc, Matrix4f mat, Direction forward, float y) {
        Direction side = forward.getClockWise();
        arrowQuad(vc, mat, forward, side, y, -0.28F, 0.05F, 0.05F, 0.05F);
        arrowQuad(vc, mat, forward, side, y, 0.05F, 0.16F, 0.34F, 0.0F);
    }

    private static void arrowQuad(VertexConsumer vc, Matrix4f mat, Direction forward, Direction side, float y,
                                  float from, float fromHalf, float to, float toHalf) {
        float fx = forward.getStepX(), fz = forward.getStepZ();
        float sx = side.getStepX(), sz = side.getStepZ();
        // Front face
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, from, -fromHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, to, -toHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, to, toHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, from, fromHalf);
        // Back face
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, from, fromHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, to, toHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, to, -toHalf);
        emitArrowVert(vc, mat, fx, fz, sx, sz, y, from, -fromHalf);
    }

    private static void emitArrowVert(VertexConsumer vc, Matrix4f mat, float fx, float fz, float sx, float sz,
                                      float y, float along, float across) {
        vc.addVertex(mat, 0.5F + fx * along + sx * across, y, 0.5F + fz * along + sz * across)
                .setColor(255, 245, 190, 230);
    }

    private static final class GhostAlphaConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final int alpha;

        GhostAlphaConsumer(VertexConsumer delegate, float alpha) {
            this.delegate = delegate;
            this.alpha = Math.max(16, Math.min(255, Math.round(alpha * 255.0F)));
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { delegate.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { delegate.setColor(r, g, b, Math.min(a, alpha)); return this; }
        @Override public VertexConsumer setColor(int argb) {
            int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF, a = (argb >>> 24) & 0xFF;
            delegate.setColor(r, g, b, Math.min(a, alpha));
            return this;
        }
        @Override public VertexConsumer setUv(float u, float v) { delegate.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { delegate.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { delegate.setUv2(u, v); return this; }
        @Override public VertexConsumer setUv3(float u, float v) { delegate.setUv3(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { delegate.setNormal(x, y, z); return this; }
        @Override public VertexConsumer setLineWidth(float width) { delegate.setLineWidth(width); return this; }
    }
}
