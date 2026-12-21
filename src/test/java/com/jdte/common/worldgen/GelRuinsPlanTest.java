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
            if (x < 0 || x >= 144 || z < 0 || z >= 144 || at(x,y-1,z) == null) return false;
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
            assertTrue(skin > 1000, "Decorative surfaces should retain real pattern coatings");
        }
    }

    @Test void entranceFramesTheExposedDropAndBrokenGlasshouse() {
        long seed=1;
        while (GelRuinsSelections.roll(seed,0,4)!=0) seed++;
        var p=plan(GelRuinsVariant.OVERWORLD,seed);
        for (int y : new int[]{26,35,45,54}) {
            int z=128;
            while (z>72 && p.state(72,y,z).isAir()) z--;
            var face=p.state(72,y,z);
            assertTrue(face.is(Blocks.SLIME_BLOCK) || face.is(Blocks.LIME_STAINED_GLASS),
                    "Vessel blocked at height " + y + " by " + face);
        }
        assertTrue(p.state(114,23,66).isAir(), "East greenhouse needs a breach");
        assertTrue(p.state(114,23,50).is(Blocks.LIGHT_BLUE_STAINED_GLASS));
        assertTrue(p.at(48,79,54).skin().getPath().equals("waxed_exposed_cut_copper"));
        assertTrue(p.state(96,50,90).isAir(), "Broken spire must stay broken");
        assertTrue(p.state(70,1,100).is(Blocks.LIME_STAINED_GLASS));
    }

    @Test void stairFlightMeetsTerrainInItsOwnChunkAtEveryRotation() {
        for (var rotation : net.minecraft.world.level.block.Rotation.values()) {
            int[] foot = GelRuinsPlan.rotate(72,143,rotation);
            for (int depth : new int[]{0, 4, 13}) {
                var canvas = new GelRuinsCanvas(foot[0]/16,foot[1]/16);
                GelRuinsPlan.landing(canvas,rotation,depth);
                for (int x=66;x<=78;x++) for (int z=128+depth;z<=143;z++) {
                    var pos = GelRuinsPlan.rotate(x,z,rotation);
                    assertEquals(foot[0]/16,pos[0]/16);
                    assertEquals(foot[1]/16,pos[1]/16);
                    assertTrue(canvas.at(pos[0]%16,-depth,pos[1]%16).state().is(Blocks.STONE_BRICKS));
                    assertTrue(canvas.at(pos[0]%16,1-depth,pos[1]%16).state().isAir());
                }
            }
        }
    }

    @Test void allFarmStatesHaveExactSoilsAndUnobstructedBeds() {
        for (var variant : GelRuinsVariant.values()) {
            var covered = new HashSet<String>();
            var soils = new HashSet<String>();
            for (long seed = 1; seed < 5000 && (covered.size() < 12 || soils.size() < 8); seed++) {
                int size = variant.farmSize(GelRuinsSelections.roll(seed, 1, 100));
                int orientation = GelRuinsSelections.roll(seed, 0, 4);
                int roll = GelRuinsSelections.roll(seed, 2, 100);
                String id = GelRuinsSelections.soil(roll, GelRuinsSelections.roll(seed, 3, 2));
                boolean newSoil = size > 0 && soils.add(id);
                if (!covered.add(size + "/" + orientation) && !newSoil) continue;
                var rotation = net.minecraft.world.level.block.Rotation.values()[orientation];
                var p = plan(variant, seed);
                for (int i = 0; i < 64; i++) {
                    int[] pos = GelRuinsPlan.rotate(24 + i / 16 % 2 * 7 + i % 4, 58 + i / 32 * 6 + i / 4 % 4, rotation);
                    var floor = p.state(pos[0],0,pos[1]);
                    var crop = p.state(pos[0],1,pos[1]);
                    assertEquals(i < size, crop.getBlock() instanceof net.minecraft.world.level.block.CropBlock);
                    assertFalse(crop.is(Blocks.COARSE_DIRT) || crop.is(Blocks.ROOTED_DIRT));
                    if (i < size) {
                        assertEquals(roll >= 88 && i >= 8 ? "jdte:rockmarrow_soil" : id,
                                BuiltInRegistries.BLOCK.getKey(floor.getBlock()).toString());
                        assertFalse(floor.getOptionalValue(com.jdte.common.blocks.GooSoilBlock.AUTO_HARVEST).orElse(false),
                                "Unclaimed JDTE soil must not spawn loose harvests");
                        assertTrue(p.state(pos[0],2,pos[1]).isAir(), "Obstructed crop");
                    }
                }
                for (int z=57;z<=68;z++) {
                    int[] pos=GelRuinsPlan.rotate(29,z,rotation);
                    assertTrue(p.space(pos[0],1,pos[1]) && p.space(pos[0],2,pos[1]), "Blocked farm aisle");
                }
            }
            assertEquals(12,covered.size());
            assertEquals(8,soils.size());
        }
    }

    @Test void galleryStairsKeepTheirFullWidthAndHeadroom() {
        long seed=1;
        while (GelRuinsSelections.roll(seed,0,4)!=0) seed++;
        var p=plan(GelRuinsVariant.OVERWORLD,seed);
        for (int x=41;x<=44;x++) for (int i=1;i<=32;i++) {
            int z=54+i+(i>16?1:0);
            assertTrue(p.state(x,i,z).getBlock() instanceof net.minecraft.world.level.block.StairBlock);
            for (int dy=1;dy<=3;dy++) assertTrue(p.state(x,i+dy,z).isAir(),"Blocked step "+i);
        }
    }

    @Test void bothOuterGalleriesAndTheUndergroundStairsAreUnobstructed() {
        long seed=1;
        while (GelRuinsSelections.roll(seed,0,4)!=0) seed++;
        for (var variant : GelRuinsVariant.values()) {
            var p=plan(variant,seed);
            if (variant!=GelRuinsVariant.OVERWORLD) {
                for (int i=1;i<=32;i++) for (int x=42;x<=45;x++) {
                    int z=89-i-(i>16?1:0);
                    assertTrue(p.state(x,i,z).getBlock() instanceof net.minecraft.world.level.block.StairBlock);
                    for (int j=1;j<=3;j++) assertTrue(p.space(x,i+j,z),variant+" gallery "+x+","+(i+j)+","+z);
                }
            }
            for (int i=1;i<=12;i++) for (int x=53;x<=56;x++) {
                assertTrue(p.state(x,-i,77+i).getBlock() instanceof net.minecraft.world.level.block.StairBlock);
                for (int j=1;j<=3;j++) assertTrue(p.space(x,j-i,77+i),variant+" basement "+x+","+(j-i)+","+(77+i));
            }
        }
    }

    @Test void phaseDoorsHaveAFullWidthApproachInAllDimensions() {
        for (var variant : GelRuinsVariant.values()) for (int r=0;r<4;r++) {
            long seed=1;
            while (GelRuinsSelections.roll(seed,0,4)!=r || GelRuinsSelections.roll(seed,50,3)!=2) seed++;
            var p=plan(variant,seed);
            var rotation=net.minecraft.world.level.block.Rotation.values()[r];
            for (int[] corner : new int[][]{{116,0,72},{20,0,80},{80,0,28},{74,-12,50},{68,32,43}}) {
                for (int dx=2;dx<=5;dx++) for (int dz=8;dz<=10;dz++) for (int dy=1;dy<=3;dy++) {
                    int[] pos=GelRuinsPlan.rotate(corner[0]+dx,corner[2]+dz,rotation);
                    var state=p.state(pos[0],corner[1]+dy,pos[1]);
                    assertTrue(dz==8 ? state.is(JDTEBlocks.PHASE_BLOCK.get()) : state.isAir(),
                            variant+" door "+Arrays.toString(corner)+" blocked by "+state);
                }
            }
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

    @Test void pumpHallFloorIsLitEvenWithoutSkylight() {
        // Conservative propagation. Even transparent blocks are treated as opaque.
        for (var variant : GelRuinsVariant.values()) for (long seed : new long[]{1,2,3,6}) {
            var p=plan(variant,seed);
            int[][][] lux=new int[48][13][48];
            var work=new ArrayDeque<BlockPos>();
            for (int x=0;x<48;x++) for (int z=0;z<48;z++) for (int y=0;y<=12;y++) {
                var voxel=p.at(x+48,y-12,z+48);
                if (voxel==null) continue;
                int value=Math.max(voxel.light(),voxel.state().getLightEmission(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO));
                if (value>0) {
                    lux[x][y][z]=value;
                    work.add(new BlockPos(x,y,z));
                }
            }
            while (!work.isEmpty()) {
                var from=work.removeFirst();
                int level=lux[from.getX()][from.getY()][from.getZ()]-1;
                for (var side : net.minecraft.core.Direction.values()) {
                    var to=from.relative(side);
                    int x=to.getX(),y=to.getY(),z=to.getZ();
                    if (x<0 || x>=48 || y<0 || y>12 || z<0 || z>=48 || lux[x][y][z]>=level) continue;
                    if (!p.state(x+48,y-12,z+48).isAir()) continue;
                    lux[x][y][z]=level;
                    work.add(to);
                }
            }
            for (int x=1;x<47;x++) for (int z=1;z<47;z++) {
                if (!p.state(x+48,-11,z+48).isAir() || !p.state(x+48,-10,z+48).isAir()) continue;
                assertTrue(lux[x][1][z]>=5,variant+" seed "+seed+" dark tile "+(48+x)+","+(48+z)+" light "+lux[x][1][z]);
            }
        }
    }

    @Test void exportArchitectureForVisualReview() throws Exception {
        var folder = java.nio.file.Path.of("build/reports/gel-ruins");
        java.nio.file.Files.createDirectories(folder);
        for (var variant : GelRuinsVariant.values()) {
            var plan = plan(variant, 6);
            {
                var canonical = plan(variant, java.util.stream.LongStream.iterate(1, i -> i + 1)
                        .filter(i -> GelRuinsSelections.roll(i,0,4)==0).findFirst().orElseThrow());
                try (var out = java.nio.file.Files.newBufferedWriter(folder.resolve(variant.getSerializedName()+".csv"))) {
                    for (int y=-32;y<=79;y++) for (int z=0;z<144;z++) for (int x=0;x<144;x++) {
                        var v=canonical.at(x,y,z);
                        if (v==null || v.state().isAir()) continue;
                        out.write(x+","+y+","+z+","+(v.skin()==null ? BuiltInRegistries.BLOCK.getKey(v.state().getBlock()) : v.skin()).getPath()+","+v.light()+"\n");
                    }
                }
            }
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
        for (var variant : GelRuinsVariant.values()) for (long seed : new long[]{1, 2, 3, 4, 5, 6}) {
            var plan = plan(variant, seed);
            var targets = new ArrayList<BlockPos>();
            for (int y = -12; y <= 65; y++) for (int z = 0; z < 144; z++) for (int x = 0; x < 144; x++) {
                if (plan.state(x, y, z).is(Blocks.CHEST)) targets.add(new BlockPos(x, y, z));
            }
            // Start at the foot of the actual staircase in each rotation.
            BlockPos start = switch (GelRuinsSelections.roll(seed,0,4)) {
                case 0 -> new BlockPos(72,-14,143);
                case 1 -> new BlockPos(0,-14,72);
                case 2 -> new BlockPos(71,-14,0);
                default -> new BlockPos(143,-14,71);
            };
            assertTrue(plan.stand(start.getX(),start.getY(),start.getZ()));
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
                    variant+" unreachable chest at " + chest + ", seed " + seed + ", reached heights "
                            + visited.stream().collect(java.util.stream.Collectors.groupingBy(BlockPos::getY, java.util.TreeMap::new, java.util.stream.Collectors.counting())));
        }
    }
}
