package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blockentities.PatternGooBE;
import com.jdte.common.blocks.CamouflageData;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class PatternGooGameTests {
    private PatternGooGameTests() {
    }

    @GameTest(template = "solar_empty", timeoutTicks = 260)
    public static void patternGooBatchesObsidianStairsAndRetainsMaterial(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var origin = new BlockPos(1, 1, 1);
        var materialPos = origin.south();
        var stairsPos = origin.east();
        var extraStairsPos = origin.west();
        helper.setBlock(origin, JDTEBlocks.PATTERN_GOO.get());
        helper.setBlock(materialPos, Blocks.OBSIDIAN);
        helper.setBlock(stairsPos.below(), Blocks.STONE);
        helper.setBlock(stairsPos, Blocks.STONE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP));
        helper.setBlock(extraStairsPos, Blocks.CHEST);
        var chest = helper.getBlockEntity(extraStairsPos);
        ItemStack sampler = JDTEItems.BLOCK_SAMPLER.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, sampler);
        sampler.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper.absolutePos(materialPos))));
        var obsidian = ResourceLocation.withDefaultNamespace("obsidian");
        helper.assertTrue(obsidian.equals(sampler.get(JDTEDataComponents.BUILDING_SAMPLE.get())),
                "The sampler should record the original obsidian block");
        var pos = helper.absolutePos(origin);
        var hit = hit(pos);
        level.getBlockState(pos).useItemOn(sampler, level, player, InteractionHand.MAIN_HAND, hit);
        ItemStack food = Items.NETHER_WART.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        level.getBlockState(pos).useItemOn(food, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(food.isEmpty(), "Pattern Goo should use the second tier's food");
        helper.startSequence().thenWaitUntil(() -> {
            for (var local : List.of(stairsPos, extraStairsPos)) {
                var painted = helper.absolutePos(local);
                helper.assertTrue(obsidian.equals(CamouflageData.at(level.getChunkAt(painted), painted)),
                        "Both hosts must carry the sampled material");
            }
        }).thenExecute(() -> {
            helper.assertBlockPresent(Blocks.STONE_STAIRS, stairsPos);
            helper.assertTrue(chest == helper.getBlockEntity(extraStairsPos), "Camouflage must preserve the existing chest");
            helper.setBlock(extraStairsPos, Blocks.STONE);
            var cleared = helper.absolutePos(extraStairsPos);
            helper.assertTrue(CamouflageData.at(level.getChunkAt(cleared), cleared) == null, "Replacement clears paint");
            var goo = (PatternGooBE) helper.getBlockEntity(origin);
            helper.assertTrue(obsidian.equals(goo.sample()), "Pattern Goo should retain its sample for future batches");
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 240)
    public static void restoreBothForms(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = new BlockPos(1, 1, 1);
        var material = ResourceLocation.withDefaultNamespace("gold_block");
        helper.setBlock(origin, JDTEBlocks.PATTERN_RESTORE_GOO.get().defaultBlockState()
                .setValue(com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base.ALIVE, true));
        helper.setBlock(origin.east(), Blocks.CHEST);
        helper.setBlock(origin.west(), Blocks.STONE_STAIRS);
        var chest = helper.getBlockEntity(origin.east());
        var a = helper.absolutePos(origin.east());
        var b = helper.absolutePos(origin.west());
        CamouflageData.paint(level.getChunkAt(a), a, material);
        helper.runAfterDelay(35, () -> helper.assertTrue(material.equals(CamouflageData.at(level.getChunkAt(a),a)),
                "Solid should still be spreading"));
        helper.runAfterDelay(190, () -> {
            helper.assertTrue(CamouflageData.at(level.getChunkAt(a),a) == null, "Solid must clear chest");
            helper.assertTrue(helper.getBlockEntity(origin.east()) == chest, "Keep original block entity");
            helper.setBlock(origin, Blocks.STONE);
            CamouflageData.paint(level.getChunkAt(b), b, material);
            helper.setBlock(origin.west().above(), com.jdte.common.fluid.GooFluid.PATTERN_RESTORE.block.get());
        });
        helper.runAfterDelay(225, () -> {
            helper.assertTrue(CamouflageData.at(level.getChunkAt(b),b) == null, "Fluid must clear stairs on contact");
            helper.assertBlockPresent(Blocks.STONE_STAIRS, origin.west());
            helper.succeed();
        });
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }
}
