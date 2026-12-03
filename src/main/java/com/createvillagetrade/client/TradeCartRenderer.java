package com.createvillagetrade.client;

import com.createvillagetrade.entity.TradeCartEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Этап 7.2: вид торговой повозки.
 * Собирается из блоков: деревянный корпус, 4 катящихся колеса, большие шестерни по бортам,
 * медные трубы и дымоход. Детали берутся из Create, если он есть; иначе — ванильный фолбэк.
 */
public class TradeCartRenderer extends EntityRenderer<TradeCartEntity> {
    private final BlockRenderDispatcher dispatcher;

    private final BlockState body = Blocks.OAK_PLANKS.defaultBlockState();
    private final BlockState frame = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private final BlockState copper = state("create:copper_casing", Blocks.COPPER_BLOCK.defaultBlockState());
    private final BlockState pipe = state("create:fluid_pipe", Blocks.COPPER_BLOCK.defaultBlockState());
    private final BlockState bigCog = state("create:large_cogwheel", Blocks.DARK_OAK_PLANKS.defaultBlockState());
    private final BlockState wheel = state("create:cogwheel", Blocks.OAK_PLANKS.defaultBlockState());

    public TradeCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.dispatcher = context.getBlockRenderDispatcher();
    }

    private static BlockState state(String id, BlockState fallback) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        if (block == null || block == Blocks.AIR) return fallback;
        return block.defaultBlockState();
    }

    @Override
    public ResourceLocation getTextureLocation(TradeCartEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(TradeCartEntity cart, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        float spin = (cart.tickCount + partialTick) * 22.0F;

        // корпус и рама
        part(pose, buffers, packedLight, body, 0.0F, 0.95F, 0.0F, 1.25F, 0.72F, 0.85F);
        part(pose, buffers, packedLight, frame, 0.0F, 0.58F, 0.0F, 1.35F, 0.14F, 0.95F);
        part(pose, buffers, packedLight, frame, 0.0F, 1.32F, 0.0F, 1.30F, 0.10F, 0.90F);

        // четыре катящихся колеса
        wheelPart(pose, buffers, packedLight, -0.62F, 0.38F, 0.46F, spin);
        wheelPart(pose, buffers, packedLight, 0.62F, 0.38F, 0.46F, spin);
        wheelPart(pose, buffers, packedLight, -0.62F, 0.38F, -0.46F, spin);
        wheelPart(pose, buffers, packedLight, 0.62F, 0.38F, -0.46F, spin);

        // большие шестерни по левому борту
        sideCogPart(pose, buffers, packedLight, -0.70F, 1.00F, 0.18F);
        sideCogPart(pose, buffers, packedLight, -0.70F, 1.00F, -0.32F);

        // медные трубы и дымоход сверху
        pipePart(pose, buffers, packedLight, 0.36F, 1.52F, 0.22F, 1.15F);
        pipePart(pose, buffers, packedLight, 0.36F, 1.52F, -0.06F, 1.15F);
        pipePart(pose, buffers, packedLight, 0.16F, 1.42F, 0.08F, 0.0F);
        part(pose, buffers, packedLight, copper, 0.36F, 1.30F, 0.08F, 0.30F, 0.22F, 0.50F);
        pipePart(pose, buffers, packedLight, 0.36F, 1.85F, 0.08F, 1.9F);
    }

    private void part(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                      float x, float y, float z, float sx, float sy, float sz) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(sx, sy, sz);
        pose.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void wheelPart(PoseStack pose, MultiBufferSource buffers, int light,
                           float x, float y, float z, float spin) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(0.62F, 0.62F, 0.62F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.renderSingleBlock(wheel, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void sideCogPart(PoseStack pose, MultiBufferSource buffers, int light, float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        pose.scale(1.0F, 1.0F, 1.0F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.renderSingleBlock(bigCog, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void pipePart(PoseStack pose, MultiBufferSource buffers, int light,
                          float x, float y, float z, float scaleY) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(0.34F, Math.max(0.12F, scaleY * 0.34F), 0.34F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        dispatcher.renderSingleBlock(pipe, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
