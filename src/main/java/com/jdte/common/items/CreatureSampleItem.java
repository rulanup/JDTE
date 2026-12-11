package com.jdte.common.items;

import com.jdte.setup.JDTEDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public final class CreatureSampleItem extends Item {
    public CreatureSampleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            stack.set(JDTEDataComponents.ENTITY_SAMPLE.get(), EntitySample.from(target));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack sampler = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(other.getItem() instanceof SpawnEggItem egg)) {
            return InteractionResultHolder.pass(sampler);
        }
        if (!level.isClientSide) {
            sampler.set(JDTEDataComponents.ENTITY_SAMPLE.get(),
                    new EntitySample(EntityType.getKey(egg.getType(other)), Optional.empty()));
        }
        return InteractionResultHolder.sidedSuccess(sampler, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EntitySample sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
        if (sample == null) {
            tooltip.add(Component.translatable("jdte.tooltip.creature_sampler.empty"));
        } else {
            tooltip.add(Component.translatable("jdte.tooltip.creature_sampler.filled", sample.description()));
            sample.color().ifPresent(color -> tooltip.add(Component.translatable("item.minecraft." + color.getName() + "_dye")));
        }
    }
}
