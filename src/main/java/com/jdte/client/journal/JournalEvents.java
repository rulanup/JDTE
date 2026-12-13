package com.jdte.client.journal;

import com.jdte.client.JDTEKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class JournalEvents {
    private static AbstractContainerScreen<?> pending;
    private static String item;
    private static int held;

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static void press(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox
                || !JDTEKeyMappings.JOURNAL.matches(event.getKeyCode(), event.getScanCode())) return;
        var slot = screen.getSlotUnderMouse();
        if (slot == null || !slot.hasItem()) return;
        String key = id(slot.getItem());
        if (!JournalLibrary.get().byItem.containsKey(key)) return;
        if (pending != screen) held = 0;
        pending = screen;
        item = key;
        event.setCanceled(true);
    }

    public static void release(ScreenEvent.KeyReleased.Pre event) {
        if (JDTEKeyMappings.JOURNAL.matches(event.getKeyCode(), event.getScanCode())) pending = null;
    }

    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != pending) pending = null;
        if (pending != null) {
            var slot = pending.getSlotUnderMouse();
            if (slot == null || !slot.hasItem() || !id(slot.getItem()).equals(item) || !mc.isWindowActive()) pending = null;
            else if (++held >= 8) {
                pending = null;
                JournalScreen.lookup(item);
            }
        }
        while (JDTEKeyMappings.JOURNAL.consumeClick()) {
            if (mc.player != null && mc.screen == null) JournalScreen.lookup(id(mc.player.getMainHandItem()));
        }
    }
}
