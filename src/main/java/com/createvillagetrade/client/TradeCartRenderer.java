package com.createvillagetrade.client;

import com.createvillagetrade.ModContent;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Этап 7.2: рендер торговой повозки по собственным JSON-моделям.
 * Корпус — модель cart_body (открытый ящик на оглоблях), колёса — модель cart_wheel
 * (фасетный обод, спицы, ступица) в четырёх точках, с вращением при движении.
 */
public class TradeCartRenderer extends EntityRenderer<TradeCartEntity> {
    /** 16 юнитов модели = 1.84 блока.**/
    private static final float SCALE = 0.115F;

    private final BlockRenderDispatcher dispatcher;
    private final BlockState body;
    private final BlockState wheel;

    public TradeCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.dispatcher = context.getBlockRenderDispatcher();
        this.body = ModContent.CART_BODY.get().defaultBlockState();
        this.wheel = ModContent.CART_WHEEL.get().defaultBlockState();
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

        // корпус: модель построена в осях X 0..10, Y 3..11.5, Z 0..16 — центрируем
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-5.0F, 0.0F, -8.0F);
        dispatcher.renderSingleBlock(body, pose, buffers, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // колёса: модель центрирована в нуле, радиус обода ~4.4 юнита
        wheelAt(pose, buffers, packedLight, -0.62F, 0.46F, -0.58F, spin);
        wheelAt(pose, buffers, packedLight, 0.62F, 0.46F, -0.58F, spin);
        wheelAt(pose, buffers, packedLight, -0.62F, 0.46F, 0.58F, spin);
        wheelAt(pose, buffers, packedLight, 0.62F, 0.46F, 0.58F, spin);

        pose.popPose();
    }

    private void wheelAt(PoseStack pose, MultiBufferSource buffers, int light,
                         float x, float y, float z, float spin) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(SCALE, SCALE, SCALE);
        pose.mulPose(Axis.XP.rotationDegrees(spin));
        dispatcher.renderSingleBlock(wheel, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
