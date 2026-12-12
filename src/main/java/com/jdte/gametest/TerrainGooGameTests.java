package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.common.blocks.TerrainGooBlock.Habitat;
import com.jdte.common.manager.TerrainGooManager;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class TerrainGooGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 2, 1);

    @GameTest(template = "solar_empty", timeoutTicks = 240)
    public static void freezesExposedPool(GameTestHelper helper) {
        helper.setBlock(CENTER, JDTEBlocks.TERRAIN_GOO.get().defaultBlockState().setValue(TerrainGooBlock.HABITAT, Habitat.FROST));
        helper.setBlock(CENTER.east().below(), Blocks.STONE);
        helper.setBlock(CENTER.east(), Blocks.WATER);
        helper.setBlock(CENTER.south().below(), Blocks.STONE);
        helper.setBlock(CENTER.south(), Blocks.WATER);
        helper.setBlock(CENTER.south().above(), Blocks.STONE);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.ICE, CENTER.east());
            helper.assertBlockPresent(Blocks.WATER, CENTER.south());
        });
    }

    @GameTest(template = "solar_empty")
    public static void reefGrowsCoralWithVanillaBonemeal(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(CENTER, JDTEBlocks.TERRAIN_GOO.get().defaultBlockState().setValue(TerrainGooBlock.HABITAT, Habitat.REEF));
        var water = helper.absolutePos(CENTER.east());
        helper.setBlock(CENTER.east().below(), Blocks.STONE);
        helper.setBlock(CENTER.east(), Blocks.WATER);
        helper.runAfterDelay(2, () -> {
            BoneMealItem.growWaterPlant(Items.BONE_MEAL.getDefaultInstance(), level, water, Direction.EAST);
            helper.assertTrue(level.getBlockState(water).is(BlockTags.WALL_CORALS), "Reef should grow a wall coral on the submerged face");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void myceliumChecksSpawnReasonBoundaryAndRemoval(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(CENTER);
        var field = JDTEBlocks.TERRAIN_GOO.get().defaultBlockState().setValue(TerrainGooBlock.HABITAT, Habitat.MYCELIUM);
        helper.setBlock(CENTER, field);
        helper.setBlock(CENTER.west(), field);
        helper.runAfterDelay(2, () -> {
            var zombie = EntityType.ZOMBIE.create(level);
            zombie.setPos(pos.getX() + 4.5, pos.getY(), pos.getZ() + 0.5);
            var natural = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(zombie, level, MobSpawnType.NATURAL, null));
            helper.assertTrue(natural.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL, "Field edge blocks natural monsters");
            var spawner = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(zombie, level, MobSpawnType.SPAWNER, null));
            helper.assertTrue(spawner.getResult() != MobSpawnEvent.PositionCheck.Result.FAIL, "Spawner unaffected");
            helper.assertTrue(!TerrainGooManager.covers(level, pos.east(5), Habitat.MYCELIUM), "Beyond field boundary");
            helper.setBlock(CENTER, Blocks.AIR);
            helper.assertTrue(TerrainGooManager.covers(level, pos, Habitat.MYCELIUM), "Overlapping field survives");
            helper.setBlock(CENTER.west(), Blocks.AIR);
            helper.assertTrue(!TerrainGooManager.covers(level, pos, Habitat.MYCELIUM), "Removed fields leave no rule");
            helper.succeed();
        });
    }
}
