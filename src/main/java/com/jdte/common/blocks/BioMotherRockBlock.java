package com.jdte.common.blocks;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.recipes.BioGrowthRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class BioMotherRockBlock extends Block implements EntityBlock {
    private static final int DEFAULT_INTERVAL = 240;
    private static final Direction[] FACES = Direction.values();

    public BioMotherRockBlock() {
        super(Properties.of().strength(3.0F).sound(SoundType.ROOTED_DIRT).requiresCorrectToolForDrops().randomTicks());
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
            level.scheduleTick(pos, this, DEFAULT_INTERVAL);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(JDTEItems.CREATURE_SAMPLER.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        var sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
        if (sample == null || !(level.getBlockEntity(pos) instanceof BioMotherRockBE mother) || mother.sample() != null) {
            return ItemInteractionResult.FAIL;
        }
        var recipe = BioGrowthRecipe.find(level, sample);
        if (!level.isClientSide) {
            if (recipe == null) {
                player.displayClientMessage(Component.translatable("jdte.message.bio_mother_rock.unsupported", sample.description()), true);
                return ItemInteractionResult.FAIL;
            }
            mother.imprint(sample);
            level.scheduleTick(pos, this, recipe.growthTicks());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var recipe = findRecipe(level, pos);
        if (recipe == null) {
            level.scheduleTick(pos, this, DEFAULT_INTERVAL);
            return;
        }
        grow(level, pos, random, recipe.dyedWool());
        level.scheduleTick(pos, this, recipe.growthTicks());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var recipe = findRecipe(level, pos);
        if (recipe != null && (recipe.growthTicks() <= DEFAULT_INTERVAL || random.nextInt(recipe.growthTicks()) < DEFAULT_INTERVAL)) {
            grow(level, pos, random, recipe.dyedWool());
        }
    }

    @Nullable
    private static BioGrowthRecipe findRecipe(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BioMotherRockBE mother && mother.sample() != null) {
            return BioGrowthRecipe.find(level, mother.sample());
        }
        return null;
    }

    private static void grow(ServerLevel level, BlockPos pos, RandomSource random, boolean wool) {
        var pod = JDTEBlocks.BIO_POD.get();
        int first = random.nextInt(FACES.length);
        for (int i = 0; i < FACES.length; i++) {
            Direction face = FACES[(first + i) % FACES.length];
            BlockPos target = pos.relative(face);
            if (!level.hasChunkAt(target)) {
                continue;
            }
            BlockState neighbor = level.getBlockState(target);
            if (neighbor.isAir() && level.setBlockAndUpdate(target, pod.defaultBlockState()
                    .setValue(BioPodBlock.FACING, face).setValue(BioPodBlock.FIBROUS, wool))) {
                return;
            }
            if (neighbor.is(pod) && neighbor.getValue(BioPodBlock.FACING) == face
                    && neighbor.getValue(BioPodBlock.AGE) < BioPodBlock.MATURE_AGE) {
                level.setBlockAndUpdate(target, neighbor.cycle(BioPodBlock.AGE).setValue(BioPodBlock.FIBROUS, wool));
                return;
            }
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
