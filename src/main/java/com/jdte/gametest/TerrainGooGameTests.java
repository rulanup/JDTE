package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.common.blocks.TerrainGooBlock.Habitat;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class TerrainGooGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 2, 1);

    @GameTest(template = "solar_empty")
    public static void sampledGooSurvivesPlacementAndHarvest(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(CENTER.below(), Blocks.STONE);
        var pos = helper.absolutePos(CENTER.below());
        // BiomeManager can select any of the eight surrounding quart cells at a border.
        var highlands = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.END_HIGHLANDS);
        FillBiomeCommand.fill(level, pos.offset(-2, -2, -2), pos.offset(2, 2, 2), highlands);
        helper.assertTrue(level.getBiome(pos).is(Biomes.END_HIGHLANDS), "The clicked block must be in End Highlands");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0),
                Direction.UP, pos, false);
        var stack = JDTEBlocks.TERRAIN_GOO.get().asItem().getDefaultInstance();
        player.setItemInHand(hand, stack);
        player.setShiftKeyDown(true);
        stack.useOn(new UseOnContext(player, hand, hit));
        helper.assertTrue(Biomes.END_HIGHLANDS.location().equals(stack.get(JDTEDataComponents.BIOME_SAMPLE.get())),
                "Sampling must store the registry ID");
        var palette = stack.get(JDTEDataComponents.SURFACE_PALETTE.get());
        helper.assertTrue(palette != null && !palette.isEmpty(), "Sampling must find natural stone");
        player.setShiftKeyDown(false);
        stack.useOn(new UseOnContext(player, hand, hit));
        helper.assertBlockPresent(JDTEBlocks.TERRAIN_GOO.get(), CENTER);
        var state = level.getBlockState(pos.above());
        helper.assertTrue(state.getValue(TerrainGooBlock.HABITAT) == Habitat.BLANK, "Arbitrary biome must not require a legacy habitat");
        helper.assertTrue(Biomes.END_HIGHLANDS.location().equals(level.getBlockEntity(pos.above()).collectComponents()
                .get(JDTEDataComponents.BIOME_SAMPLE.get())), "Placement must retain the biome ID");
        var drops = Block.getDrops(state, level, pos.above(), level.getBlockEntity(pos.above()));
        helper.assertTrue(drops.size() == 1 && Biomes.END_HIGHLANDS.location().equals(
                drops.getFirst().get(JDTEDataComponents.BIOME_SAMPLE.get())), "Harvest must preserve the sampled biome ID");
        helper.assertTrue(palette.equals(drops.getFirst().get(JDTEDataComponents.SURFACE_PALETTE.get())),
                "Harvest must preserve the natural surface palette");
        helper.succeed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 360)
    public static void writesBiomeAcrossAllChunkSections(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(CENTER);
        var chunk = level.getChunkAt(pos);
        var outside = level.getChunkAt(pos.east(16));
        var neighbor = outside.getNoiseBiome((pos.getX() + 16) >> 2, pos.getY() >> 2, pos.getZ() >> 2);
        helper.setBlock(CENTER, JDTEBlocks.TERRAIN_GOO.get().defaultBlockState().setValue(TerrainGooBlock.HABITAT, Habitat.MYCELIUM));
        helper.succeedWhen(() -> {
            for (var section : chunk.getSections()) {
                helper.assertTrue(section.getNoiseBiome(0, 0, 0).is(Biomes.MUSHROOM_FIELDS)
                        && section.getNoiseBiome(3, 3, 3).is(Biomes.MUSHROOM_FIELDS), "Converted chunk biome");
            }
            helper.assertTrue(outside.getNoiseBiome((pos.getX() + 16) >> 2, pos.getY() >> 2, pos.getZ() >> 2).equals(neighbor),
                    "Neighbor chunk retains biome");
        });
    }
}
