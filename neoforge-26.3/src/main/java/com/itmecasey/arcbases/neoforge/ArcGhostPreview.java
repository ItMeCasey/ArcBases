package com.itmecasey.arcbases.neoforge;

import com.itmecasey.arcbases.block.ArcCoverBarricadeBlock;
import com.itmecasey.arcbases.block.ArcElectricDoorBlock;
import com.itmecasey.arcbases.block.ArcFacingBlock;
import com.itmecasey.arcbases.block.ArcFloorHatchBlock;
import com.itmecasey.arcbases.block.ArcJerseyBarrierBlock;
import com.itmecasey.arcbases.block.ArcPlacementRotation;
import com.itmecasey.arcbases.block.ArcRampBlock;
import com.itmecasey.arcbases.block.ArcSandbagBlock;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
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
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * Renders a TRUE semi-transparent ghost preview of the actual 3D block model
 * by copying every quad with reduced alpha (so you see cleanly through it!),
 * plus a bright directional arrow for rotatable blocks.
 * Press R (or Shift+R) to rotate 90 degrees; placement always matches the preview.
 */
public final class ArcGhostPreview {
    private static final KeyMapping ROTATE_KEY = new KeyMapping(
            "key.arcbases.rotate",
            InputConstants.KEY_R,
            KeyMapping.Category.MISC
    );
    private static final float GHOST_ALPHA = 0.45F;
    private static boolean rotateWasDown;

    private ArcGhostPreview() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ArcGhostPreview::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(ArcGhostPreview::onSubmitGeometry);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ROTATE_KEY);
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
        }

        BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(42L), parts);
        if (parts.isEmpty()) {
            return;
        }

        List<AABB> boxes = state.getShape(mc.level, pos, CollisionContext.of(mc.player)).toAabbs();
        final float arrowY = (float) (boxes.isEmpty() ? 1.0 : boxes.stream().mapToDouble(b -> b.maxY).max().orElse(1.0)) + 0.04f;
        final Direction arrowDir = facing;
        final boolean showArrow = rotatable;
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poses = event.getPoseStack();

        poses.pushPose();
        poses.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);

        // Truly semi-transparent dimmed real 3D model (overrides vertex alpha via QuadInstance + GhostAlphaConsumer!)
        event.getSubmitNodeCollector().submitCustomGeometry(poses, RenderTypes.translucentMovingBlock(), (pose, vc) -> {
            VertexConsumer ghostVc = new GhostAlphaConsumer(vc, GHOST_ALPHA);
            QuadInstance qi = new QuadInstance();
            qi.setColor(0x72B8E6FF);
            qi.setLightCoords(0x00F000F0);
            qi.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            for (BlockStateModelPart part : parts) {
                for (Direction d : Direction.values()) {
                    for (var quad : part.getQuads(d)) {
                        ghostVc.putBakedQuad(pose, quad, qi);
                    }
                }
                for (var quad : part.getQuads(null)) {
                    ghostVc.putBakedQuad(pose, quad, qi);
                }
            }
        });

        if (showArrow) {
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
                || block instanceof ArcElectricDoorBlock;
    }

    private static boolean isPreviewable(Block block) {
        return isRotatable(block)
                || block instanceof ArcJerseyBarrierBlock
                || block instanceof ArcCoverBarricadeBlock
                || block instanceof ArcSandbagBlock;
    }

    private static void drawArrow(VertexConsumer vc, Matrix4f mat, Direction forward, float y) {
        Direction side = forward.getClockWise();
        arrowQuad(vc, mat, forward, side, y, -0.28f, 0.05f, 0.05f, 0.05f);
        arrowQuad(vc, mat, forward, side, y, 0.05f, 0.16f, 0.34f, 0.0f);
    }

    private static void arrowQuad(VertexConsumer vc, Matrix4f mat, Direction forward, Direction side, float y,
                                  float from, float fromHalf, float to, float toHalf) {
        float[][] corners = {{from, -fromHalf}, {to, -toHalf}, {to, toHalf}, {from, fromHalf}};
        for (float[] c : corners) {
            vc.addVertex(mat,
                    0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1],
                    y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1])
                    .setColor(255, 245, 190, 230);
        }
        for (int i = corners.length - 1; i >= 0; i--) {
            float[] c = corners[i];
            vc.addVertex(mat,
                    0.5f + forward.getStepX() * c[0] + side.getStepX() * c[1],
                    y,
                    0.5f + forward.getStepZ() * c[0] + side.getStepZ() * c[1])
                    .setColor(255, 245, 190, 230);
        }
    }

    /** Wraps a VertexConsumer to force semi-transparent alpha on every emitted vertex. */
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
