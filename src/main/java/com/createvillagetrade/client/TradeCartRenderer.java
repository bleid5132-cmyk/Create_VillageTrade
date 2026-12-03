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
 *
 * ВАЖНО про масштаб: элементы JSON-модели заданы в единицах 1/16 блока, т.е. модель
 * 16 юнитов длиной уже равна 1 блоку. Поэтому масштаб 0.125 даёт повозку длиной 2 блока
 * (16 * 0.125 = 2), а не 0.115 «пикселя на блок».
 */
public class TradeCartRenderer extends EntityRenderer<TradeCartEntity> {
    /** Масштаб модели: 16 юнитов = 1 блок, 0.125 = 2 блока в длину. */
    private static final float SCALE = 0.125F;

    /** Радиус колеса в юнитах модели (обод до 5 юнитов) → 0.625 блока. */
    private static final float WHEEL_RADIUS = 0.625F;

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

        // Корпус: модель в осях X 0..10, Y 3..11.5, Z 0..16 — центрируем по X и Z.
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-5.0F, 0.0F, -8.0F);
        dispatcher.renderSingleBlock(body, pose, buffers, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // Колёса: по бокам от корпуса, по осям (z = ±3.5 юнита от центра).
        float wheelX = 0.68F;
        float wheelZ = 0.45F;
        wheelAt(pose, buffers, packedLight, -wheelX, WHEEL_RADIUS, -wheelZ, spin);
        wheelAt(pose, buffers, packedLight, wheelX, WHEEL_RADIUS, -wheelZ, spin);
        wheelAt(pose, buffers, packedLight, -wheelX, WHEEL_RADIUS, wheelZ, spin);
        wheelAt(pose, buffers, packedLight, wheelX, WHEEL_RADIUS, wheelZ, spin);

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
