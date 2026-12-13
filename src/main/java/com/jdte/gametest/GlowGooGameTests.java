package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.GlowCoating;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class GlowGooGameTests {
    @GameTest(template = "solar_empty", timeoutTicks=160)
    public static void glowSpread(GameTestHelper h) {
        var level = h.getLevel();
        var p = new BlockPos(2, 1, 2);
        var end = h.absolutePos(p.east(2));
        var other = end.east();
        var goo = JDTEBlocks.GLOW_GOO.get().defaultBlockState();
        for (int i = 0; i < 3; i++) h.setBlock(p.east(i), Blocks.STONE);
        h.setBlock(p.east(3), Blocks.DIRT);
        h.setBlock(p.above(), goo);
        h.setBlock(p.east().above(), goo.setValue(BlockStateProperties.LEVEL, 8));
        h.runAfterDelay(38, () -> {
            h.assertTrue(GlowCoating.at(level.getChunkAt(end), end) == 15, "Missing spread");
            h.assertTrue(GlowCoating.at(level.getChunkAt(other), other) == 0, "Different block infected");
            h.assertTrue(level.getBrightness(LightLayer.BLOCK, end.above()) == 14, "Missing vanilla light");
            h.setBlock(p.above(), Blocks.AIR);
        });
        h.runAfterDelay(52, () -> {
            h.assertTrue(GlowCoating.at(level.getChunkAt(end), end) == 8, "Overlapping source lost");
            h.setBlock(p.east().above(), Blocks.AIR);
        });
        h.runAfterDelay(65, () -> {
            h.assertTrue(GlowCoating.at(level.getChunkAt(end), end) == 0, "Orphan light");
            h.succeed();
        });
    }
}
