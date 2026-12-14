package com.jdte.client.journal;

import com.jdte.JDTE;
import com.jdte.client.JDTEKeyMappings;
import com.jdte.setup.JDTEItems;
import com.mojang.datafixers.util.Either;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class JournalEvents {
    private static final int DURATION = 8;
    private static Screen hoveredScreen;
    private static String hovered;
    private static Screen pending;
    private static String item;
    private static int held;

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static void frame(RenderFrameEvent.Pre event) {
        hoveredScreen = null;
        hovered = null;
    }

    private static boolean carrying(Minecraft mc) {
        return mc.player != null && mc.player.getInventory().contains(
                stack -> stack.is(JDTEItems.ENGINEERING_JOURNAL.get()));
    }

    // Only process tooltips actually drawn, never JEI's search index or the server's tooltip requests.
    public static void tooltip(RenderTooltipEvent.GatherComponents event) {
        var mc = Minecraft.getInstance();
        var stack = event.getItemStack();
        if (stack.isEmpty() || mc.screen == null || mc.screen instanceof JournalScreen
                || mc.screen.getFocused() instanceof EditBox || JDTEKeyMappings.JOURNAL.isUnbound()
                || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(JDTE.MODID)
                || !carrying(mc)) return;
        hoveredScreen = mc.screen;
        hovered = id(stack);
        var hint = Component.translatable("jdte.journal.lookup",
                JDTEKeyMappings.JOURNAL.getTranslatedKeyMessage().copy().withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY);
        if (pending == mc.screen && hovered.equals(item))
            hint.append(Component.literal(" " + "▮".repeat(held) + "▯".repeat(DURATION-held)).withStyle(ChatFormatting.AQUA));
        event.getTooltipElements().add(Either.left(hint));
    }

    private static boolean start(Screen screen) {
        if (screen != hoveredScreen || hovered == null || !carrying(Minecraft.getInstance())) return false;
        if (pending != screen || !hovered.equals(item)) held = 0;
        pending = screen;
        item = hovered;
        return true;
    }

    public static void press(ScreenEvent.KeyPressed.Pre event) {
        if (JDTEKeyMappings.JOURNAL.matches(event.getKeyCode(),event.getScanCode()) && start(event.getScreen()))
            event.setCanceled(true);
    }

    public static void release(ScreenEvent.KeyReleased.Pre event) {
        if (JDTEKeyMappings.JOURNAL.matches(event.getKeyCode(),event.getScanCode())) pending = null;
    }

    public static void mousePress(ScreenEvent.MouseButtonPressed.Pre event) {
        if (JDTEKeyMappings.JOURNAL.matchesMouse(event.getButton()) && start(event.getScreen())) event.setCanceled(true);
    }

    public static void mouseRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (JDTEKeyMappings.JOURNAL.matchesMouse(event.getButton())) pending = null;
    }

    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (pending != null) {
            if (mc.screen != pending || hoveredScreen != pending || !item.equals(hovered)
                    || !mc.isWindowActive() || !carrying(mc)) pending = null;
            else if (++held >= DURATION) {
                pending = null;
                hoveredScreen = null;
                JournalScreen.lookup(item);
            }
        }
        while (JDTEKeyMappings.JOURNAL.consumeClick()) {
            if (mc.player != null && mc.screen == null) JournalScreen.lookup(id(mc.player.getMainHandItem()));
        }
    }
}
