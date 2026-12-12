package com.jdte.common.fluid;

import com.jdte.common.manager.GooFlowManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class GooLiquidBlock extends LiquidBlock {
    public final GooFluid kind;

    GooLiquidBlock(GooFluid kind) {
        super(kind.source.get(), Properties.ofFullCopy(Blocks.WATER).noLootTable());
        this.kind = kind;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (level instanceof ServerLevel server) GooFlowManager.place(server, pos, kind, state, old);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (level instanceof ServerLevel server && !next.is(this)) GooFlowManager.remove(server, pos);
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (level instanceof ServerLevel server) GooFlowManager.queue(server, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (kind == GooFluid.LIFE && level instanceof ServerLevel server && entity instanceof net.minecraft.world.entity.Mob mob
                && mob.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            com.jdte.common.manager.LifeFlowHandler.infect(server, pos, mob);
        }
    }

    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel server)) return super.pickupBlock(player, level, pos, state);
        var fluid = GooFlowManager.collect(server, pos, kind);
        if (fluid.isEmpty() || super.pickupBlock(player, level, pos, state).isEmpty()) return ItemStack.EMPTY;
        return fluid.getFluidType().getBucket(fluid);
    }
}
