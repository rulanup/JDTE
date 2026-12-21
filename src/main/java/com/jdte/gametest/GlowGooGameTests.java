package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.items.GooBrushItem;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
    @GameTest(template = "solar_empty")
    public static void glowBrush(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var stack = JDTEItems.GLOW_GOO_BRUSH.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var p = new BlockPos(2, 1, 2);
        h.setBlock(p, Blocks.STONE);
        h.setBlock(p.east(), Blocks.BARREL);
        var barrel = h.getBlockEntity(p.east());
        var start = h.absolutePos(p);
        var end = start.east();
        h.assertTrue(GooBrushItem.isArea(stack) && GooBrushItem.validSize(start.offset(63, 7, 0), start)
                && !GooBrushItem.validSize(start.east(64), start)
                && !GooBrushItem.validSize(start, start.offset(8, 7, 7)), "Brush preview limits");
        var chunk = level.getChunkAt(start);
        GlowCoating.change(chunk, java.util.List.of(start), 9, start.above());
        for (boolean erase : new boolean[]{false, true}) {
            player.setShiftKeyDown(erase);
            for (var pos : java.util.List.of(end, start)) {
                var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            }
            h.assertTrue(GlowCoating.at(chunk, start) == (erase ? 9 : 15), "Lost overlapping light");
            h.assertTrue(GlowCoating.at(level.getChunkAt(end), end) == (erase ? 0 : 15), "Barrel light");
            h.assertTrue(h.getBlockEntity(p.east()) == barrel, "Barrel was replaced");
            var saved = chunk.getData(com.jdte.setup.JDTEAttachments.GLOW_COATING).serializeNBT(level.registryAccess());
            h.assertTrue(java.util.Arrays.stream(saved.getLongArray("relight")).anyMatch(k -> k == start.asLong()),
                    "Missing relight marker for temporary source");
            var restored = new GlowCoating();
            restored.deserializeNBT(level.registryAccess(), saved);
            long[] persisted = restored.serializeNBT(level.registryAccess()).getLongArray("keys");
            h.assertTrue(java.util.Arrays.stream(persisted).anyMatch(k -> k == start.asLong()) != erase,
                    "Wrong saved coatings");
        }
        GlowCoating.change(chunk, java.util.List.of(start), 0, start.above());
        h.succeed();
    }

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
