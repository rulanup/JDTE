package com.jdte.common.items;

import com.jdte.common.integrations.ae2.AEOutputNetwork;
import com.jdte.common.upgrades.UpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class AdvancedAEOutputUpgradeItem extends UpgradeCardItem {
    public AdvancedAEOutputUpgradeItem() {
        super(UpgradeType.ADVANCED_AE_OUTPUT);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean linked = AEOutputNetwork.isLinked(stack);
        tooltip.add(Component.translatable(linked
                        ? "tooltip.jdte.ae_output.linked"
                        : "tooltip.jdte.ae_output.unlinked")
                .withStyle(linked ? ChatFormatting.GREEN : ChatFormatting.RED));
        if (ItemTooltipHelper.details(stack, tooltip)) super.appendHoverText(stack, context, tooltip, flag);
    }
}
