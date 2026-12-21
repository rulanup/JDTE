package com.jdte.common.items;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.common.manager.PlayerCloneManager;
import com.jdte.common.player.PlayerCloneData.Position;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

public final class PlayerCloneModuleItem extends Item {
    public PlayerCloneModuleItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BioMotherRockBE rock
                && rock.sample() != null) {
            if (player instanceof ServerPlayer owner && !owner.isFakePlayer()) {
                context.getItemInHand().set(JDTEDataComponents.ENTITY_SAMPLE.get(), rock.sample());
                owner.displayClientMessage(Component.translatable("jdte.clone.form", rock.sample().description()), true);
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
        }
        if (player == null || !player.isShiftKeyDown() || context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && !serverPlayer.isFakePlayer()) {
            var surface = context.getClickedPos();
            if (!player.mayUseItemAt(surface.above(), Direction.UP, context.getItemInHand())) {
                return InteractionResult.FAIL;
            }
            Position target = new Position(context.getLevel().dimension(), surface.getX() + 0.5,
                    context.getClickLocation().y, surface.getZ() + 0.5, player.getYRot(), 0);
            return PlayerCloneManager.place(serverPlayer, target) == 1 ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        return context.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerCloneContainer.open(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var sample = stack.get(JDTEDataComponents.ENTITY_SAMPLE.get());
        tooltip.add(sample == null ? Component.translatable("jdte.clone.sample_rock")
                : Component.translatable("jdte.clone.form", sample.description()));
        if (!ItemTooltipHelper.details(stack, tooltip)) return;
        tooltip.add(Component.translatable("jdte.tooltip.player_clone_module.open").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("jdte.tooltip.player_clone_module.place").withStyle(ChatFormatting.GRAY));
    }
}
