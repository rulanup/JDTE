package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.WarmLightTorchBlock;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class WarmLightGameTests {
    @GameTest(template = "solar_empty")
    public static void warmLightRangeOverlapAndRemoval(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        var level = helper.getLevel();
        var center = helper.absolutePos(pos);
        var edge = center.offset(-128, 64, 128);
        var outer = center.east(256);
        int original = level.getBrightness(LightLayer.BLOCK, edge);
        int sky = level.getBrightness(LightLayer.SKY, edge);
        boolean loaded = level.hasChunkAt(outer);
        helper.setBlock(pos.below(), Blocks.STONE);
        var torch = JDTEBlocks.WARM_LIGHT_TORCH.get().defaultBlockState();
        helper.setBlock(pos, torch);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == 14 && level.getRawBrightness(edge, 15) == 14,
                "Block and raw light must reach the far corner");
        helper.assertTrue(level.getBrightness(LightLayer.SKY, edge) == sky, "Sky changed");
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge.above()) < 14, "Vertical boundary ignored");
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge.west()) < 14, "Horizontal boundary ignored");
        var dim = torch.setValue(WarmLightTorchBlock.BRIGHTNESS, 9);
        helper.setBlock(pos, dim);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == 9, "Uniform intensity ignored");
        helper.setBlock(pos, dim.setValue(WarmLightTorchBlock.FALLOFF, true));
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == 1, "Falloff boundary ignored");
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, center.above(32)) == 5, "Wrong midpoint");
        helper.setBlock(pos, dim.setValue(WarmLightTorchBlock.BRIGHTNESS, 0));
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == original, "Level zero still lit");
        helper.setBlock(pos, torch);
        helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == original, "Redstone did not turn off the light");
        helper.setBlock(pos.east(), Blocks.AIR);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == 14, "Power removal did not restore light");
        var wall = torch.setValue(WarmLightTorchBlock.FACING, Direction.SOUTH).setValue(WarmLightTorchBlock.RANGE, 4);
        helper.setBlock(pos.east(), Blocks.STONE);
        helper.setBlock(pos.east().south(), wall);
        var drops = Block.getDrops(wall, level, center.east().south(), null);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(torch.getBlock().asItem())
                && WarmLightTorchBlock.range(drops.getFirst()) == 4, "Torch drop lost its range");
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == 14 && level.getBrightness(LightLayer.BLOCK, outer) == 14,
                "Overlapping wall torch lost coverage");
        helper.setBlock(pos.east(), Blocks.AIR);
        helper.assertTrue(level.getBrightness(LightLayer.BLOCK, edge) == original, "Removed torch left ghost light");
        helper.assertTrue(loaded == level.hasChunkAt(outer), "Light queries loaded a chunk");
        helper.succeed();
    }
}
