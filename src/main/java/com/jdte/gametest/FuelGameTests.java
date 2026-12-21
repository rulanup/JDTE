package com.jdte.gametest;

import com.direwolf20.justdirethings.common.blockentities.GeneratorFluidT1BE;
import com.direwolf20.justdirethings.common.blockentities.GeneratorT1BE;
import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.direwolf20.justdirethings.common.items.FuelCanister;
import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.common.blockentities.ExtendedGelGeneratorBE;
import com.jdte.common.blockentities.FluidMixerBE;
import com.jdte.common.fluid.FuelFluid;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.items.LargeFuelCanisterItem;
import com.jdte.common.items.PortableFuelBurnSpeedHelper;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class FuelGameTests {
    private static final List<String> FUELS = List.of("flintvein_coal", "scarlet_ember", "starcrown_coal", "dusk_eclipse_ember");
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);

    private FuelGameTests() {
    }

    @GameTest(template = "solar_empty")
    public static void fuelTiersPackBurnAndDrop(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(CENTER);
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(level.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
        int burnTime = 14_400;
        for (int tier = 1; tier <= 4; tier++) {
            String fuel = FUELS.get(tier - 1);
            var item = BuiltInRegistries.ITEM.get(JDTE.id(fuel));
            var block = BuiltInRegistries.BLOCK.get(JDTE.id(fuel + "_block"));
            var cluster = BuiltInRegistries.BLOCK.get(JDTE.id("raw_" + fuel + "_cluster"));
            var base = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:coalblock_t" + tier));
            checkCatalysis(helper, base, cluster, tier);
            if (tier > 1) {
                var previous = BuiltInRegistries.BLOCK.get(JDTE.id(FUELS.get(tier - 2) + "_block"));
                checkCatalysis(helper, previous, cluster, tier);
            }
            var drops = Block.getDrops(cluster.defaultBlockState(), level, pos, null, null, new ItemStack(Items.DIAMOND_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() >= 3
                    && drops.getFirst().getCount() <= 4, fuel + " yield");
            var intact = Block.getDrops(cluster.defaultBlockState(), level, pos, null, null, silk);
            helper.assertTrue(intact.size() == 1 && intact.getFirst().is(cluster.asItem()), fuel + " Silk Touch");
            var grid = CraftingInput.of(3, 3, Collections.nCopies(9, item.getDefaultInstance()));
            var packed = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow()
                    .value().assemble(grid, level.registryAccess());
            helper.assertTrue(packed.is(block.asItem()) && packed.getCount() == 1, fuel + " packing");
            var single = CraftingInput.of(1, 1, List.of(packed));
            var unpacked = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, single, level).orElseThrow()
                    .value().assemble(single, level.registryAccess());
            helper.assertTrue(unpacked.is(item) && unpacked.getCount() == 9, fuel + " unpacking");
            helper.assertTrue(packed.getBurnTime(RecipeType.SMELTING) == burnTime * 10
                    && unpacked.getBurnTime(RecipeType.SMELTING) == burnTime, fuel + " furnace time");
            helper.assertTrue(PortableFuelBurnSpeedHelper.resolveBurnSpeedMultiplier(packed) == (1 << tier)
                    && PortableFuelBurnSpeedHelper.resolveBurnSpeedMultiplier(unpacked) == (1 << tier), fuel + " burn speed");
            for (var fuelStack : List.of(packed, unpacked)) {
                int ticks = fuelStack.getBurnTime(RecipeType.SMELTING);
                var canister = Registration.Fuel_Canister.get().getDefaultInstance();
                FuelCanister.incrementFuel(canister, fuelStack.copyWithCount(1));
                helper.assertTrue(FuelCanister.getFuelLevel(canister) == ticks, fuel + " JDT canister");
                var large = JDTEItems.LARGE_FUEL_CANISTER.get().getDefaultInstance();
                LargeFuelCanisterItem.incrementFuel(large, fuelStack.copyWithCount(1));
                helper.assertTrue(FuelCanister.getFuelLevel(large) == ticks, fuel + " large canister");
                helper.setBlock(CENTER, Blocks.AIR);
                helper.setBlock(CENTER, Registration.GeneratorT1.get());
                var generator = (GeneratorT1BE) helper.getBlockEntity(CENTER);
                generator.getMachineHandler().setStackInSlot(0, fuelStack.copyWithCount(1));
                generator.doBurn();
                helper.assertTrue(generator.feRemaining == ticks * generator.getFePerFuelTick()
                        && generator.getMachineHandler().getStackInSlot(0).isEmpty(), fuel + " JDT generator");
            }
            burnTime *= 3;
        }
        helper.succeed();
    }

    private static void checkCatalysis(GameTestHelper helper, Block input, Block output, int tier) {
        for (int candidate = 1; candidate <= 4; candidate++) {
            var match = MineralCatalysisHelper.find(helper.getLevel(), input.defaultBlockState(), candidate);
            helper.assertTrue(candidate == tier ? match != null && match.value().output() == output : match == null,
                    input + " with tier " + candidate);
        }
    }

    @GameTest(template = "solar_empty", timeoutTicks = 600)
    public static void coalUpgradesInWorldAndGenerator(GameTestHelper helper) {
        helper.setBlock(CENTER, JDTEBlocks.EMBERCALYX_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(CENTER.east(), JDTEBlocks.FLINTVEIN_COAL_BLOCK.get());
        helper.setBlock(CENTER.west(), JDTEBlocks.EXTENDED_GEL_GENERATOR.get());
        var machine = (ExtendedGelGeneratorBE) helper.getBlockEntity(CENTER.west());
        var slots = machine.getMachineHandler();
        slots.setStackInSlot(0, new ItemStack(JDTEItems.EMBERCALYX_GOO.get()));
        slots.setStackInSlot(1, new ItemStack(Items.NETHER_WART, 64));
        helper.assertTrue(slots.insertItem(2, new ItemStack(JDTEItems.FLINTVEIN_COAL_BLOCK.get()), false).isEmpty(), "Fuel input");
        machine.getEnergyStorage().receiveEnergy(100_000, false);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.RAW_SCARLET_EMBER_CLUSTER.get(), CENTER.east());
            var output = slots.getStackInSlot(machine.outputStart());
            helper.assertTrue(output.is(JDTEItems.SCARLET_EMBER.get()) && output.getCount() == 3, "Generator yield");
        });
    }

    private record Route(Block input, String fuel, FuelFluid crude, FuelFluid refined, Block goo, ItemStack food) {
        ItemStack catalyst() {
            return BuiltInRegistries.ITEM.get(JDTE.id(fuel)).getDefaultInstance();
        }
    }

    private static List<Route> routes() {
        var goos = List.of(JDTEBlocks.ROCKMARROW_GOO, JDTEBlocks.EMBERCALYX_GOO, JDTEBlocks.STARPENDANT_GOO, JDTEBlocks.DUSKTIDE_GOO);
        var foods = List.of(Items.SUGAR, Items.NETHER_WART, Items.CHORUS_FRUIT, Items.SCULK);
        var routes = new ArrayList<Route>();
        Block previous = Registration.POLYMORPHIC_FLUID_BLOCK.get();
        for (int i = 0; i < 4; i++) {
            var crude = JDTEFluids.FUELS.get(i * 2);
            var refined = JDTEFluids.FUELS.get(i * 2 + 1);
            var goo = goos.get(i).get();
            var food = foods.get(i).getDefaultInstance();
            routes.add(new Route(previous, FUELS.get(i), crude, refined, goo, food));
            if (i > 0) {
                var jdt = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:refined_t" + (i + 1) + "_fluid_block"));
                routes.add(new Route(jdt, FUELS.get(i), crude, refined, goo, food));
            }
            previous = refined.block.get();
        }
        return routes;
    }

    @GameTest(template = "solar_empty", timeoutTicks = 810)
    public static void droppedFuelRefinesOnlySources(GameTestHelper helper) {
        var level = helper.getLevel();
        int index = 0;
        for (var route : routes()) {
            var pos = new BlockPos(1 + index % 3 * 2, 1, 1 + index / 3 * 2);
            index++;
            for (var side : net.minecraft.core.Direction.values()) helper.setBlock(pos.relative(side), Blocks.STONE);
            var source = route.input.defaultBlockState();
            var flowing = source.setValue(LiquidBlock.LEVEL, 1);
            var drop = level.getRecipeManager().getAllRecipesFor(Registration.FLUID_DROP_RECIPE_TYPE.get()).stream()
                    .map(holder -> holder.value()).filter(r -> r.matches(source, route.catalyst())).findFirst().orElseThrow();
            helper.assertTrue(!drop.matches(flowing, route.catalyst()), "Flowing input must not convert");
            helper.setBlock(pos, source);
            var center = helper.absolutePos(pos).getCenter();
            var item = new ItemEntity(level, center.x, center.y, center.z, route.catalyst().copyWithCount(2), 0, 0, 0);
            level.addFreshEntity(item);
            helper.runAfterDelay(5, () -> {
                helper.assertBlockPresent(route.crude.block.get(), pos);
                helper.assertTrue(item.getItem().getCount() == 1, "One fuel per source");
                item.discard();
                var crudeFlow = route.crude.block.get().defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
                int tier = FUELS.indexOf(route.fuel) + 1;
                helper.assertTrue(MineralCatalysisHelper.find(level, crudeFlow, tier) == null, "Only refine sources");
                checkCatalysis(helper, route.crude.block.get(), route.refined.block.get(), tier);
                helper.setBlock(pos.above(), route.goo.defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
            });
            helper.runAfterDelay(780, () -> helper.assertBlockPresent(route.refined.block.get(), pos));
        }
        helper.runAfterDelay(790, helper::succeed);
    }

    @GameTest(template = "solar_empty")
    public static void fluidGooRefinesOnContact(GameTestHelper helper) {
        helper.setBlock(CENTER, JDTEFluids.FUELS.getFirst().block.get());
        helper.setBlock(CENTER.above(), GooFluid.ROCKMARROW.block.get());
        helper.succeedWhen(() -> helper.assertBlockPresent(JDTEFluids.FUELS.get(1).block.get(), CENTER));
    }

    @GameTest(template = "solar_empty", timeoutTicks = 300)
    public static void automatedFuelChain(GameTestHelper helper) {
        int index = 0;
        for (var route : routes()) {
            var pos = new BlockPos(index++, 1, 2);
            helper.setBlock(pos, index % 2 == 0 ? JDTEBlocks.EXTENDED_FLUID_MIXER.get() : JDTEBlocks.ADVANCED_FLUID_MIXER.get());
            var mixer = (FluidMixerBE) helper.getBlockEntity(pos);
            var handler = mixer.getCombinedFluidHandler();
            var liquid = new FluidStack(route.input.defaultBlockState().getFluidState().getType(), 1000);
            helper.assertTrue(handler.fill(liquid, FluidAction.EXECUTE) == 1000, "Mixer input");
            mixer.getEnergyStorage().receiveEnergy(100_000, false);
            helper.assertTrue(mixer.getMachineHandler().insertItem(FluidMixerBE.CATALYST_SLOT, route.catalyst(), false).isEmpty(), "Coal input");
            helper.setBlock(pos.south(), JDTEBlocks.EXTENDED_GEL_GENERATOR.get());
            var gel = (ExtendedGelGeneratorBE) helper.getBlockEntity(pos.south());
            gel.getMachineHandler().setStackInSlot(0, new ItemStack(route.goo));
            gel.getMachineHandler().setStackInSlot(1, route.food.copy());
            gel.getEnergyStorage().receiveEnergy(100_000, false);
            gel.outputFluidTank.fill(new FluidStack(route.refined.source.get(), gel.outputFluidTank.getCapacity()), FluidAction.EXECUTE);
            helper.runAfterDelay(125, () -> {
                var crude = handler.drain(2000, FluidAction.EXECUTE);
                helper.assertTrue(crude.is(route.crude.source.get()) && crude.getAmount() == 1000, route.input + " mixer yield");
                helper.assertTrue(mixer.inputTankA.isEmpty() && mixer.inputTankB.isEmpty()
                        && mixer.getMachineHandler().getStackInSlot(FluidMixerBE.CATALYST_SLOT).isEmpty(), "Mixer cost");
                helper.assertTrue(gel.getFluidHandler().fill(crude, FluidAction.EXECUTE) == 1000, "Gel input");
            });
            helper.runAfterDelay(175, () -> {
                helper.assertTrue(gel.fluidTank.getFluidAmount() == 1000 && !gel.getMachineHandler().getStackInSlot(1).isEmpty(),
                        "Blocked output must preserve fluid and food");
                gel.getFluidHandler().drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
            });
            helper.runAfterDelay(255, () -> {
                var result = gel.getFluidHandler().drain(2000, FluidAction.EXECUTE);
                helper.assertTrue(gel.fluidTank.isEmpty() && result.is(route.refined.source.get()) && result.getAmount() == 1000,
                        route.fuel + " refining yield");
            });
        }
        helper.runAfterDelay(260, helper::succeed);
    }

    @GameTest(template = "solar_empty")
    public static void refinedBucketsPowerBothGenerators(GameTestHelper helper) {
        for (var block : List.of(Registration.GeneratorFluidT1.get(), JDTEBlocks.EXTENDED_FLUID_GENERATOR.get())) {
            helper.setBlock(CENTER, block);
            var generator = (GeneratorFluidT1BE) helper.getBlockEntity(CENTER);
            var tank = generator.getFluidTank();
            for (var route : routes()) {
                var crude = new FluidStack(route.crude.source.get(), 1000);
                var fuel = new FluidStack(route.refined.source.get(), 1000);
                for (var stack : List.of(crude, fuel)) {
                    var bucket = FluidUtil.getFilledBucket(stack);
                    helper.assertTrue(FluidStack.matches(stack, FluidUtil.getFluidContained(bucket).orElseThrow()), "Bucket round trip");
                    helper.assertTrue(generator.getMachineHandler().isItemValid(0, bucket) == (stack == fuel), "Bucket validation");
                }
                helper.assertTrue(tank.fill(crude, FluidAction.EXECUTE) == 0, "Crude fuel rejected");
                helper.assertTrue(tank.fill(fuel, FluidAction.EXECUTE) == 1000, "Refined fuel accepted");
                int expected = List.of(450, 1350, 4050, 12150).get(FUELS.indexOf(route.fuel));
                int before = generator.getEnergyStorage().getEnergyStored();
                generator.doGenerate();
                helper.assertTrue(generator.getEnergyStorage().getEnergyStored() - before == expected
                        && tank.getFluidAmount() == 999, route.fuel + " FE per mB");
                tank.drain(1000, FluidAction.EXECUTE);
            }
        }
        helper.succeed();
    }
}
