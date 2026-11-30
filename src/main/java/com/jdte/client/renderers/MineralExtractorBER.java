package com.jdte.client.renderers;

import com.jdte.JDTE;
import com.jdte.common.blockentities.LargeMineralExtractorBE;
import com.jdte.common.blockentities.MineralExtractorBE;
import com.jdte.common.blocks.LargeMineralExtractorPartBlock;
import com.jdte.common.blocks.LargeMineralExtractorStructure;
import com.jdte.common.blocks.MineralExtractorBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

public final class MineralExtractorBER implements BlockEntityRenderer<MineralExtractorBE> {
    private static final float CORE_WIDTH = 0.375F;
    private static final float CORE_HEIGHT = 0.3125F;
    private static final float ROTATION_SPEED = 2.0F;
    private static final float DRILL_SPEED = 9.0F;

    /** Standalone drill models, registered in {@code JDTEClientSetup.registerAdditionalModels}. */
    public static final ModelResourceLocation DRILL_BODY = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "block/large_mineral_extractor_bit"));
    public static final ModelResourceLocation DRILL_GLOW = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(JDTE.MODID, "block/large_mineral_extractor_bit_glow"));

    public MineralExtractorBER(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MineralExtractorBE extractor, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (extractor.getLevel() == null) return;
        if (extractor instanceof LargeMineralExtractorBE large) {
            renderDrill(large, partialTick, poseStack, buffers, packedLight, packedOverlay);
            return;
        }
        Direction facing = extractor.getBlockState().getValue(BlockStateProperties.FACING);
        float angle = (extractor.getLevel().getGameTime() + partialTick) * ROTATION_SPEED % 360.0F;
        Direction horizontal = extractor.getBlockState().getValue(MineralExtractorBlock.HORIZONTAL_FACING);
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        orientFromUp(poseStack, facing, horizontal);
        poseStack.translate(0.0D, 0.03125D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        poseStack.scale(CORE_WIDTH, CORE_HEIGHT, CORE_WIDTH);
        poseStack.translate(-0.5D, -0.5D, -0.5D);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(), poseStack, buffers, packedLight, packedOverlay);
        poseStack.popPose();
    }

    /**
     * The drill sits in the structure's centre cell. It spins and its energy rings glow only
     * while the parts show the (debounced) running overlay, so it never flickers with short stalls.
     */
    private static void renderDrill(LargeMineralExtractorBE extractor, float partialTick, PoseStack poseStack,
                                    MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Direction facing = LargeMineralExtractorStructure.horizontalFacing(extractor.getBlockState());
        BlockPos centre = LargeMineralExtractorStructure.position(extractor.getBlockPos(), facing, 0, 1, 0);
        BlockState centreState = extractor.getLevel().getBlockState(centre);
        boolean running = centreState.hasProperty(LargeMineralExtractorPartBlock.RUNNING)
                && centreState.getValue(LargeMineralExtractorPartBlock.RUNNING);
        float angle = running ? (extractor.getLevel().getGameTime() % 40L + partialTick) * DRILL_SPEED : 0.0F;

        var modelManager = Minecraft.getInstance().getModelManager();
        var blockRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        Direction back = facing.getOpposite();
        poseStack.pushPose();
        poseStack.translate(back.getStepX() + 0.5D, 0.0D, back.getStepZ() + 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        poseStack.translate(-0.5D, 0.0D, -0.5D);
        int light = Math.max(packedLight, LightTexture.pack(10, 10));
        BakedModel body = modelManager.getModel(DRILL_BODY);
        blockRenderer.renderModel(poseStack.last(), buffers.getBuffer(Sheets.solidBlockSheet()), null, body,
                1.0F, 1.0F, 1.0F, light, packedOverlay);
        BakedModel glow = modelManager.getModel(DRILL_GLOW);
        float g = running ? 1.0F : 0.35F;
        blockRenderer.renderModel(poseStack.last(), buffers.getBuffer(Sheets.solidBlockSheet()), null, glow,
                g, g, g, running ? LightTexture.FULL_BRIGHT : light, packedOverlay);
        poseStack.popPose();
    }

    private static void orientFromUp(PoseStack poseStack, Direction facing, Direction horizontal) {
        if (!facing.getAxis().isHorizontal()) {
            // 与 blockstate 的 y 旋转保持一致，模型控制器基准位于 west 面。
            int index = Math.floorMod(horizontal.get2DDataValue() - 1, 4);
            poseStack.mulPose(Axis.YP.rotationDegrees(index * 90.0F));
            if (facing == Direction.DOWN) poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            return;
        }
        switch (facing) {
            case NORTH -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            case SOUTH -> {
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case WEST -> {
                poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case EAST -> {
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case UP, DOWN -> { }
        }
    }

    @Override
    public AABB getRenderBoundingBox(MineralExtractorBE extractor) {
        return extractor instanceof LargeMineralExtractorBE
                ? new AABB(extractor.getBlockPos()).inflate(1.0D, 1.0D, 1.0D).expandTowards(0.0D, 1.0D, 0.0D)
                : new AABB(extractor.getBlockPos());
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
