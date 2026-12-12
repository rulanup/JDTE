package com.jdte.common.blocks;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

public final class BioMotherRockBlock extends Block implements EntityBlock {
    public static final IntegerProperty FORM =
            IntegerProperty.create("form", 0, 5);
    private static final Direction[] FACES = Direction.values();

    public BioMotherRockBlock() {
        super(Properties.of().strength(3.0F).sound(SoundType.ROOTED_DIRT).requiresCorrectToolForDrops().randomTicks().noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FORM, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORM);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BioMotherRockBE(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BioMotherRockBE mother && mother.sample() != null) {
            mother.syncSample();
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0 || !(level.getBlockEntity(pos) instanceof BioMotherRockBE mother)
                || mother.sample() == null) return;
        grow(level, pos, random, mother.sample().color().isPresent());
    }

    private static void grow(ServerLevel level, BlockPos pos, RandomSource random, boolean wool) {
        var pod = JDTEBlocks.BIO_POD.get();
        Direction face = FACES[random.nextInt(FACES.length)];
        BlockPos target = pos.relative(face);
        if (!level.hasChunkAt(target)) {
            return;
        }
        BlockState neighbor = level.getBlockState(target);
        boolean water = neighbor.is(Blocks.WATER) && neighbor.getFluidState().isSource();
        if (neighbor.isAir() || water || neighbor.getBlock() instanceof com.jdte.common.fluid.GooLiquidBlock
                && !neighbor.getFluidState().isSource()) {
            level.setBlockAndUpdate(target, pod.defaultBlockState()
                    .setValue(BioPodBlock.TINY, true)
                    .setValue(BioPodBlock.WATERLOGGED, water)
                    .setValue(BioPodBlock.FACING, face)
                    .setValue(BioPodBlock.FIBROUS, wool));
        } else if (neighbor.is(pod) && neighbor.getValue(BioPodBlock.FACING) == face
                && neighbor.getValue(BioPodBlock.AGE) < BioPodBlock.MATURE_AGE) {
            var next = neighbor.getValue(BioPodBlock.TINY)
                    ? neighbor.setValue(BioPodBlock.TINY, false) : neighbor.cycle(BioPodBlock.AGE);
            level.setBlockAndUpdate(target, next.setValue(BioPodBlock.FIBROUS, wool));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
        if (sample != null) {
            tooltip.add(Component.translatable("jdte.tooltip.creature_sampler.filled", sample.description()));
            sample.color().ifPresent(color -> tooltip.add(Component.translatable("item.minecraft." + color.getName() + "_dye")));
        }
    }
}
