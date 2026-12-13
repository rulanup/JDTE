package com.jdte.gametest;

import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.common.fluid.GooFluid;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTERecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class GooFluidGameTests {
    private static final BlockPos SOURCE = new BlockPos(1, 2, 1);

    @GameTest(template = "solar_empty")
    public static void mixingAndBucketData(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(JDTERecipes.FLUID_MIXER_RECIPE_TYPE.get());
        for (var kind : GooFluid.values()) {
            var recipe = recipes.stream().map(holder -> holder.value()).filter(r -> r.output().is(kind.source.get())).findFirst().orElseThrow();
            var catalyst = recipe.itemInput().orElseThrow();
            helper.assertTrue(catalyst.count() == 1 && recipe.output().getAmount() == 1000
                    && recipe.fluidInputA().is(Registration.POLYMORPHIC_FLUID_SOURCE.get()) && recipe.fluidInputA().getAmount() == 1000
                    && recipe.matchesFluids(recipe.fluidInputA(), FluidStack.EMPTY, catalyst.ingredient().getItems()[0]), kind + " mixing");
            var stack = recipe.output().copy();
            stack.set(JDTEDataComponents.GOO_TIME.get(), 220);
            var bucket = FluidUtil.getFilledBucket(stack);
            helper.assertTrue(FluidStack.matches(stack, FluidUtil.getFluidContained(bucket).orElseThrow()), kind + " bucket component loss");
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void flowingGlowGoo(GameTestHelper helper) {
        var level = helper.getLevel();
        var target = SOURCE.below().east();
        helper.setBlock(target, Blocks.STONE);
        helper.setBlock(SOURCE.below().below(), Blocks.GLASS);
        var pos = helper.absolutePos(target);
        var kind = GooFluid.GLOW;
        var bucket = kind.bucket.get().getDefaultInstance();
        bucket.set(JDTEDataComponents.GOO_TIME.get(), 30);
        helper.assertTrue(kind.bucket.get().emptyContents(null, level, helper.absolutePos(SOURCE), null, bucket), "Glow bucket");
        helper.runAfterDelay(15, () -> helper.assertTrue(com.jdte.common.blocks.GlowCoating.at(level.getChunkAt(pos), pos) == 15,
                "Flow did not illuminate adjacent stone"));
        helper.runAfterDelay(92, () -> {
            helper.assertBlockPresent(Blocks.STONE, target);
            helper.assertTrue(com.jdte.common.blocks.GlowCoating.at(level.getChunkAt(pos), pos) == 0, "Light remained after evaporation");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void flowingMorphGoo(GameTestHelper helper) {
        var kind = GooFluid.MORPH;
        var level = helper.getLevel();
        var mixer = level.getRecipeManager().getAllRecipesFor(JDTERecipes.FLUID_MIXER_RECIPE_TYPE.get()).stream()
                .map(holder -> holder.value()).filter(r -> r.output().is(kind.source.get())).findFirst().orElseThrow();
        var goo = JDTEBlocks.MORPH_GOO.get().asItem().getDefaultInstance();
        helper.assertTrue(mixer.matchesFluids(new FluidStack(Registration.POLYMORPHIC_FLUID_SOURCE.get(), 1000),
                FluidStack.EMPTY, goo), "Morph goo mixer input");
        var bucket = FluidUtil.getFilledBucket(mixer.resultFor(goo));
        var stream = SOURCE.below();
        helper.setBlock(stream.below(), Blocks.STONE);
        helper.setBlock(stream.east(), Blocks.TINTED_GLASS);
        helper.setBlock(stream.south(), Blocks.DIAMOND_ORE);
        helper.setBlock(stream.west(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("justdirethings:portal_fluid_block")));
        helper.assertTrue(bucket.is(kind.bucket.get())
                && kind.bucket.get().emptyContents(null, level, helper.absolutePos(SOURCE), null, bucket), "Morph bucket");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.PHASE_BLOCK.get(), stream.east());
            helper.assertBlockPresent(JDTEBlocks.TIDE_GATE.get(), stream.west());
            helper.assertBlockPresent(Blocks.DIAMOND_ORE, stream.south());
        });
    }

    @GameTest(template = "solar_empty")
    public static void flowingContactAndEvaporation(GameTestHelper helper) {
        var target = SOURCE.below().east();
        helper.setBlock(target, Blocks.IRON_ORE);
        helper.setBlock(SOURCE.below().below(), Blocks.STONE);
        var kind = GooFluid.ROCKMARROW;
        var bucket = kind.bucket.get().getDefaultInstance();
        bucket.set(JDTEDataComponents.GOO_TIME.get(), 30);
        var level = helper.getLevel();
        var origin = helper.absolutePos(SOURCE);
        helper.assertTrue(kind.bucket.get().emptyContents(null, level, origin, null, bucket), "Placement failed");
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), target);
            var rock = (MineralGrowthBE) helper.getBlockEntity(target);
            helper.assertTrue(ResourceLocation.withDefaultNamespace("iron_ore").equals(rock.source()), "Ore sample lost");
            helper.setBlock(target, Blocks.COPPER_ORE);
        });
        helper.runAfterDelay(16, () -> {
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), target);
            var picked = kind.block.get().pickupBlock(null, level, origin, level.getBlockState(origin));
            int time = picked.getOrDefault(JDTEDataComponents.GOO_TIME.get(), 0);
            helper.assertTrue(time > 0 && time < 30, "Pickup reset lifetime");
            kind.bucket.get().emptyContents(null, level, origin, null, picked);
        });
        helper.runAfterDelay(32, () -> helper.assertBlockPresent(Blocks.AIR, SOURCE));
        helper.runAfterDelay(96, () -> {
            helper.assertBlockPresent(Blocks.AIR, SOURCE);
            helper.assertBlockPresent(Blocks.AIR, SOURCE.below());
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), target);
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void patternFollowsStream(GameTestHelper helper) {
        var pos = SOURCE.below().east();
        helper.setBlock(pos, Blocks.STONE_STAIRS);
        helper.setBlock(SOURCE, GooFluid.PATTERN.block.get());
        var level = helper.getLevel();
        var actual = helper.absolutePos(pos);
        var sample = ResourceLocation.withDefaultNamespace("gold_block");
        helper.runAfterDelay(12, () -> com.jdte.common.manager.GooFlowManager.samplePattern(level, helper.absolutePos(SOURCE), sample));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.STONE_STAIRS, pos);
            helper.assertTrue(sample.equals(com.jdte.common.blocks.CamouflageData.at(level.getChunkAt(actual), actual)), "Missing flowing coating");
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 340)
    public static void sampledTerrainMixInfectsChunk(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(SOURCE);
        var sample = net.minecraft.world.level.biome.Biomes.BADLANDS;
        var goo = JDTEBlocks.TERRAIN_GOO.get().asItem().getDefaultInstance();
        goo.set(JDTEDataComponents.BIOME_SAMPLE.get(), sample.location());
        var kind = GooFluid.TERRAIN;
        var mixed = level.getRecipeManager().getAllRecipesFor(JDTERecipes.FLUID_MIXER_RECIPE_TYPE.get()).stream()
                .map(holder -> holder.value()).filter(r -> r.output().is(kind.source.get())).findFirst().orElseThrow().resultFor(goo);
        helper.setBlock(SOURCE.below(), Blocks.STONE);
        for (var face : net.minecraft.core.Direction.Plane.HORIZONTAL) helper.setBlock(SOURCE.relative(face), Blocks.STONE);
        kind.bucket.get().emptyContents(null, level, pos, null, FluidUtil.getFilledBucket(mixed));
        helper.succeedWhen(() -> helper.assertTrue(level.getChunkAt(pos).getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2)
                .is(sample), "Terrain fluid did not apply the sampled biome"));
    }

    @GameTest(template = "solar_empty")
    public static void lifeContactSpendsSharedReserve(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(SOURCE);
        var kind = GooFluid.LIFE;
        helper.setBlock(SOURCE, kind.block.get());
        helper.setBlock(SOURCE.below().below(), Blocks.STONE);
        var tank = FluidUtil.getFluidHandler(level, origin, net.minecraft.core.Direction.NORTH).orElseThrow();
        var fuel = new FluidStack(com.jdte.setup.JDTEFluids.LIFE_FLUID_SOURCE.get(), 1000);
        helper.assertTrue(tank.fill(fuel, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 1000, "Fuel rejected");
        helper.runAfterDelay(10, () -> {
            var mob = helper.spawn(net.minecraft.world.entity.EntityType.COW, SOURCE.below());
            int cost = com.jdte.common.blockentities.LifeGooBE.fluidCost(mob);
            helper.succeedWhen(() -> {
                helper.assertTrue(!mob.isAlive(), "Mob should be converted");
                helper.assertBlockPresent(JDTEBlocks.BIO_MOTHER_ROCK.get(), SOURCE.below());
                helper.assertTrue(tank.getFluidInTank(0).getAmount() == 1000 - cost, "Incorrect life cost");
            });
        });
    }

    @GameTest(template = "solar_empty")
    public static void nativeGooConvertsIron(GameTestHelper helper) {
        helper.setBlock(SOURCE.below(), Blocks.IRON_BLOCK);
        helper.setBlock(SOURCE, GooFluid.PRIMOGEL.block.get());
        helper.succeedWhen(() -> helper.assertTrue(helper.getBlockState(SOURCE.below()).is(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:raw_ferricore_ore"))), "Missing ferricore"));
    }
}
