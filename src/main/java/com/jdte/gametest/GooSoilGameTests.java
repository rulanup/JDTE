package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.GooSoilBlock;
import com.jdte.setup.JDTEBlocks;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.Container;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(JDTE.MODID)
public final class GooSoilGameTests {
    private static final BlockPos BASE = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = BASE.above();

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        String fixture = System.getProperty("jdte.soilTestNamespace", JDTE.MODID) + ":solar_empty";
        return List.of(
                new TestFunction("soil", "soil.tiers", fixture, 100, 0, true, GooSoilGameTests::tiers),
                new TestFunction("soil", "soil.harvest", fixture, 100, 0, true, GooSoilGameTests::harvest),
                new TestFunction("soil", "soil.field", fixture, 100, 0, true, GooSoilGameTests::field),
                new TestFunction("soil", "soil.overflow", fixture, 100, 0, true, GooSoilGameTests::overflow),
                new TestFunction("soil", "soil.plants", fixture, 100, 0, true, GooSoilGameTests::plants));
    }

    private static void pulse(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.getBlockState(BASE).randomTick(level, helper.absolutePos(BASE), level.random);
    }

    private static void tiers(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var level = helper.getLevel();
        int stages = 2;
        for (var soil : List.of(JDTEBlocks.ROCKMARROW_SOIL, JDTEBlocks.EMBERCALYX_SOIL,
                JDTEBlocks.STARPENDANT_SOIL, JDTEBlocks.DUSKTIDE_SOIL)) {
            helper.setBlock(BASE, soil.get());
            var absolute = helper.absolutePos(BASE);
            soil.get().fallOn(level, helper.getBlockState(BASE), absolute, player, 2);
            helper.assertBlockPresent(soil.get(), BASE);
            helper.assertTrue(Blocks.WHEAT.defaultBlockState().canSurvive(level, absolute.above()), "Wheat should survive");
            helper.setBlock(CROP, Blocks.WHEAT);
            pulse(helper);
            helper.assertTrue(helper.getBlockState(CROP).getValue(CropBlock.AGE) == stages % 7,
                    "Expected " + stages + " stages including replants");
            helper.assertTrue(helper.getBlockState(BASE).getValue(FarmBlock.MOISTURE) == 7, "Must stay hydrated");
            stages *= 2;
        }
        helper.assertItemEntityCountIs(Items.WHEAT, CROP, 1, 3);
        helper.succeed();
    }

    private static void harvest(GameTestHelper helper) {
        helper.setBlock(BASE, JDTEBlocks.DUSKTIDE_SOIL.get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(BASE, player);
        helper.assertTrue(!helper.getBlockState(BASE).getValue(GooSoilBlock.AUTO_HARVEST), "Switch off harvesting");
        helper.setBlock(CROP, Blocks.BEETROOTS);
        pulse(helper);
        helper.assertTrue(helper.getBlockState(CROP).getValue(BeetrootBlock.AGE) == 3, "Keep ripe crops in manual mode");
        helper.assertItemEntityNotPresent(Items.BEETROOT);
        helper.useBlock(BASE, player);
        pulse(helper);
        helper.assertItemEntityCountIs(Items.BEETROOT, CROP, 1, 6);
        helper.assertTrue(helper.getBlockState(CROP).getValue(BeetrootBlock.AGE) == 1, "Spend remaining growth");
        helper.succeed();
    }

    private static void plants(GameTestHelper helper) {
        helper.setBlock(BASE, JDTEBlocks.DUSKTIDE_SOIL.get());
        for (var plant : List.of(Blocks.CACTUS, Blocks.SUGAR_CANE, Blocks.BAMBOO_SAPLING, Blocks.BAMBOO,
                Blocks.NETHER_WART, Blocks.SWEET_BERRY_BUSH, Blocks.PUMPKIN_STEM)) {
            helper.assertTrue(plant.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(CROP)), "Support " + plant);
        }
        for (var plant : List.of(Blocks.CACTUS, Blocks.SUGAR_CANE, Blocks.BAMBOO_SAPLING)) {
            helper.setBlock(CROP, plant);
            pulse(helper);
            var base = plant == Blocks.BAMBOO_SAPLING ? Blocks.BAMBOO : plant;
            helper.assertBlockPresent(base, CROP);
            helper.assertBlockPresent(Blocks.AIR, CROP.above());
            helper.assertItemEntityCountIs(base.asItem(), CROP, 2, 1);
        }
        helper.setBlock(CROP, Blocks.NETHER_WART);
        pulse(helper);
        helper.assertTrue(helper.getBlockState(CROP).getValue(NetherWartBlock.AGE) == 1, "Grow and replant wart");
        helper.setBlock(CROP.east(), Blocks.PUMPKIN);
        helper.setBlock(CROP.west(), Blocks.PUMPKIN);
        helper.setBlock(CROP, Blocks.ATTACHED_PUMPKIN_STEM.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        pulse(helper);
        helper.assertBlockPresent(Blocks.PUMPKIN_STEM, CROP);
        helper.assertBlockPresent(Blocks.AIR, CROP.east());
        helper.assertBlockPresent(Blocks.PUMPKIN, CROP.west());
        helper.assertItemEntityCountIs(Items.PUMPKIN, CROP, 2, 1);
        helper.succeed();
    }

    private static void field(GameTestHelper helper) {
        helper.setBlock(BASE, JDTEBlocks.DUSKTIDE_SOIL.get());
        helper.setBlock(CROP, Blocks.WHEAT);
        var bridge = BASE.east();
        var corner = BASE.east(2);
        var end = corner.south();
        helper.setBlock(bridge, JDTEBlocks.ROCKMARROW_SOIL.get());
        helper.setBlock(corner, JDTEBlocks.EMBERCALYX_SOIL.get());
        helper.setBlock(end, JDTEBlocks.STARPENDANT_SOIL.get());
        // Populate the negative cache before attaching a barrel to the far end.
        pulse(helper);
        helper.assertItemEntityCountIs(Items.WHEAT, CROP, 1, 2);
        helper.setBlock(end.below(), Blocks.BARREL);
        Container barrel = helper.getBlockEntity(end.below());
        pulse(helper);
        helper.assertTrue(barrel.countItem(Items.WHEAT) == 2, "Mixed tiers share a distant bottom output");
        helper.setBlock(bridge, Blocks.AIR);
        helper.setBlock(bridge.south(), JDTEBlocks.ROCKMARROW_SOIL.get());
        pulse(helper);
        helper.assertTrue(barrel.countItem(Items.WHEAT) == 2, "Diagonal plots must not share outputs");
        helper.assertItemEntityCountIs(Items.WHEAT, CROP, 1, 4);
        helper.setBlock(bridge, JDTEBlocks.ROCKMARROW_SOIL.get());
        pulse(helper);
        helper.assertTrue(barrel.countItem(Items.WHEAT) == 5, "Reconnect both cached fields");
        helper.setBlock(end.below(), Blocks.AIR);
        helper.setBlock(end.below(), Blocks.BARREL);
        Container replacement = helper.getBlockEntity(end.below());
        pulse(helper);
        helper.assertTrue(replacement.countItem(Items.WHEAT) == 2, "Never reuse a removed container");
        helper.succeed();
    }

    private static void overflow(GameTestHelper helper) {
        helper.setBlock(BASE, JDTEBlocks.DUSKTIDE_SOIL.get());
        helper.setBlock(CROP, Blocks.WHEAT);
        helper.setBlock(BASE.below(), Blocks.BARREL);
        Container full = helper.getBlockEntity(BASE.below());
        for (int i = 0; i < full.getContainerSize(); i++) full.setItem(i, new ItemStack(Items.STONE, 64));
        full.setItem(0, new ItemStack(Items.WHEAT, 63));
        pulse(helper);
        helper.assertTrue(full.countItem(Items.WHEAT) == 64, "Fill last slot");
        helper.assertItemEntityCountIs(Items.WHEAT, CROP, 1, 1);
        helper.setBlock(BASE.west(), Blocks.CHEST);
        Container chest = helper.getBlockEntity(BASE.west());
        pulse(helper);
        helper.assertTrue(chest.countItem(Items.WHEAT) == 2, "Overflow to another adjacent inventory");
        helper.assertItemEntityCountIs(Items.WHEAT, CROP, 1, 1);
        helper.succeed();
    }
}
