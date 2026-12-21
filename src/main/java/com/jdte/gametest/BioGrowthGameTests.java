package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blockentities.LifeGooBE;
import com.jdte.common.blocks.BioPodBlock;
import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEFluids;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class BioGrowthGameTests {
    private BioGrowthGameTests() {
    }

    @GameTest(template = "solar_empty")
    public static void lifeGooRequiresContinuousContactAndFullCost(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = new BlockPos(1, 1, 1);
        helper.setBlock(center.west(), JDTEBlocks.LIFE_GOO.get());
        var goo = (LifeGooBE) helper.getBlockEntity(center.west());
        var mob = helper.spawn(EntityType.SPIDER, center);
        mob.setNoAi(true);
        mob.setHealth(1);
        var start = mob.position();
        int cost = LifeGooBE.fluidCost(mob);
        helper.assertTrue(cost == 600, "Spider cost uses base health and damage even when injured");
        var fluid = JDTEFluids.LIFE_FLUID_SOURCE.get();
        goo.tank.fill(new FluidStack(fluid, cost - 1), IFluidHandler.FluidAction.EXECUTE);
        for (int i = 0; i < 5; i++) goo.infect(level);
        helper.assertTrue(mob.isAlive() && goo.tank.getFluidAmount() == cost - 1, "Underfunded goo must wait");
        goo.tank.fill(new FluidStack(fluid, 1), IFluidHandler.FluidAction.EXECUTE);
        for (int i = 0; i < 4; i++) goo.infect(level);
        mob.moveTo(start.add(0, 5, 0));
        goo.infect(level);
        mob.moveTo(start);
        goo.infect(level);
        helper.assertTrue(mob.isAlive() && goo.tank.getFluidAmount() == cost, "Leaving range resets infection");
        for (int i = 0; i < 4; i++) goo.infect(level);
        helper.assertTrue(mob.isRemoved() && goo.tank.isEmpty(), "Continuous infection consumes the full cost once");
        helper.assertBlockPresent(JDTEBlocks.BIO_MOTHER_ROCK.get(), center);
        helper.succeed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 880)
    public static void blueSheepGrowsBlueWoolAndKeepsItsSample(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos localMother = new BlockPos(1, 1, 1);
        BlockPos localPod = localMother.above();
        BlockPos motherPos = helper.absolutePos(localMother);
        BlockPos podPos = helper.absolutePos(localPod);
        var source = localMother.west();
        helper.setBlock(source, JDTEBlocks.LIFE_GOO.get());
        helper.setBlock(localMother.below(), Blocks.STONE);
        var sheep = helper.spawn(EntityType.SHEEP, localMother);
        sheep.setNoAi(true);
        sheep.setColor(DyeColor.BLUE);
        var sample = EntitySample.from(sheep);
        var goo = (LifeGooBE) helper.getBlockEntity(source);
        int cost = LifeGooBE.fluidCost(sheep);
        goo.tank.fill(new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), cost),
                IFluidHandler.FluidAction.EXECUTE);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertBlockPresent(JDTEBlocks.BIO_MOTHER_ROCK.get(), localMother);
            helper.assertTrue(sheep.isRemoved() && goo.tank.isEmpty(), "Conversion consumes one living target and its fluid cost");
            for (int i = 0; i < 80; i++) level.getBlockState(motherPos).randomTick(level, motherPos, level.random);
            helper.assertBlockPresent(JDTEBlocks.BIO_POD.get(), localPod);
            var state = level.getBlockState(podPos);
            helper.assertTrue(state.getValue(BioPodBlock.AGE) == BioPodBlock.MATURE_AGE
                            && state.getValue(BioPodBlock.FIBROUS),
                    "The blue sheep sample should grow a mature fiber pod");
        }).thenExecute(() -> {
            var drops = Block.getDrops(level.getBlockState(podPos), level, podPos, null);
            helper.assertTrue(drops.stream().anyMatch(drop -> drop.is(Items.BLUE_WOOL)),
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
