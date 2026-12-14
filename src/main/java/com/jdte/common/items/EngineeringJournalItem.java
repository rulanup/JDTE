package com.jdte.common.items;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class EngineeringJournalItem extends Item {
    public EngineeringJournalItem() { super(new Properties().stacksTo(1)); }

    public static net.minecraft.world.item.Item target(net.minecraft.world.level.block.state.BlockState state) {
        var block = state.getBlock();
        if (block instanceof com.jdte.common.blocks.MultiblockPartBlock part) block = part.structure().controllerBlock();
        var item = block.asItem();
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(com.jdte.JDTE.MODID)
                ? item : net.minecraft.world.item.Items.AIR;
    }

    @Override
    public net.minecraft.world.InteractionResult onItemUseFirst(ItemStack stack, net.minecraft.world.item.context.UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return net.minecraft.world.InteractionResult.PASS;
        var level = context.getLevel();
        var item = target(level.getBlockState(context.getClickedPos()));
        if (item == net.minecraft.world.item.Items.AIR) return net.minecraft.world.InteractionResult.PASS;
        if (level.isClientSide) com.jdte.client.journal.JournalScreen.lookup(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) com.jdte.client.journal.JournalScreen.open();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
