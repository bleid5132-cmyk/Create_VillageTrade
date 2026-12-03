package com.createvillagetrade.client;

import com.createvillagetrade.entity.TradeCartEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Этап 7.2: модель торговой повозки — открытый деревянный ящик на четырёх колёсах:
 * каменный обод (cobbled deepslate), деревянные спицы крестом, тёмная ступица,
 * продольные балки-оглобли и деревянные оси. Колёса крутятся при движении.
 */
public class TradeCartRenderer extends EntityRenderer<TradeCartEntity> {
    private static final float RING_RADIUS = 0.40F;
    private static final int RING_SEGMENTS = 12;

    private final BlockRenderDispatcher dispatcher;

    private final BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
    private final BlockState darkWood = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private final BlockState tyre = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
    private final BlockState spoke = Blocks.STRIPPED_OAK_LOG.defaultBlockState();
    private final BlockState hub = Blocks.DEEPSLATE.defaultBlockState();

    public TradeCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.dispatcher = context.getBlockRenderDispatcher();
    }

    @Override
    public ResourceLocation getTextureLocation(TradeCartEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(TradeCartEntity cart, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float spin = (cart.tickCount + partialTick) * 16.0F;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-cart.getYRot()));

        // днище ящика
        cube(pose, buffers, packedLight, planks, 0.0F, 0.68F, 0.0F, 1.12F, 0.12F, 1.70F);

        // продольные стенки (вдоль Z)
        cube(pose, buffers, packedLight, planks, -0.56F, 1.00F, 0.0F, 0.12F, 0.54F, 1.70F);
        cube(pose, buffers, packedLight, planks, 0.56F, 1.00F, 0.0F, 0.12F, 0.54F, 1.70F);

        // торцевые стенки (вдоль X)
        cube(pose, buffers, packedLight, planks, 0.0F, 1.00F, -0.85F, 1.12F, 0.54F, 0.12F);
        cube(pose, buffers, packedLight, planks, 0.0F, 1.00F, 0.85F, 1.12F, 0.54F, 0.12F);

        // угловые стойки
        for (float sx : new float[]{-0.56F, 0.56F}) {
            for (float sz : new float[]{-0.85F, 0.85F}) {
                cube(pose, buffers, packedLight, darkWood, sx, 1.00F, sz, 0.18F, 0.64F, 0.18F);
            }
        }

        // продольные балки-оглобли по бокам
        cube(pose, buffers, packedLight, darkWood, -0.66F, 0.50F, 0.0F, 0.14F, 0.14F, 1.92F);
        cube(pose, buffers, packedLight, darkWood, 0.66F, 0.50F, 0.0F, 0.14F, 0.14F, 1.92F);

        // оси
        cube(pose, buffers, packedLight, darkWood, 0.0F, 0.45F, -0.60F, 1.34F, 0.10F, 0.10F);
        cube(pose, buffers, packedLight, darkWood, 0.0F, 0.45F, 0.60F, 1.34F, 0.10F, 0.10F);

        // четыре колеса
        wheel(pose, buffers, packedLight, -0.68F, 0.45F, -0.60F, spin);
        wheel(pose, buffers, packedLight, 0.68F, 0.45F, -0.60F, spin);
        wheel(pose, buffers, packedLight, -0.68F, 0.45F, 0.60F, spin);
        wheel(pose, buffers, packedLight, 0.68F, 0.45F, 0.60F, spin);

        pose.popPose();
    }

    private void wheel(PoseStack pose, MultiBufferSource buffers, int light, float x, float y, float z, float spin) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.XP.rotationDegrees(spin));

        // каменный обод из сегментов
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double ang = Math.PI * 2.0 * i / RING_SEGMENTS;
            float py = (float) (Math.cos(ang) * RING_RADIUS);
            float pz = (float) (Math.sin(ang) * RING_RADIUS);
            cube(pose, buffers, light, tyre, 0.0F, py, pz, 0.22F, 0.28F, 0.28F);
        }

        // деревянные спицы крестом
        cube(pose, buffers, light, spoke, 0.0F, 0.0F, 0.0F, 0.14F, 0.64F, 0.10F);
        cube(pose, buffers, light, spoke, 0.0F, 0.0F, 0.0F, 0.14F, 0.10F, 0.64F);

        // ступица
        cube(pose, buffers, light, hub, 0.0F, 0.0F, 0.0F, 0.28F, 0.22F, 0.22F);

        pose.popPose();
    }

    private void cube(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                      float x, float y, float z, float sx, float sy, float sz) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(sx, sy, sz);
        pose.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
