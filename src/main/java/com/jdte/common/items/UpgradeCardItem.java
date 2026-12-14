package com.jdte.common.items;

import com.jdte.common.upgrades.UpgradeType;
import com.jdte.common.upgrades.UpgradeCardInsertionHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

public class UpgradeCardItem extends Item {
    private final UpgradeType type;

    public UpgradeCardItem(UpgradeType type) {
        super(new Properties().stacksTo(64));
        this.type = type;
    }

    public UpgradeType getType() {
        return type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return UpgradeCardInsertionHelper.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        String tooltipKey = type == UpgradeType.THUNDERSTORM ? "jdte.tooltip.thunderstorm_upgrade"
                : "tooltip.jdte." + type.getSerializedName();
        tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
        if (!ItemTooltipHelper.details(stack, tooltip)) return;
        tooltip.add(Component.translatable("tooltip.jdte.max", type.getMaxPerMachine()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
