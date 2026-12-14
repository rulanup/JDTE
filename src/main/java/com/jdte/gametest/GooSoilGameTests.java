package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.setup.JDTEBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class GooSoilGameTests {
    @GameTest(template = "solar_empty")
    public static void tieredSoilsSupportCrops(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 1, 1);
        var absolute = helper.absolutePos(pos);
        helper.setBlock(pos.above(2), Blocks.GLOWSTONE);
        for (var soil : List.of(JDTEBlocks.ROCKMARROW_SOIL, JDTEBlocks.EMBERCALYX_SOIL,
                JDTEBlocks.STARPENDANT_SOIL, JDTEBlocks.DUSKTIDE_SOIL)) {
            helper.setBlock(pos, soil.get());
            var state = level.getBlockState(absolute);
            helper.assertTrue(Blocks.WHEAT.defaultBlockState().canSurvive(level, absolute.above()), "Wheat should survive");
            helper.setBlock(pos.above(), Blocks.WHEAT);
            var random = net.minecraft.util.RandomSource.create(42);
            for (int i=0; i<256; i++) state.randomTick(level, absolute, random);
            helper.assertBlockPresent(soil.get(), pos);
            helper.assertTrue(level.getBlockState(absolute.above()).getValue(net.minecraft.world.level.block.CropBlock.AGE) == 7,
                    "Crop must reach maturity and stay mature");
        }
        helper.succeed();
    }
}
