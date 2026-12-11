package com.jdte.common.blocks;

import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public final class MineralMotherRockBlock extends Block implements EntityBlock {
    private static final int GROWTH_INTERVAL = GelCatalysisRecipe.DEFAULT_GROWTH_TICKS;
    private static final Direction[] FACES = Direction.values();

    public MineralMotherRockBlock() {
        super(Properties.of().strength(3.0F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().randomTicks());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MineralGrowthBE(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, GROWTH_INTERVAL);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MineralGrowthBE growth) {
            growth.syncSource();
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int interval = GROWTH_INTERVAL;
        if (level.getBlockEntity(pos) instanceof MineralGrowthBE mother) {
            GelCatalysisRecipe rule = mother.growthRule(level);
            if (rule != null) {
                grow(level, pos, random, mother);
                interval = rule.growthTicks();
            }
        }
        level.scheduleTick(pos, this, interval);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof MineralGrowthBE mother) {
            GelCatalysisRecipe rule = mother.growthRule(level);
            if (rule != null && (rule.growthTicks() <= GROWTH_INTERVAL || random.nextInt(rule.growthTicks()) < GROWTH_INTERVAL)) {
                grow(level, pos, random, mother);
            }
        }
    }

    private static void grow(ServerLevel level, BlockPos pos, RandomSource random, MineralGrowthBE mother) {
        var cluster = JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get();
        int firstFace = random.nextInt(FACES.length);
        for (int i = 0; i < FACES.length; i++) {
            Direction face = FACES[(firstFace + i) % FACES.length];
            BlockPos target = pos.relative(face);
            if (!level.hasChunkAt(target)) {
                continue;
            }
            BlockState neighbor = level.getBlockState(target);
            if (neighbor.isAir()) {
                boolean placed = level.setBlockAndUpdate(target, cluster.defaultBlockState()
                        .setValue(MineralCrystalClusterBlock.FACING, face));
                if (placed && level.getBlockEntity(target) instanceof MineralGrowthBE bud) {
                    bud.setSource(mother.source());
                    return;
                }
            } else if (neighbor.is(cluster)
                    && neighbor.getValue(MineralCrystalClusterBlock.FACING) == face
                    && neighbor.getValue(MineralCrystalClusterBlock.AGE) < MineralCrystalClusterBlock.MATURE_AGE
                    && level.getBlockEntity(target) instanceof MineralGrowthBE bud
                    && Objects.equals(bud.source(), mother.source())
                    && level.setBlockAndUpdate(target, neighbor.cycle(MineralCrystalClusterBlock.AGE))) {
                return;
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var source = stack.get(JDTEDataComponents.MINERAL_SOURCE.get());
        if (source != null) {
            Component sourceName = BuiltInRegistries.BLOCK.getOptional(source)
                    .<Component>map(Block::getName).orElseGet(() -> Component.literal(source.toString()));
            tooltip.add(Component.translatable("jdte.tooltip.mineral_source", sourceName));
        }
    }
}
