package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blockentities.PatternGooBE;
import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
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
import net.minecraft.world.level.block.Block;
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
        helper.setBlock(extraStairsPos, Blocks.STONE_STAIRS);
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
            helper.assertBlockPresent(JDTEBlocks.SAMPLED_STAIRS.get(), stairsPos);
            helper.assertBlockPresent(JDTEBlocks.SAMPLED_STAIRS.get(), extraStairsPos);
        }).thenExecute(() -> {
            var stairs = (SampledStairsBE) helper.getBlockEntity(stairsPos);
            var extra = (SampledStairsBE) helper.getBlockEntity(extraStairsPos);
            var blockState = stairs.getBlockState();
            helper.assertTrue(obsidian.equals(stairs.sample()) && obsidian.equals(extra.sample()),
                    "Each staircase should keep the same material without consuming the sample");
            helper.assertTrue(blockState.getValue(StairBlock.FACING) == Direction.SOUTH
                            && blockState.getValue(StairBlock.HALF) == Half.TOP,
                    "Casting should preserve the blank's orientation and half");
            var drops = Block.getDrops(blockState, level, stairs.getBlockPos(), stairs, null, Items.IRON_PICKAXE.getDefaultInstance());
            helper.assertTrue(drops.size() == 1 && obsidian.equals(drops.getFirst().get(JDTEDataComponents.BUILDING_SAMPLE.get())),
                    "Breaking the stairs should preserve the copied block on the item");

            ItemStack harvested = drops.getFirst();
            helper.setBlock(stairsPos, Blocks.AIR);
            player.setItemInHand(InteractionHand.MAIN_HAND, harvested);
            harvested.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(stairs.getBlockPos().below())));
            helper.assertBlockPresent(JDTEBlocks.SAMPLED_STAIRS.get(), stairsPos);
            var replaced = (SampledStairsBE) helper.getBlockEntity(stairsPos);
            helper.assertTrue(obsidian.equals(replaced.sample()), "Placed stairs should restore their sampled texture");
            var goo = (PatternGooBE) helper.getBlockEntity(origin);
            helper.assertTrue(obsidian.equals(goo.sample()), "Pattern Goo should retain its sample for future batches");
        }).thenSucceed();
    }

    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }
}
