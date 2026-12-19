package com.jdte.common.worldgen;

import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.jdte.common.blocks.BioMotherRockBlock;
import com.jdte.common.blocks.PhaseBlock;
import com.jdte.setup.JDTEBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Immutable architectural drawings, indexed by chunk once. No per-world cache or runtime controller. */
public final class GelRuinsPlan {
    public static final int SIZE = 144;
    public static final int MIN_Y = -32;
    public static final int MAX_Y = 79;
    public record Voxel(BlockState state, ResourceLocation skin, int light, CompoundTag data, boolean update) {
        public Voxel(BlockState state) { this(state, null, 0, null, false); }
        Voxel rotated(Rotation rotation) { return new Voxel(state.rotate(rotation), skin, light, data, update); }
    }
    public record Fill(int x1, int y1, int z1, int x2, int y2, int z2, Voxel voxel) {
        public Fill {
            if (x1 < 0 || z1 < 0 || x2 >= SIZE || z2 >= SIZE || y1 < MIN_Y || y2 > MAX_Y
                    || x1 > x2 || y1 > y2 || z1 > z2) throw new IllegalArgumentException("Invalid gel ruins fill");
        }
        Fill rotated(Rotation rotation) {
            int[] a = rotate(x1, z1, rotation), b = rotate(x2, z2, rotation);
            return new Fill(Math.min(a[0], b[0]), y1, Math.min(a[1], b[1]), Math.max(a[0], b[0]), y2,
                    Math.max(a[1], b[1]), voxel.rotated(rotation));
        }
    }
    private record Palette(BlockState wall, BlockState floor, BlockState frame, BlockState trim, BlockState glass, BlockState stairs) {
        static Palette of(GelRuinsVariant variant) {
            return switch (variant) {
                case OVERWORLD -> new Palette(state(Blocks.STONE_BRICKS), state(Blocks.POLISHED_ANDESITE), state(Blocks.WAXED_WEATHERED_CUT_COPPER),
                        state(Blocks.CHISELED_STONE_BRICKS), state(Blocks.CYAN_STAINED_GLASS), state(Blocks.STONE_BRICK_STAIRS));
                case NETHER -> new Palette(state(Blocks.POLISHED_BLACKSTONE_BRICKS), state(Blocks.SMOOTH_BASALT), state(Blocks.RED_NETHER_BRICKS),
                        state(Blocks.CHISELED_POLISHED_BLACKSTONE), state(Blocks.ORANGE_STAINED_GLASS), state(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS));
                case END -> new Palette(state(Blocks.END_STONE_BRICKS), state(Blocks.SMOOTH_QUARTZ), state(Blocks.PURPUR_PILLAR),
                        state(Blocks.CHISELED_QUARTZ_BLOCK), state(Blocks.PURPLE_STAINED_GLASS), state(Blocks.PURPUR_STAIRS));
            };
        }
    }
    // Only inert full cubes are substituted. The genuine surfaces remain removable by Restore Goo.
    private static final class Finishes {
        static final java.util.Map<BlockState, Voxel> COATED = create();

        private static java.util.Map<BlockState, Voxel> create() {
            var map = new java.util.IdentityHashMap<BlockState, Voxel>();
            for (Block material : new Block[]{Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_WEATHERED_CUT_COPPER,
                    Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.PURPUR_BLOCK, Blocks.RED_NETHER_BRICKS,
                    Blocks.CHISELED_TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.CHISELED_STONE_BRICKS,
                    Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE,
                    Blocks.CALCITE, Blocks.BOOKSHELF, Blocks.CARTOGRAPHY_TABLE, Blocks.DARK_OAK_PLANKS}) {
                map.put(state(material), new Voxel(state(Blocks.STONE_BRICKS),
                        BuiltInRegistries.BLOCK.getKey(material), 0, null, false));
            }
            return map;
        }
    }

    private static final BlockState AIR = state(Blocks.AIR);
    private final Palette p;
    private final GelRuinsVariant variant;
    private final List<Fill> fills = new ArrayList<>();

