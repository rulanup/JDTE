package com.jdte.common.items;

import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;

public final class ParasiticGooItem extends BlockItem {
    public ParasiticGooItem() { super(JDTEBlocks.PARASITIC_GOO.get(), new Properties()); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        var pos = context.getClickedPos();
        if (player != null && player.mayBuild() && context.getLevel() instanceof ServerLevel level
                && !ExtendedTimeAccelerationManager.canHostGoo(level, pos)) {
            if (com.jdte.setup.JDTEItems.GOO_BRUSH.get().paintArea(level, player, pos, pos, false, 0) != 1) return InteractionResult.FAIL;
            context.getItemInHand().consume(1, player);
            player.displayClientMessage(Component.translatable("jdte.goo.painted", 1), true);
            return InteractionResult.CONSUME;
        }
        return super.useOn(context);
    }
}
