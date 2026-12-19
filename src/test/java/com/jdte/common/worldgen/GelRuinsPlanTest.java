package com.jdte.common.worldgen;

import com.jdte.common.blocks.PhaseBlock;
import com.jdte.setup.JDTEBlocks;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GelRuinsPlanTest {
    private record Plan(GelRuinsCanvas[][] tiles) {
        GelRuinsPlan.Voxel at(int x, int y, int z) {
            return x < 0 || x >= 144 || z < 0 || z >= 144 || y < GelRuinsPlan.MIN_Y || y > GelRuinsPlan.MAX_Y
                    ? null : tiles[z / 16][x / 16].at(x % 16, y, z % 16);
        }
        BlockState state(int x, int y, int z) {
            var voxel = at(x, y, z);
            return voxel == null ? (y > 0 ? Blocks.AIR : Blocks.STONE).defaultBlockState() : voxel.state();
        }
        boolean space(int x, int y, int z) {
            var state = state(x, y, z);
            return state.isAir() || state.getBlock() instanceof PhaseBlock || state.getBlock() instanceof LadderBlock;
        }
        boolean stand(int x, int y, int z) {
            if (x < 8 || x > 135 || z < 8 || z > 135) return false;
            return space(x, y, z) && space(x, y + 1, z) && (!space(x, y - 1, z) || state(x, y, z).getBlock() instanceof LadderBlock);
        }
    }

    private Plan plan(GelRuinsVariant variant, long seed) {
        var tiles = new GelRuinsCanvas[9][9];
        for (int z = 0; z < 9; z++) for (int x = 0; x < 9; x++) tiles[z][x] = GelRuinsPlan.canvas(variant, seed, x, z);
        return new Plan(tiles);
    }

    @Test void everyRotationAndDimensionKeepsLootSamplesAndBoundedLiveBlocks() {
        var rotations = new HashMap<Integer, Long>();
        for (long seed = 1; rotations.size() < 4; seed++) rotations.putIfAbsent(GelRuinsSelections.roll(seed, 0, 4), seed);
        for (var variant : GelRuinsVariant.values()) for (long seed : rotations.values()) {
            var plan = plan(variant, seed);
            int chests = 0, hidden = 0, minerals = 0, biological = 0, glow = 0, crops = 0, skin = 0;
            for (int y = GelRuinsPlan.MIN_Y; y <= GelRuinsPlan.MAX_Y; y++) for (int z = 0; z < 144; z++) for (int x = 0; x < 144; x++) {
                var voxel = plan.at(x, y, z);
                if (voxel == null) continue;
                if (voxel.skin() != null) skin++;
                var state = voxel.state();
                if (state.is(Blocks.CHEST)) {
                    chests++;
                    assertNotNull(voxel.data());
                    if (voxel.data().getString("LootTable").endsWith("hidden")) hidden++;
                    assertTrue(plan.space(x, y + 1, z), "Chest lid obstructed");
                    assertFalse(plan.state(x, y - 1, z).isAir(), "Floating chest");
                }
                if (state.is(JDTEBlocks.MINERAL_MOTHER_ROCK.get())) {
                    minerals++;
                    assertTrue(BuiltInRegistries.BLOCK.containsKey(net.minecraft.resources.ResourceLocation.parse(voxel.data().getString("source"))));
                }
                if (state.is(JDTEBlocks.BIO_MOTHER_ROCK.get())) {
                    biological++;
                    assertTrue(com.jdte.common.items.EntitySample.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, voxel.data().get("sample")).isSuccess());
                }
                if (state.is(JDTEBlocks.PATTERN_GOO.get()) || state.is(JDTEBlocks.PATTERN_RESTORE_GOO.get()))
                    assertFalse(state.getValue(com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base.ALIVE), "Pattern sources must begin dormant");
                if (state.is(JDTEBlocks.GLOW_GOO.get())) glow++;
                if (state.getBlock() instanceof net.minecraft.world.level.block.CropBlock) crops++;
                assertFalse(state.is(JDTEBlocks.CREATIVE_ENERGY_CELL.get()), "Creative display block bypasses loot probability");
            }
            assertEquals(6, minerals, variant + " mineral specimens");
            assertEquals(2, biological, variant + " biological specimens");
            assertEquals(1, glow, "Only one bounded live light colony per structure");
            assertEquals(9 + hidden, chests);
            assertTrue(hidden >= 3 && hidden <= 5);
            assertTrue(crops <= 64);
            assertTrue(skin >= hidden * 12);
        }
    }

    @Test void cropsHaveNearbyPermanentGrowLights() {
        for (long seed = 1; seed <= 6; seed++) {
            var plan = plan(GelRuinsVariant.NETHER, seed);
            var lights = new ArrayList<BlockPos>();
            var crops = new ArrayList<BlockPos>();
            for (int y = 0; y <= 5; y++) for (int z = 0; z < 144; z++) for (int x = 0; x < 144; x++) {
                var voxel = plan.at(x, y, z);
                if (voxel == null) continue;
                if (voxel.light() == 15) lights.add(new BlockPos(x,y,z));
                if (voxel.state().getBlock() instanceof net.minecraft.world.level.block.CropBlock) crops.add(new BlockPos(x,y,z));
            }
            for (var crop : crops) assertTrue(lights.stream().anyMatch(light -> light.distManhattan(crop) <= 6), "Crop lacks a grow light " + crop);
        }
    }

    @Test void exportArchitectureForVisualReview() throws Exception {
        var folder = java.nio.file.Path.of("build/reports/gel-ruins");
        java.nio.file.Files.createDirectories(folder);
        for (var variant : GelRuinsVariant.values()) {
            var plan = plan(variant, 6);
            for (int ceiling : new int[]{79, 14}) {
                var rows = new StringBuilder("x,y,z,block\n");
                for (int z = 0; z < 144; z++) for (int x = 0; x < 144; x++) for (int y = ceiling; y >= 0; y--) {
                    var voxel = plan.at(x,y,z);
                    if (voxel == null || voxel.state().isAir()) continue;
                    rows.append(x).append(',').append(y).append(',').append(z).append(',')
                            .append(BuiltInRegistries.BLOCK.getKey(voxel.state().getBlock())).append('\n');
                    break;
                }
                java.nio.file.Files.writeString(folder.resolve(variant.getSerializedName() + "-" + ceiling + ".csv"), rows);
            }
        }
    }

    @Test void everyChestCanBeReachedOnFootUsingManualDoorsAndLadders() {
        // Solid ground and open sky model the accepted site. Paths must stay inside the podium.
        for (long seed : new long[]{1, 2, 3, 4, 5, 6}) {
            var plan = plan(GelRuinsVariant.OVERWORLD, seed);
            var targets = new ArrayList<BlockPos>();
            for (int y = -12; y <= 65; y++) for (int z = 0; z < 144; z++) for (int x = 0; x < 144; x++) {
                if (plan.state(x, y, z).is(Blocks.CHEST)) targets.add(new BlockPos(x, y, z));
            }
            BlockPos start = null;
            for (int x = 0; x < 144 && start == null; x++) for (int z : new int[]{8, 135}) if (plan.stand(x, 1, z)) { start = new BlockPos(x, 1, z); break; }
            if (start == null) for (int z = 0; z < 144 && start == null; z++) for (int x : new int[]{8, 135}) if (plan.stand(x, 1, z)) { start = new BlockPos(x, 1, z); break; }
            assertNotNull(start);
            Set<BlockPos> visited = new HashSet<>();
            var queue = new ArrayDeque<BlockPos>();
            queue.add(start); visited.add(start);
            while (!queue.isEmpty()) {
                var pos = queue.removeFirst();
                for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int dy = -1; dy <= 1; dy++) {
                    var next = pos.relative(direction).above(dy);
                    if (!plan.stand(next.getX(), next.getY(), next.getZ()) || visited.contains(next)) continue;
                    if (dy > 0 && !plan.space(pos.getX(), pos.getY() + 2, pos.getZ())) continue;
                    visited.add(next); queue.add(next);
                }
                if (plan.state(pos.getX(), pos.getY(), pos.getZ()).getBlock() instanceof LadderBlock) for (int dy : new int[]{-1, 1}) {
                    var next = pos.above(dy);
                    if (plan.stand(next.getX(), next.getY(), next.getZ()) && visited.add(next)) queue.add(next);
                }
            }
            for (var chest : targets) assertTrue(net.minecraft.core.Direction.Plane.HORIZONTAL.stream().anyMatch(d -> visited.contains(chest.relative(d))),
                    "Unreachable chest at " + chest + ", seed " + seed + ", reached heights "
                            + visited.stream().collect(java.util.stream.Collectors.groupingBy(BlockPos::getY, java.util.TreeMap::new, java.util.stream.Collectors.counting())));
        }
    }
}
