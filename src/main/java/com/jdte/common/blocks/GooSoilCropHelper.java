package com.jdte.common.blocks;

import com.jdte.common.manager.GooSoilManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.common.CommonHooks;

/** One soil pulse. Batch age changes and merge the loot from multiple harvests before dispatch. */
final class GooSoilCropHelper {
    private GooSoilCropHelper() {}

    static boolean ready(BlockState state) {
        if (state.getBlock() instanceof AttachedStemBlock) return true;
        if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
        var age = ageProperty(state);
        return age != null && state.getValue(age) == age.getPossibleValues().size() - 1;
    }

    // Non-CropBlock plants with a conventional single-block age property.
    private static IntegerProperty ageProperty(BlockState state) {
        if (state.is(Blocks.NETHER_WART) || state.is(Blocks.SWEET_BERRY_BUSH)) return NetherWartBlock.AGE;
        if (!state.is(BlockTags.CROPS) || state.getBlock() instanceof StemBlock
                || state.getBlock() instanceof DoublePlantBlock) return null;
        var property = state.getBlock().getStateDefinition().getProperty("age");
        return property instanceof IntegerProperty age && age.getPossibleValues().contains(0) ? age : null;
    }

    static void process(ServerLevel level, BlockPos soil, int stages, boolean auto, RandomSource random) {
        BlockPos pos = soil.above();
        BlockState plant = level.getBlockState(pos);
        if (plant.isAir() || plant.hasBlockEntity()) return;
        boolean stalk = plant.getBlock() instanceof SugarCaneBlock || plant.getBlock() instanceof CactusBlock
                || plant.is(Blocks.BAMBOO) || plant.is(Blocks.BAMBOO_SAPLING);
        if (stages == 0 && !stalk && !ready(plant)) return;
        boolean stem = plant.getBlock() instanceof StemBlock || plant.getBlock() instanceof AttachedStemBlock;
        boolean crop = plant.getBlock() instanceof CropBlock || ageProperty(plant) != null;
        if (!stalk && !stem && !crop && !plant.is(BlockTags.CROPS)) return;
        auto = auto && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS) && !level.restoringBlockSnapshots;
        if (auto && (stalk || stem || crop) && !GooSoilManager.get(level).prepare(level, soil)) {
            // Keep crops in the world until we can route the entire harvest, including carry-over growth.
            if (stages > 0) GooSoilManager.get(level).deferGrowth(soil);
            level.scheduleTick(soil, level.getBlockState(soil).getBlock(), 1);
            return;
        }
        var drops = new ArrayList<ItemStack>();
        if (stem) {
            stem(level, pos, plant, stages, auto, random, drops);
        } else if (stalk) {
            stalk(level, pos, plant, stages, auto, random, drops);
        } else if (crop) {
            crop(level, pos, plant, stages, auto, drops);
        } else {
            // Keep custom growth logic for crops that do not expose a simple age.
            for (int i = 0; i < stages && plant.isRandomlyTicking(); i++) {
                plant.randomTick(level, pos, random);
                var next = level.getBlockState(pos);
                if (!next.is(plant.getBlock())) break;
                plant = next;
            }
        }
        if (drops.isEmpty()) return;
        GooSoilManager.get(level).insert(soil, drops);
        BlockPos output = plant.getBlock() instanceof CactusBlock ? pos.above() : pos;
        for (var stack : drops) if (!stack.isEmpty()) Block.popResource(level, output, stack);
    }

    private static void crop(ServerLevel level, BlockPos pos, BlockState plant, int stages,
                             boolean auto, List<ItemStack> drops) {
        CropBlock crop = plant.getBlock() instanceof CropBlock c ? c : null;
        IntegerProperty property = crop == null ? ageProperty(plant) : null;
        int max = crop == null ? property.getPossibleValues().size() - 1 : crop.getMaxAge();
        if (max <= 0) return;
        while (true) {
            int age = crop == null ? plant.getValue(property) : crop.getAge(plant);
            if (age < max) {
                if (stages == 0) return;
                int advance = Math.min(stages, max - age);
                stages -= advance;
                var next = crop == null ? plant.setValue(property, age + advance) : crop.getStateForAge(age + advance);
                if (!grow(level, pos, plant, next) || !next.is(plant.getBlock()) || age + advance < max) return;
                plant = next;
            }
            if (!auto) return;
            var loot = Block.getDrops(plant, level, pos, null);
            // Pay for the replant from this harvest, including crops whose produce is the seed.
            for (var stack : loot) {
                if (stack.getItem() instanceof BlockItem seed && plant.is(seed.getBlock())) {
                    stack.shrink(1);
                    break;
                }
            }
            var seedling = crop == null ? plant.setValue(property, 0) : crop.getStateForAge(0);
            if (plant == seedling || level.getBlockState(pos) != plant || !level.setBlockAndUpdate(pos, seedling)) return;
            merge(drops, loot);
            if (stages == 0 || level.getBlockState(pos) != seedling || !seedling.is(plant.getBlock())) return;
            plant = seedling;
        }
    }

    private static boolean grow(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        if (!CommonHooks.canCropGrow(level, pos, before, true) || level.getBlockState(pos) != before
                || !level.setBlock(pos, after, Block.UPDATE_CLIENTS)) return false;
        CommonHooks.fireCropGrowPost(level, pos, before);
        return level.getBlockState(pos) == after;
    }

    private static void stem(ServerLevel level, BlockPos pos, BlockState plant, int stages, boolean auto,
                             RandomSource random, List<ItemStack> drops) {
        if (plant.getBlock() instanceof StemBlock) {
            int age = plant.getValue(StemBlock.AGE);
            int advance = Math.min(stages, 7 - age);
            if (advance > 0 && !grow(level, pos, plant, plant.setValue(StemBlock.AGE, age + advance))) return;
            // Vanilla chooses a legal fruit position and attaches the stem.
            if (stages > advance) level.getBlockState(pos).randomTick(level, pos, random);
            plant = level.getBlockState(pos);
        }
        if (!auto || !(plant.getBlock() instanceof AttachedStemBlock)) return;
        BlockPos fruit = pos.relative(plant.getValue(HorizontalDirectionalBlock.FACING));
        if (!level.hasChunkAt(fruit)) return;
        var state = level.getBlockState(fruit);
        if ((plant.is(Blocks.ATTACHED_PUMPKIN_STEM) && state.is(Blocks.PUMPKIN))
                || (plant.is(Blocks.ATTACHED_MELON_STEM) && state.is(Blocks.MELON))) {
            cut(level, fruit, state, drops);
        }
    }

    private static void stalk(ServerLevel level, BlockPos root, BlockState plant, int stages, boolean auto,
                              RandomSource random, List<ItemStack> drops) {
        boolean bamboo = plant.is(Blocks.BAMBOO) || plant.is(Blocks.BAMBOO_SAPLING);
        Block type = bamboo ? Blocks.BAMBOO : plant.getBlock();
        BlockPos top = root;
        int limit = bamboo ? 16 : 3;
        while (top.getY() - root.getY() < limit - 1 && level.getBlockState(top.above()).is(type)) top = top.above();
        if (level.getBlockState(top.above()).is(type)) return;
        if (auto) {
            // Cut from the top so unsupported sections never drop a second time.
            while (!top.equals(root)) {
                var segment = level.getBlockState(top);
                if (!segment.is(type) || !cut(level, top, segment, drops)) return;
                top = top.below();
            }
        }
        if (stages == 0 || !level.isEmptyBlock(top.above())) return;
        var tip = level.getBlockState(top);
        if (bamboo) {
            if (tip.is(Blocks.BAMBOO_SAPLING)) {
                ((BambooSaplingBlock) Blocks.BAMBOO_SAPLING).performBonemeal(level, random, top, tip);
            } else if (tip.is(Blocks.BAMBOO)) {
                tip.randomTick(level, top, random);
            }
        } else if (tip.is(type) && !top.equals(root.above(2))) {
            int age = tip.getValue(SugarCaneBlock.AGE);
            int advance = Math.min(15 - age, stages);
            if (advance > 0 && !grow(level, top, tip, tip.setValue(SugarCaneBlock.AGE, age + advance))) return;
            if (stages > advance) {
                level.getBlockState(top).randomTick(level, top, random);
                int remainder = stages - advance - 1;
                if (auto && remainder > 0 && level.getBlockState(root.above()).is(type)) {
                    var base = level.getBlockState(root);
                    if (base.is(type)) grow(level, root, base, base.setValue(SugarCaneBlock.AGE, remainder));
                }
            }
        }
        if (auto && level.getBlockState(root.above()).is(type)) cut(level, root.above(), level.getBlockState(root.above()), drops);
    }

    private static boolean cut(ServerLevel level, BlockPos pos, BlockState state, List<ItemStack> drops) {
        if (state.isAir() || state.hasBlockEntity()) return false;
        var loot = Block.getDrops(state, level, pos, null);
        if (level.getBlockState(pos) != state || !level.removeBlock(pos, false)) return false;
        merge(drops, loot);
        return true;
    }

    private static void merge(List<ItemStack> drops, List<ItemStack> loot) {
        for (var stack : loot) {
            for (var existing : drops) {
                if (ItemStack.isSameItemSameComponents(existing, stack)) {
                    int count = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                    existing.grow(count);
                    stack.shrink(count);
                    if (stack.isEmpty()) break;
                }
            }
            if (!stack.isEmpty()) drops.add(stack);
        }
    }
}
