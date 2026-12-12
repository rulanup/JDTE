package com.jdte.common.blocks;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.recipes.BioGrowthRecipe;
import com.jdte.setup.JDTEBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class BioPodBlock extends AmethystClusterBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final BooleanProperty FIBROUS = BooleanProperty.create("fibrous");
    public static final BooleanProperty TINY = BooleanProperty.create("tiny");
    public static final int MATURE_AGE = 2;

    public BioPodBlock() {
        super(9.0F, 4.0F, Properties.of().strength(0.4F).sound(SoundType.MOSS).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(TINY, false).setValue(AGE, 0).setValue(FIBROUS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TINY, AGE, FIBROUS);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).is(JDTEBlocks.BIO_MOTHER_ROCK.get());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(AGE) < MATURE_AGE) {
            return List.of();
        }
        var level = builder.getLevel();
        BlockPos pod = BlockPos.containing(builder.getParameter(LootContextParams.ORIGIN));
        BlockPos support = pod.relative(state.getValue(FACING).getOpposite());
        if (!level.hasChunkAt(support) || !(level.getBlockEntity(support) instanceof BioMotherRockBE mother)
                || mother.sample() == null) {
            return List.of();
        }
        var sample = mother.sample();
        var override = BioGrowthRecipe.find(level, sample);
        if (override != null) return override.harvest(sample);
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(sample.type());
        if (type.isEmpty() || !(type.get().create(level) instanceof Mob mob)) return List.of();
        try {
            mob.moveTo(pod.getCenter());
            if (mob instanceof Sheep sheep) sample.color().ifPresent(sheep::setColor);
            var miner = builder.getOptionalParameter(LootContextParams.THIS_ENTITY);
            var player = miner instanceof Player p ? p : null;
            var damage = player == null ? level.damageSources().generic() : level.damageSources().playerAttack(player);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, mob.position()).withParameter(LootContextParams.DAMAGE_SOURCE, damage)
                    .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, miner)
                    .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, miner)
                    .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                    .create(LootContextParamSets.ENTITY);
            return level.getServer().reloadableRegistries().getLootTable(mob.getLootTable()).getRandomItems(params);
        } finally {
            mob.discard();
        }
    }
}
