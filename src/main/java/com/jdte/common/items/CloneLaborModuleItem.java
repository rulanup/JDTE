package com.jdte.common.items;

import com.jdte.setup.JDTEDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

public final class CloneLaborModuleItem extends Item {
    public CloneLaborModuleItem() {
        super(new Properties().stacksTo(1));
    }

    public record Area(ResourceLocation dimension, BlockPos min, BlockPos max, boolean complete) {
        public static final Codec<Area> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(Area::dimension),
                BlockPos.CODEC.fieldOf("min").forGetter(Area::min),
                BlockPos.CODEC.fieldOf("max").forGetter(Area::max),
                Codec.BOOL.fieldOf("complete").forGetter(Area::complete)).apply(builder, Area::new));

        public boolean valid(Level level) {
            return dimension.equals(level.dimension().location()) && level.isInWorldBounds(min) && level.isInWorldBounds(max)
                    && min.getX() <= max.getX() && min.getY() <= max.getY() && min.getZ() <= max.getZ()
                    && max.getX() - min.getX() < 32 && max.getY() - min.getY() < 9 && max.getZ() - min.getZ() < 32;
        }

        // A single floor layer includes crops and drops resting on it.
        public boolean contains(BlockPos pos) {
            return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                    && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ()
                    && pos.getY() >= min.getY() && pos.getY() <= max.getY() + 1;
        }

        public AABB bounds() {
            return AABB.encapsulatingFullBlocks(min, max);
        }

        public Area resize(Direction side, int amount) {
            return side.getAxisDirection() == Direction.AxisDirection.POSITIVE
                    ? new Area(dimension, min, max.relative(side, amount), true)
                    : new Area(dimension, min.relative(side, amount), max, true);
        }

        public Component description() {
            return Component.translatable("jdte.clone.area", dimension.toString(), min.toShortString(), max.toShortString());
        }
    }

    public enum Action { PICK, CLEAR, EXPAND, SHRINK }

    public static void select(ServerPlayer player, Action action, BlockPos point, Direction side) {
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof CloneLaborModuleItem) || player.isSpectator()) return;
        var type = JDTEDataComponents.LABOR_AREA.get();
        if (action == Action.CLEAR) {
            stack.remove(type);
            player.displayClientMessage(Component.translatable("message.jdte.wrench_selection.cancelled"), true);
            return;
        }
        var level = player.serverLevel();
        var previous = stack.get(type);
        Area next;
        if (action == Action.PICK) {
            if (!player.canInteractWithBlock(point, 1) || !level.hasChunkAt(point)
                    || level.getBlockState(point).isAir()) return;
            if (previous == null || previous.complete() || !previous.valid(level)) {
                next = new Area(level.dimension().location(), point, point, false);
            } else {
                next = new Area(previous.dimension(), BlockPos.min(previous.min(), point), BlockPos.max(previous.min(), point), true);
            }
        } else {
            if (previous == null || !previous.complete() || !previous.valid(level)) return;
            next = previous.resize(side, action == Action.EXPAND ? 1 : -1);
        }
        if (!next.valid(level) || !level.getWorldBorder().isWithinBounds(next.min())
                || !level.getWorldBorder().isWithinBounds(next.max())) {
            player.displayClientMessage(Component.translatable("jdte.clone.area_limit").withStyle(ChatFormatting.RED), true);
            return;
        }
        stack.set(type, next);
        player.displayClientMessage(next.complete() ? next.description()
                : Component.translatable("message.jdte.wrench_selection.first", point.toShortString()), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .8f, next.complete() ? 1.2f : .8f);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var area = stack.get(JDTEDataComponents.LABOR_AREA.get());
        if (area != null) lines.add(area.complete() ? area.description()
                : Component.translatable("message.jdte.wrench_selection.first", area.min().toShortString()));
        if (!ItemTooltipHelper.details(stack, lines)) return;
        lines.add(Component.translatable("jdte.clone.area_help").withStyle(ChatFormatting.GRAY));
    }
}
