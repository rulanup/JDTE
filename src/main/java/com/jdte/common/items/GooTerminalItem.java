package com.jdte.common.items;

import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class GooTerminalItem extends Item {
    public GooTerminalItem() { super(new Properties().stacksTo(1)); }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof GooControllerBE)) {
            var target = stack.get(JDTEDataComponents.GOO_TERMINAL_TARGET.get());
            if (target == null || !target.dimension().equals(level.dimension()) || level.getBlockEntity(pos) == null)
                return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (level.hasChunkAt(target.pos()) && level.mayInteract(player, target.pos()) && level.mayInteract(player,pos)
                        && level.getBlockEntity(target.pos()) instanceof GooControllerBE core && core.containsNode(pos)) {
                    player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                            new GooControllerContainer(id, inventory, core, context.getHand()), stack.getHoverName()),
                            buf -> { buf.writeBlockPos(target.pos()); buf.writeBlockPos(pos); });
                } else player.displayClientMessage(Component.translatable("jdte.screen.goo.unlinked"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            stack.set(JDTEDataComponents.GOO_TERMINAL_TARGET.get(), GlobalPos.of(level.dimension(), pos));
            player.displayClientMessage(Component.translatable("jdte.goo.bound", pos.toShortString()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        var target = stack.get(JDTEDataComponents.GOO_TERMINAL_TARGET.get());
        if (target == null || !target.dimension().equals(level.dimension()) || !level.hasChunkAt(target.pos())
                || !level.mayInteract(player, target.pos()) || !(level.getBlockEntity(target.pos()) instanceof GooControllerBE core)) {
            player.displayClientMessage(Component.translatable(target == null ? "jdte.goo.bind" : "jdte.goo.offline"), true);
            return InteractionResultHolder.fail(stack);
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                new GooControllerContainer(id, inventory, core, hand), stack.getHoverName()), buf -> buf.writeBlockPos(target.pos()));
        return InteractionResultHolder.consume(stack);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var target = stack.get(JDTEDataComponents.GOO_TERMINAL_TARGET.get());
        if (target != null) lines.add(Component.literal(target.dimension().location() + "  " + target.pos().toShortString()).withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("jdte.goo.bind").withStyle(ChatFormatting.GRAY));
    }
}
