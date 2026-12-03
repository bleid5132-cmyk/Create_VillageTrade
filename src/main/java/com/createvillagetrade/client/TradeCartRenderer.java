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
 * ОРИЕНТИРЫ (чтобы не путаться с масштабом):
 *   • Блок-модель в JSON уже нормализована: 16 юнитов = 1.0 в пространстве модели (1 блок).
 *   • Поэтому корпус (16 юнитов в длину) при SCALE = 2.0 становится 2 блока в длину.
 *   • Центровка делается в единицах модели: 5 юнитов = 0.3125, 8 юнитов = 0.5.
 *   • Колесо: радиус 5 юнитов => 0.625 блока, поэтому центр колеса по Y = 0.625.
 */
public class TradeCartRenderer extends EntityRenderer<TradeCartEntity> {
    /** 1.0 = 1 блок на 16 юнитов модели; 2.0 = повозка длиной 2 блока. */
    private static final float SCALE = 2.0F;

    /** Радиус колеса в блоках (5 юнитов * SCALE / 16). */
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

        // Корпус: центрируем относительно сущности (в единицах модели: X 5, Z 8)
        pose.pushPose();
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.3125F, 0.0F, -0.5F);
        dispatcher.renderSingleBlock(body, pose, buffers, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();

        // Колёса по бокам корпуса, центры на уровне радиуса (стоят на земле)
        float wheelX = 0.70F;
        float wheelZ = 0.44F;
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
