package com.jdte.common.blocks;

import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import java.util.Objects;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class MineralMotherRockBlock extends Block implements EntityBlock {
    private static final Direction[] FACES = Direction.values();

    public MineralMotherRockBlock() {
        super(Properties.of().strength(3.0F, 6.0F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().randomTicks());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MineralGrowthBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MineralGrowthBE growth) {
            growth.syncSource();
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) return;
        if (level.getBlockEntity(pos) instanceof MineralGrowthBE mother) {
            if (mother.growthRule(level) != null) {
                grow(level, pos, random, mother);
            }
        }
    }

    private static void grow(ServerLevel level, BlockPos pos, RandomSource random, MineralGrowthBE mother) {
        var cluster = JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get();
        Direction face = FACES[random.nextInt(FACES.length)];
        BlockPos target = pos.relative(face);
        if (!level.hasChunkAt(target)) {
            return;
        }
        BlockState neighbor = level.getBlockState(target);
        boolean water = neighbor.is(Blocks.WATER) && neighbor.getFluidState().isSource();
        if (neighbor.isAir() || water || neighbor.getBlock() instanceof com.jdte.common.fluid.GooLiquidBlock
                && !neighbor.getFluidState().isSource()) {
            boolean placed = level.setBlockAndUpdate(target, cluster.defaultBlockState()
                    .setValue(MineralCrystalClusterBlock.TINY, true)
                    .setValue(MineralCrystalClusterBlock.WATERLOGGED, water)
                    .setValue(MineralCrystalClusterBlock.FACING, face));
            if (placed && level.getBlockEntity(target) instanceof MineralGrowthBE bud) {
                bud.setSource(mother.source());
            }
        } else if (neighbor.is(cluster)
                && neighbor.getValue(MineralCrystalClusterBlock.FACING) == face
                && neighbor.getValue(MineralCrystalClusterBlock.AGE) < MineralCrystalClusterBlock.MATURE_AGE
                && level.getBlockEntity(target) instanceof MineralGrowthBE bud
                && Objects.equals(bud.source(), mother.source())) {
            var next = neighbor.getValue(MineralCrystalClusterBlock.TINY)
                    ? neighbor.setValue(MineralCrystalClusterBlock.TINY, false) : neighbor.cycle(MineralCrystalClusterBlock.AGE);
            level.setBlockAndUpdate(target, next);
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
