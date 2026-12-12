package com.jdte.common.items;

import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.PlayerCloneRecording;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

public final class MemoryChipItem extends Item {
    private static final int[] DELAYS = {0, 20, 100, 200, 600, 1200};

    public MemoryChipItem() {
        super(new Properties().stacksTo(1));
    }

    public record Program(long[] frames, int delay) {}

    public static Program read(Inventory inventory) {
        for (var stack : inventory.items) {
            if (!(stack.getItem() instanceof MemoryChipItem)) continue;
            var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            long[] frames = tag.getLongArray("frames");
            if (frames.length > 0 && frames.length <= PlayerCloneRecording.MAX_TICKS * PlayerCloneRecording.CLIPS) {
                return new Program(frames, DELAYS[Math.floorMod(tag.getInt("interval"), DELAYS.length)]);
            }
        }
        return null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var chip = player.getItemInHand(hand);
        if (player instanceof ServerPlayer owner && !owner.isFakePlayer()) {
            CompoundTag tag = chip.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (owner.isShiftKeyDown()) {
                tag.putInt("interval", Math.floorMod(tag.getInt("interval") + 1, DELAYS.length));
            } else {
                var data = PlayerCloneData.current(owner);
                var frames = new it.unimi.dsi.fastutil.longs.LongArrayList();
                for (int i = 0; i < PlayerCloneRecording.CLIPS; i++) frames.addElements(frames.size(), data.recording(i));
                if (frames.isEmpty()) {
                    player.displayClientMessage(Component.translatable("jdte.clone.empty"), true);
                    return InteractionResultHolder.fail(chip);
                }
                tag.putLongArray("frames", frames.toLongArray());
            }
            chip.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.displayClientMessage(summary(tag), true);
        }
        return InteractionResultHolder.sidedSuccess(chip, level.isClientSide);
    }

    private static Component summary(CompoundTag tag) {
        return Component.translatable("jdte.clone.chip", tag.getLongArray("frames").length,
                DELAYS[Math.floorMod(tag.getInt("interval"), DELAYS.length)] / 20);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(summary(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()));
        lines.add(Component.translatable("jdte.clone.write"));
    }
}
