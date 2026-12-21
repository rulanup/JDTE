package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.GooBlockBE_Base;
import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.direwolf20.justdirethings.setup.Config;
import com.jdte.common.blocks.CatalysisGooBlock;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class CatalysisGooBE extends GooBlockBE_Base {
    private static final int WORK_INTERVAL = 20;
    private final Map<Direction, Job> jobs = new EnumMap<>(Direction.class);

    public CatalysisGooBE(BlockPos pos, BlockState state) {
        this(JDTEBlockEntities.MINERAL_GOO.get(), pos, state);
    }

    protected CatalysisGooBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getTier() {
        return ((CatalysisGooBlock) getBlockState().getBlock()).tier();
    }

    @Override
    public int getCraftingDuration(Direction side) {
        Job job = jobs.get(side);
        return job == null ? -1 : job.ticks();
    }

    @Override
    public int getRemainingTimeFor(Direction side) {
        Job job = jobs.get(side);
        return job == null ? -1 : Math.max(1, job.ticks() - job.progress());
    }

    public void tick(ServerLevel level) {
        if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), WORK_INTERVAL) != 0) {
            return;
        }
        if (jobs.isEmpty() && !getBlockState().getValue(GooBlock_Base.ALIVE)) {
            return;
        }
        boolean changed = false;
        for (Direction side : Direction.values()) {
            BlockPos target = worldPosition.relative(side);
            if (!level.hasChunkAt(target)) {
                continue;
            }
            BlockState input = level.getBlockState(target);
            RecipeHolder<GelCatalysisRecipe> match = findRecipe(level, target, input);
            if (match == null) {
                changed |= jobs.remove(side) != null;
                continue;
            }
            GelCatalysisRecipe recipe = match.value();
            ResourceLocation inputId = BuiltInRegistries.BLOCK.getKey(input.getBlock());
            ResourceLocation outputId = recipe.outcome().item().isPresent()
                    ? BuiltInRegistries.ITEM.getKey(recipe.outcome().item().get())
                    : BuiltInRegistries.BLOCK.getKey(recipe.output());
            Job previous = jobs.get(side);
            boolean continuing = previous != null && previous.matches(match.id(), inputId, outputId, recipe.ticks());
            if (!continuing && !getBlockState().getValue(GooBlock_Base.ALIVE)) {
                changed |= jobs.remove(side) != null;
                continue;
            }
            int progress = continuing
                    ? (int) Math.min(recipe.ticks(), previous.progress() + (long) WORK_INTERVAL) : 0;
            if (progress == recipe.ticks() && convert(level, target, side, input, recipe, inputId)) {
                jobs.remove(side);
                level.playSound(null, target, SoundEvents.SCULK_BLOCK_SPREAD, SoundSource.BLOCKS, 0.6F, 0.85F);
                if (getBlockState().getValue(GooBlock_Base.ALIVE) && Config.GOO_CAN_DIE.get()
                        && level.random.nextFloat() < Config.GOO_DEATH_CHANCE.get()) {
                    level.setBlockAndUpdate(worldPosition, getBlockState().setValue(GooBlock_Base.ALIVE, false));
                    level.playSound(null, worldPosition, SoundEvents.VEX_DEATH, SoundSource.BLOCKS, 1.0F, 0.25F);
                }
                changed = true;
            } else {
                Job next = new Job(match.id(), inputId, outputId, recipe.ticks(), progress);
                jobs.put(side, next);
                changed |= !next.equals(previous);
            }
        }
        if (changed) {
            markDirtyClient();
        }
    }

    protected RecipeHolder<GelCatalysisRecipe> findRecipe(ServerLevel level,
                                                          BlockPos pos, BlockState input) {
        int tier = getBlockState().is(com.jdte.setup.JDTEBlocks.MORPH_GOO.get()) ? GelCatalysisRecipe.MORPH : getTier();
        return MineralCatalysisHelper.find(level, input, tier);
    }

    protected void clearJobs() {
        jobs.clear();
        markDirtyClient();
    }

    protected boolean convert(ServerLevel level, BlockPos target, Direction side, BlockState input,
                              GelCatalysisRecipe recipe, ResourceLocation inputId) {
        return applyCatalysis(level, target, side, recipe, inputId, level.random);
    }

    public static boolean applyCatalysis(ServerLevel level, BlockPos target, Direction side,
                                         GelCatalysisRecipe recipe, ResourceLocation inputId, RandomSource random) {
        if (!level.getBlockState(target).is(recipe.input())) return false;
        // Roll once at completion. Both outcomes replace the input without dropping the machine.
        var result = recipe.outcome();
        boolean success = result.oneIn() == 1 || random.nextInt(result.oneIn()) == 0;
        BlockState output = success ? recipe.output().defaultBlockState() : Blocks.AIR.defaultBlockState();
        if (output.hasProperty(BlockStateProperties.FACING)) {
            output = output.setValue(BlockStateProperties.FACING, side);
        }
        if (!level.setBlockAndUpdate(target, output)) {
            return false;
        }
        if (success && result.item().isPresent()) {
            Block.popResource(level, target, result.stack());
        }
        if (level.getBlockEntity(target) instanceof MineralGrowthBE growth) {
            growth.setSource(inputId);
        }
        return true;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag conversions = new CompoundTag();
        for (var entry : jobs.entrySet()) {
            Job job = entry.getValue();
            CompoundTag data = new CompoundTag();
            data.putString("recipe", job.recipe().toString());
            data.putString("input", job.input().toString());
            data.putString("output", job.output().toString());
            data.putInt("ticks", job.ticks());
            data.putInt("progress", job.progress());
            conversions.put(entry.getKey().getSerializedName(), data);
        }
        tag.put("conversions", conversions);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        jobs.clear();
        CompoundTag conversions = tag.getCompound("conversions");
        for (Direction side : Direction.values()) {
            CompoundTag data = conversions.getCompound(side.getSerializedName());
            ResourceLocation recipe = ResourceLocation.tryParse(data.getString("recipe"));
            ResourceLocation input = ResourceLocation.tryParse(data.getString("input"));
            ResourceLocation output = ResourceLocation.tryParse(data.getString("output"));
            int ticks = data.getInt("ticks");
            if (recipe != null && input != null && output != null && ticks > 0) {
                jobs.put(side, new Job(recipe, input, output, ticks, Math.clamp(data.getInt("progress"), 0, ticks)));
            }
        }
    }

    private record Job(ResourceLocation recipe, ResourceLocation input, ResourceLocation output,
                       int ticks, int progress) {
        private boolean matches(ResourceLocation recipe, ResourceLocation input, ResourceLocation output, int ticks) {
            return this.recipe.equals(recipe) && this.input.equals(input) && this.output.equals(output)
                    && this.ticks == ticks;
        }
    }
}