    private GelRuinsPlan(GelRuinsVariant variant) { this.variant = variant; p = Palette.of(variant); }
    private static BlockState state(Block block) { return block.defaultBlockState(); }
    void box(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        Voxel finish = Finishes.COATED.get(state);
        box(x1, y1, z1, x2, y2, z2, finish == null ? new Voxel(state) : finish);
    }
    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Voxel voxel) {
        fills.add(new Fill(x1, y1, z1, x2, y2, z2, voxel));
    }
    private void block(int x, int y, int z, BlockState state) { box(x, y, z, x, y, z, state); }
    private void special(int x, int y, int z, BlockState state, ResourceLocation skin, int light, CompoundTag data, boolean update) {
        box(x, y, z, x, y, z, new Voxel(state, skin, light, data, update));
    }
    void light(int x, int y, int z, int brightness) { special(x, y, z, p.trim, null, brightness, null, false); }
    private void skin(int x, int y, int z, BlockState state, BlockState material) {
        special(x, y, z, state, BuiltInRegistries.BLOCK.getKey(material.getBlock()), 0, null, false);
    }

    private void room(int x1, int y, int z1, int x2, int top, int z2) {
        box(x1, y, z1, x2, top, z2, p.wall);
        box(x1 + 1, y + 1, z1 + 1, x2 - 1, top - 1, z2 - 1, AIR);
        box(x1, y, z1, x2, y, z2, p.floor);
        box(x1, top, z1, x2, top, z2, p.frame);
    }

    private void windows(int x1, int z1, int x2, int z2, int low, int high) {
        for (int x = x1 + 4; x < x2 - 2; x += 6) {
            box(x, low, z1, x + 1, high, z1, p.glass);
            box(x, low, z2, x + 1, high, z2, p.glass);
        }
        for (int z = z1 + 4; z < z2 - 2; z += 6) {
            box(x1, low, z, x1, high, z + 1, p.glass);
            box(x2, low, z, x2, high, z + 1, p.glass);
        }
    }

    private void tower(int x, int z) {
        room(x, 0, z, x + 15, 28, z + 15);
        windows(x, z, x + 15, z + 15, 4, 10);
        windows(x, z, x + 15, z + 15, 18, 24);
        box(x + 1, 16, z + 1, x + 14, 16, z + 14, p.floor);
        for (int dx : new int[]{0, 14}) for (int dz : new int[]{0, 14}) box(x + dx, 0, z + dz, x + dx + 1, 30, z + dz + 1, p.frame);
        for (int i = 0; i <= 15; i += 3) {
            block(x + i, 29, z, p.trim); block(x + i, 29, z + 15, p.trim);
            block(x, 29, z + i, p.trim); block(x + 15, 29, z + i, p.trim);
        }
        // Ladders are supported by the original wall and stop at the roof parapet.
        box(x + 2, 1, z + 1, x + 2, 28, z + 1, state(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        light(x + 7, 12, z, 12);
        light(x + 7, 12, z + 15, 12);
    }

    private void architecture(GelRuinsVariant variant) {
        if (variant == GelRuinsVariant.OVERWORLD) {
            new OverworldConservatory(this).draw();
        } else {
            originalHalls(variant);
        }
        new GelRuinsInterior(this, variant).furnish();
        workshop();
        fluidHall(variant);
        if (variant == GelRuinsVariant.OVERWORLD) sign(65, 2, 128, Direction.SOUTH, "entrance");
        else sign(65, 2, 126, Direction.NORTH, "entrance");
        sign(101, 2, 58, Direction.EAST, "pattern");
        sign(101, 2, 60, Direction.EAST, "glow");
        block(36, 1, 57, p.trim);
        block(36, 2, 57, p.trim);
        sign(36, 2, 58, Direction.SOUTH, "farm");
        sign(50, 2, 42, Direction.NORTH, "samples");
        sign(94, 2, 110, Direction.WEST, "fluid");
        sign(58, 2, 117, Direction.NORTH, "phase");
        sign(58, 2, 111, Direction.NORTH, "tide");
    }

    private void originalHalls(GelRuinsVariant variant) {
        box(8, -4, 8, 135, 0, 135, p.wall);
        box(9, 0, 9, 134, 0, 134, p.floor);
        if (variant == GelRuinsVariant.NETHER) box(8, 1, 8, 135, 36, 135, AIR);
        // Deep piers support the podium without filling the whole site's underground volume.
        for (int a = 12; a <= 128; a += 12) for (int b : new int[]{12, 128}) {
            box(a, MIN_Y, b, a + 2, 0, b + 2, p.frame);
            box(b, MIN_Y, a, b + 2, 0, a + 2, p.frame);
        }
        for (int b : new int[]{8, 134}) {
            box(8, 1, b, 135, 5, b + 1, p.wall);
            box(b, 1, 8, b + 1, 5, 135, p.wall);
        }
        // Four wings, four corner towers, a tall central nave and an underground service hall.
        room(48, -12, 48, 95, 0, 95);
        room(16, 0, 48, 43, 20, 95);
        room(100, 0, 48, 127, 20, 95);
        room(48, 0, 16, 95, 20, 43);
        room(48, 0, 100, 95, 20, 127);
        windows(16, 48, 43, 95, 4, 14); windows(100, 48, 127, 95, 4, 14);
        windows(48, 16, 95, 43, 4, 14); windows(48, 100, 95, 127, 4, 14);
        for (int x : new int[]{12, 116}) for (int z : new int[]{12, 116}) tower(x, z);
        room(48, 0, 48, 95, 32, 95);
        windows(48, 48, 95, 95, 5, 13);
        windows(48, 48, 95, 95, 21, 28);
        // Roof lanterns illuminate and reveal each laboratory from the galleries above.
        for (int a : new int[]{22, 30, 38}) for (int b = 54; b <= 86; b += 8) {
            box(a, 20, b, a + 2, 20, b + 3, p.glass);
            box(143 - a - 2, 20, b, 143 - a, 20, b + 3, p.glass);
            box(b, 20, a, b + 3, 20, a + 2, p.glass);
            box(b, 20, 143 - a - 2, b + 3, 20, 143 - a, p.glass);
        }
        for (int y : new int[]{37, 50, 63}) {
            int low = y < 63 ? 60 : 64, high = y < 63 ? 83 : 79;
            for (int x : new int[]{low, high}) for (int z : new int[]{low, high}) box(x, y, z, x, Math.min(y + 10,73), z, p.frame);
        }
        // External ribs, buttresses and narrow luminous stone inlays establish the engineering silhouette.
        for (int i = 48; i <= 94; i += 6) {
            box(i, 1, 46, i + 1, 33, 48, p.frame);
            box(i, 1, 95, i + 1, 33, 97, p.frame);
            box(46, 1, i, 48, 33, i + 1, p.frame);
            box(95, 1, i, 97, 33, i + 1, p.frame);
        }
        // Ground-floor cross connects all four wings. The outer galleries connect the corner towers.
        box(16, 0, 67, 127, 0, 76, p.trim);
        box(67, 0, 16, 76, 0, 135, p.trim);
        box(16, 1, 68, 127, 5, 75, AIR);
        box(68, 1, 16, 75, 5, 135, AIR);
        for (int z : new int[]{20, 120}) {
            box(20, 0, z, 123, 0, z + 3, p.trim);
            box(20, 1, z, 123, 4, z + 3, AIR);
        }
        for (int x : new int[]{20, 120}) {
            box(x, 0, 20, x + 3, 0, 123, p.trim);
            box(x, 1, 20, x + 3, 4, 123, AIR);
        }
        // The apron remains within the same nine-chunk footprint and meets terrain up to 32 blocks below.
        box(68, 0, 136, 84, 0, 137, p.floor);
        for (int step = 0; step <= 32; step++) {
            int x = 83 - step;
            box(x, -step + 1, 138, x, -step + 3, 141, AIR);
            box(x, MIN_Y, 138, x, -step, 141, p.wall);
            box(x, -step, 138, x, -step, 141, p.stairs.setValue(StairBlock.FACING, Direction.EAST));
        }
        // Interior gallery, crossed bridges and two sixteen-step staircases.
        box(49, 16, 49, 94, 16, 52, p.floor); box(49, 16, 91, 94, 16, 94, p.floor);
        box(49, 16, 49, 52, 16, 94, p.floor); box(91, 16, 49, 94, 16, 94, p.floor);
        box(49, 16, 68, 94, 16, 75, p.floor); box(68, 16, 49, 75, 16, 94, p.floor);
        for (int x : new int[]{54, 86}) for (int step = 1; step <= 16; step++) {
            box(x, step, 51 + step, x + 3, step, 51 + step, p.stairs.setValue(StairBlock.FACING, Direction.SOUTH));
        }
        for (int step = 1; step <= 16; step++) {
            box(51 + step, 17 + step, 86, 51 + step, 35, 89, AIR);
            box(51 + step, 16 + step, 86, 51 + step, 16 + step, 89, p.stairs.setValue(StairBlock.FACING, Direction.EAST));
        }
        box(68, 32, 86, 71, 32, 89, p.floor);
        // Enclosed central culture column. Stained glass provides the visual liquid without fluid ticks.
        box(65, 1, 65, 78, 2, 78, p.frame);
        box(67, 3, 67, 76, 26, 76, p.glass);
        box(69, 3, 69, 74, 26, 74, state(Blocks.SLIME_BLOCK));
        for (int y : new int[]{3, 10, 18, 26}) {
            box(66, y, 66, 77, y, 66, p.frame); box(66, y, 77, 77, y, 77, p.frame);
            box(66, y, 66, 66, y, 77, p.frame); box(77, y, 66, 77, y, 77, p.frame);
        }
        // Bridges pass around the culture column, leaving a loop on each side.
        box(63, 16, 63, 80, 16, 80, p.floor);
        box(67, 16, 67, 76, 16, 76, p.glass);
        room(60, 33, 60, 83, 61, 83);
        windows(60, 60, 83, 83, 38, 45); windows(60, 60, 83, 83, 52, 58);
        box(61, 48, 61, 82, 48, 82, p.floor);
        box(62, 34, 61, 62, 61, 61, state(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        box(68, 33, 60, 75, 36, 60, AIR);
        room(64, 62, 64, 79, 73, 79);
        windows(64, 64, 79, 79, 65, 70);
        box(66, 63, 65, 66, 73, 65, state(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        box(68, 62, 64, 75, 65, 64, AIR);
        box(68, 74, 68, 75, 74, 75, p.frame);
        box(70, 75, 70, 73, 77, 73, p.trim);
        box(71, 78, 71, 72, 79, 72, p.glass);
        // A descending stair is a genuine opening through the ground floor.
        for (int step = 1; step <= 12; step++) {
            box(53, -step + 1, 77 + step, 56, 3, 77 + step, AIR);
            box(53, -step, 77 + step, 56, -step, 77 + step, p.stairs.setValue(StairBlock.FACING, Direction.NORTH));
        }
        // Permanent brush coatings provide most illumination without a scheduled emitter per light.
        for (int a = 18; a <= 126; a += 6) {
            for (int b : new int[]{18, 125}) { light(a, 0, b, 13); light(b, 0, a, 13); }
        }
        for (int a = 51; a <= 93; a += 6) {
            for (int b : new int[]{51, 92}) {
                light(a, 0, b, 13); light(b, 0, a, 13);
                light(a, 16, b, 13); light(b, 16, a, 13);
                light(a, -12, b, 12); light(b, -12, a, 12);
            }
        }
        for (int a : new int[]{54, 60, 84, 90}) for (int b : new int[]{22, 36, 106, 120}) {
            light(a, 0, b, 14); light(b, 0, a, 14);
        }
        light(70, 48, 70, 14); light(73, 62, 73, 14);
    }

    private void sign(int x, int y, int z, Direction facing, String message) {
        CompoundTag text = new CompoundTag(), data = new CompoundTag();
        var messages = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < 4; i++) messages.add(net.minecraft.nbt.StringTag.valueOf(
                "{\"translate\":\"jdte.structure.gel_ruins." + message + "." + i + "\"}"));
        text.put("messages", messages);
        text.putString("color", "black");
        text.putBoolean("has_glowing_text", true);
        data.put("front_text", text);
        special(x, y, z, state(Blocks.OAK_WALL_SIGN).setValue(WallSignBlock.FACING, facing), null, 0, data, false);
    }

    private void workshop() {
        // Retextured stairs visibly retain their shape. The dormant sources can be fed by visitors.
        for (int i = 0; i < 5; i++) {
            skin(105 + i, 1, 79, p.stairs.setValue(StairBlock.FACING, Direction.NORTH), i < 3 ? p.frame : p.trim);
        }
        CompoundTag sample = new CompoundTag();
        sample.putString("sample", BuiltInRegistries.BLOCK.getKey(p.frame.getBlock()).toString());
        special(108, 1, 80, state(JDTEBlocks.PATTERN_GOO.get()).setValue(GooBlock_Base.ALIVE, false), null, 0, sample, false);
        block(113, 1, 80, state(JDTEBlocks.PATTERN_RESTORE_GOO.get()).setValue(GooBlock_Base.ALIVE, false));
        // A single bounded live colony and a deliberate gap demonstrate real spread without a controller.
        box(102, 2, 62, 106, 2, 62, p.trim);
        block(104, 2, 62, AIR);
        block(102, 3, 62, state(JDTEBlocks.GLOW_GOO.get()).setValue(BlockStateProperties.FACING, Direction.UP));
        light(107, 2, 62, 7);
        chest(109, 1, 59, "maintenance", 0);
    }

    private void fluidHall(GelRuinsVariant variant) {
        // Sources are confined in a short channel, away from stairs, loot, circuits and crop beds.
        BlockState fluid = state(variant == GelRuinsVariant.NETHER ? Blocks.LAVA : Blocks.WATER);
        box(78, 1, 104, 86, 4, 120, p.frame);
        box(79, 2, 105, 85, 3, 119, p.frame);
        box(82, 3, 106, 82, 3, 118, AIR);
        box(79, 3, 105, 79, 3, 119, p.glass);
        box(85, 3, 105, 85, 3, 119, p.glass);
        // At rest a closed inlet prevents all flowing-fluid work.
        block(82, 3, 106, fluid);
        box(80, 2, 107, 84, 4, 107, p.frame);
        block(82, 3, 107, state(JDTEBlocks.TIDE_GATE.get()).setValue(PhaseBlock.OPEN, false));
        box(81, 4, 108, 83, 4, 118, p.glass);
        box(81, 1, 118, 83, 2, 118, p.frame);
        block(82, 3, 112, state(JDTEBlocks.TIDE_GATE.get()).setValue(PhaseBlock.OPEN, false));
        // Floor-mounted lever powers only the inlet group. No clocks or always-running machines.
        block(81, 4, 107, state(Blocks.LEVER).setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.NORTH));
        block(81, 4, 112, state(Blocks.LEVER).setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, Direction.NORTH));
        // A full-height dry doorway demonstrates that living entities can pass through a closed tide gate.
        box(58, 1, 112, 64, 4, 112, p.wall);
        box(60, 1, 112, 62, 3, 112, state(JDTEBlocks.TIDE_GATE.get()).setValue(PhaseBlock.OPEN, false));
        box(60, 0, 110, 62, 0, 114, p.trim);
        // Independent, manually operated phase doorway.
        box(58, 1, 118, 64, 4, 118, p.wall);
        box(60, 1, 118, 62, 3, 118, state(JDTEBlocks.PHASE_BLOCK.get()));
    }

    private void chest(int x, int y, int z, String table, long seed) {
        CompoundTag tag = new CompoundTag();
        tag.putString("LootTable", "jdte:chests/gel_ruins/" + table);
        tag.putLong("LootTableSeed", GelRuinsSelections.mix(seed + x * 734287L + y * 912931L + z * 438289L));
        special(x, y, z, state(Blocks.CHEST).setValue(ChestBlock.FACING, Direction.SOUTH), null, 0, tag, false);
        box(x, y + 1, z, x, y + 2, z, AIR);
    }

    private void vault(int index, long seed) {
        int[][] locations = {{116, 0, 72}, {20, 0, 80}, {80, 0, 28}, {80, -12, 52}, {80, 32, 84}};
        if (variant == GelRuinsVariant.OVERWORLD && index == 4) locations[index] = new int[]{68,32,43};
        int x = locations[index][0], y = locations[index][1], z = locations[index][2];
        room(x, y, z, x + 8, y + 7, z + 8);
        if (variant == GelRuinsVariant.OVERWORLD && y >= 0) {
            for (int i = 0; i < 4; i++) {
                box(x + i, y + 7 + i, z, x + 8 - i, y + 7 + i, z + 8, i == 0 ? p.frame : p.wall);
                for (int dx : new int[]{i, 8 - i})
                    box(x + dx, y + 8 + i, z, x + dx, y + 8 + i, z + 8, p.frame);
            }
            for (int dx : new int[]{0,8}) box(x + dx,y + 1,z + 8,x + dx,y + 7,z + 8,p.trim);
            block(x+4,y+8,z+8,state(Blocks.VERDANT_FROGLIGHT));
        }
        // Recessed shelving and a backlit seal above the chest.
        for (int dx : new int[]{1,7}) {
            box(x+dx,y+1,z+1,x+dx,y+3,z+5,state(Blocks.BOOKSHELF));
            box(x+dx,y+4,z+1,x+dx,y+4,z+5,p.frame);
            light(x+dx,y+3,z+3,15);
        }
        box(x+3,y+1,z+1,x+5,y+4,z+1,state(Blocks.DEEPSLATE_TILES));
        block(x+4,y+3,z+1,state(Blocks.VERDANT_FROGLIGHT));
        block(x+4,y+4,z+1,p.frame);
        // South-facing panel has a distinctive, dim frame and retains a full three-block passage.
        for (int dx = 2; dx <= 5; dx++) for (int dy = 1; dy <= 3; dy++) {
            skin(x + dx, y + dy, z + 8, state(JDTEBlocks.PHASE_BLOCK.get()), p.wall);
        }
        light(x + 1, y + 2, z + 8, 5);
        light(x + 6, y + 2, z + 8, 5);
        light(x + 4, y, z + 4, 12);
        chest(x + 4, y + 1, z + 3, "hidden", seed);
    }

    private void farm(GelRuinsVariant variant, long seed) {
        int size = variant.farmSize(GelRuinsSelections.roll(seed, 1, 100));
        int soilRoll = GelRuinsSelections.roll(seed, 2, 100);
        String id = GelRuinsSelections.soil(soilRoll, GelRuinsSelections.roll(seed, 3, 2));
        BlockState soil = state(BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow());
        BlockState fallback = state(JDTEBlocks.ROCKMARROW_SOIL.get());
        // Four 4x4 beds. The west buttress ends at z=56 and the bench starts at z=73.
        for (int bed = 0; bed < 4; bed++) {
            int x = 24 + (bed % 2) * 7, z = 58 + (bed / 2) * 6;
            for (int end : new int[]{z - 1, z + 4}) {
                box(x - 1, 0, end, x + 4, 0, end, p.frame);
                for (int post : new int[]{x - 1, x + 4}) {
                    box(post, 1, end, post, 4, end, p.trim);
                }
                box(x - 1, 4, end, x + 4, 4, end, p.frame);
            }
            box(x + 1, 4, z, x + 1, 4, z + 3, p.frame);
            light(x + 1, 3, z + 1, 15);
            light(x + 1, 3, z + 2, 15);
            if (bed * 16 >= size) {
                // Empty propagation racks leave the floor visible. No soil or pretend crops.
                for (int row : new int[]{0,3}) {
                    box(x, 1, z + row, x + 2 + (bed + row) % 2, 1, z + row, state(Blocks.DARK_OAK_PLANKS));
                }
                block(x + bed % 3, 2, z, state(Blocks.MOSSY_COBBLESTONE));
                continue;
            }
            for (int dz = 0; dz < 4; dz++) for (int dx = 0; dx < 4; dx++) {
                boolean overflow = soilRoll >= 88 && bed * 16 + dz * 4 + dx >= 8;
                block(x + dx, 0, z + dz, overflow ? fallback : soil);
                block(x + dx, 1, z + dz, switch ((dz + bed) % 4) {
                    case 0 -> state(Blocks.CARROTS).setValue(CropBlock.AGE, 3);
                    case 1 -> state(Blocks.POTATOES).setValue(CropBlock.AGE, 5);
                    case 2 -> state(Blocks.BEETROOTS).setValue(BeetrootBlock.AGE, 2);
                    default -> state(Blocks.WHEAT).setValue(CropBlock.AGE, 7);
                });
            }
        }
    }

    private void specimens(long seed) {
        for (int i = 0; i < 6; i++) {
            int x = 55 + i % 3 * 12, z = 29 + i / 3 * 8;
            var selected = GelRuinsSelections.sample(GelRuinsSelections.MINERALS, GelRuinsSelections.roll(seed, 100 + i, 1000));
            box(x - 1, 1, z - 1, x + 1, 1, z + 1, p.frame);
            CompoundTag tag = new CompoundTag();
            tag.putString("source", "minecraft:" + selected.id());
            special(x, 2, z, state(JDTEBlocks.MINERAL_MOTHER_ROCK.get()), null, 0, tag, false);
            // Glass limits growth to one visible face. Mothers retain native random ticks.
            for (Direction direction : Direction.Plane.HORIZONTAL) block(x + direction.getStepX(), 2, z + direction.getStepZ(), p.glass);
            block(x, 3, z, p.glass);
            block(x, 2, z + 1, AIR);
            light(x, 0, z + 2, 12);
        }
        for (int i = 0; i < 2; i++) {
            int x = 106 + i * 12, z = 88;
            var selected = GelRuinsSelections.sample(GelRuinsSelections.BIOLOGICAL, GelRuinsSelections.roll(seed, 120 + i, 1000));
            box(x - 1, 1, z - 1, x + 1, 1, z + 1, p.frame);
            CompoundTag tag = new CompoundTag(), sample = new CompoundTag();
            sample.putString("type", "minecraft:" + selected.id());
            if (selected.id().equals("sheep")) sample.putString("color", "white");
            tag.put("sample", sample);
            special(x, 2, z, state(JDTEBlocks.BIO_MOTHER_ROCK.get()).setValue(BioMotherRockBlock.FORM, selected.form()), null, 0, tag, false);
            for (Direction direction : Direction.Plane.HORIZONTAL) block(x + direction.getStepX(), 2, z + direction.getStepZ(), p.glass);
            block(x, 3, z, p.glass);
            block(x, 2, z + 1, AIR);
        }
    }

    static int[] rotate(int x, int z, Rotation rotation) {
        return switch (rotation) {
            case NONE -> new int[]{x, z};
            case CLOCKWISE_90 -> new int[]{SIZE - 1 - z, x};
            case CLOCKWISE_180 -> new int[]{SIZE - 1 - x, SIZE - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, SIZE - 1 - x};
        };
    }

    // The whole 15-wide entrance fits in one chunk in every rotation.
    static void landing(GelRuinsCanvas canvas, Rotation rotation, int depth) {
        depth = Math.clamp(depth, 0, 15);
        if (depth == 15) return;
        canvas.draw(new Fill(65, MIN_Y, 128 + depth, 79, -depth, 143, new Voxel(state(Blocks.TUFF_BRICKS))).rotated(rotation));
        canvas.draw(new Fill(66, -depth, 128 + depth, 78, -depth, 143, new Voxel(state(Blocks.STONE_BRICKS))).rotated(rotation));
        canvas.draw(new Fill(66, 1 - depth, 128 + depth, 78, 5, 143, new Voxel(AIR)).rotated(rotation));
    }

    private static final class Drawings {
        static final List<List<List<Fill>>> INDEX = java.util.Arrays.stream(GelRuinsVariant.values())
                .map(Drawings::create).toList();

        static List<List<Fill>> create(GelRuinsVariant variant) {
            var plan = new GelRuinsPlan(variant);
            plan.architecture(variant);
            List<List<Fill>> tiles = new ArrayList<>();
            for (int i = 0; i < 81; i++) tiles.add(new ArrayList<>());
            for (var fill : plan.fills) {
                for (int tz = fill.z1 / 16; tz <= fill.z2 / 16; tz++)
                    for (int tx = fill.x1 / 16; tx <= fill.x2 / 16; tx++) tiles.get(tz * 9 + tx).add(fill);
            }
            return tiles.stream().map(List::copyOf).toList();
        }
    }

    public static GelRuinsCanvas canvas(GelRuinsVariant variant, long seed, int tileX, int tileZ) {
        Rotation rotation = Rotation.values()[GelRuinsSelections.roll(seed, 0, 4)];
        var canvas = new GelRuinsCanvas(tileX, tileZ);
        int[] source = rotate(tileX * 16, tileZ * 16, Rotation.values()[(4 - rotation.ordinal()) % 4]);
        var base = Drawings.INDEX.get(variant.ordinal()).get(source[1] / 16 * 9 + source[0] / 16);
        for (var fill : base) canvas.draw(rotation == Rotation.NONE ? fill : fill.rotated(rotation));
        var overlay = new GelRuinsPlan(variant);
        overlay.farm(variant, seed);
        overlay.specimens(seed);
        int[][] normal = {{36, 1, 86}, {112, 1, 56}, {56, 1, 24}, {56, 1, 122}, {24, 1, 25}, {124, 1, 25}, {24, 1, 124}, {124, 1, 124}};
        for (int[] pos : normal) overlay.chest(pos[0], pos[1], pos[2], "supplies", seed);
        for (int i = 0; i < 5; i++) if (GelRuinsSelections.hidden(seed, i)) overlay.vault(i, seed);
        for (var fill : overlay.fills) canvas.draw(fill.rotated(rotation));
        canvas.illuminateFloors();
        return canvas;
    }
}
