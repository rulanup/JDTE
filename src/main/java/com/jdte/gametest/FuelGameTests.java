package com.jdte.gametest;

import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.jdte.JDTE;
import com.jdte.common.blockentities.ExtendedGelGeneratorBE;
import com.jdte.common.items.PortableFuelBurnSpeedHelper;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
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
}
