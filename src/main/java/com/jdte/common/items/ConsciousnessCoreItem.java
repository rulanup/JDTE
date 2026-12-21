package com.jdte.common.items;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

public final class ConsciousnessCoreItem extends Item {
    public final int tier;

    public ConsciousnessCoreItem(int tier) {
        super(new Properties().stacksTo(1));
        this.tier = tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack core = player.getItemInHand(hand);
        if (player instanceof net.minecraft.server.level.ServerPlayer owner && !player.isFakePlayer()
                && !com.jdte.common.player.PlayerCloneData.current(owner).controllingClone()) {
            CustomData.update(DataComponents.CUSTOM_DATA, core, tag -> {
                tag.putUUID("sample", player.getUUID());
                tag.putString("donor", player.getGameProfile().getName());
            });
            player.displayClientMessage(Component.translatable("jdte.clone.sample", player.getName()), true);
        }
        return InteractionResultHolder.sidedSuccess(core, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        lines.add(tag.hasUUID("sample") ? Component.translatable("jdte.clone.sample", tag.getString("donor"))
                : Component.translatable("jdte.clone.bind"));
    }
}
