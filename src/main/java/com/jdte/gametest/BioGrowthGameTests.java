package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blocks.BioPodBlock;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class BioGrowthGameTests {
    private BioGrowthGameTests() {
    }

    @GameTest(template = "solar_empty", timeoutTicks = 880)
    public static void blueSheepGrowsBlueWoolAndKeepsItsSample(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos localMother = new BlockPos(1, 1, 1);
        BlockPos localPod = localMother.above();
        BlockPos motherPos = helper.absolutePos(localMother);
        BlockPos podPos = helper.absolutePos(localPod);
        helper.setBlock(localMother, JDTEBlocks.BIO_MOTHER_ROCK.get());
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                helper.setBlock(localMother.relative(side), Blocks.STONE);
            }
        }
        var sheep = EntityType.SHEEP.create(level);
        helper.assertTrue(sheep != null, "The sheep should be available");
        sheep.setColor(DyeColor.BLUE);
        var sampler = JDTEItems.CREATURE_SAMPLER.get();
        var stack = new ItemStack(sampler);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        sampler.interactLivingEntity(stack, player, sheep, InteractionHand.MAIN_HAND);
        var sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
        helper.assertTrue(sample != null && sample.color().orElse(null) == DyeColor.BLUE,
                "Sampling should keep the sheep's blue wool variant");
        var hit = new BlockHitResult(Vec3.atCenterOf(motherPos).add(0, 0.5, 0), Direction.UP, motherPos, false);
        level.getBlockState(motherPos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertBlockPresent(JDTEBlocks.BIO_POD.get(), localPod);
            var state = level.getBlockState(podPos);
            helper.assertTrue(state.getValue(BioPodBlock.AGE) == BioPodBlock.MATURE_AGE
                            && state.getValue(BioPodBlock.FIBROUS),
                    "The blue sheep sample should grow a mature fiber pod");
        }).thenExecute(() -> {
            var drops = Block.getDrops(level.getBlockState(podPos), level, podPos, null);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Items.BLUE_WOOL),
                    "A fiber pod should drop wool matching the sampled sheep");
            var mother = helper.getBlockEntity(localMother);
            var motherDrops = Block.getDrops(mother.getBlockState(), level, motherPos, mother, null,
                    new ItemStack(Items.IRON_PICKAXE));
            var harvested = motherDrops.getFirst();
            helper.assertTrue(sample.equals(harvested.get(JDTEDataComponents.ENTITY_SAMPLE.get())),
                    "The harvested mother rock should remember the species and color");
            helper.setBlock(localMother, Blocks.AIR);
            helper.assertBlockNotPresent(JDTEBlocks.BIO_POD.get(), localPod);
            player.setItemInHand(InteractionHand.MAIN_HAND, harvested);
            var base = motherPos.below();
            harvested.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(base).add(0, 0.5, 0), Direction.UP, base, false)));
            helper.assertTrue(helper.getBlockEntity(localMother) instanceof BioMotherRockBE placed
                            && sample.equals(placed.sample()),
                    "Placing the mother rock again should restore the saved sample");
        }).thenSucceed();
    }
}
