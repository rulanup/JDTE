package com.jdte.client.journal;

import com.jdte.JDTE;
import com.jdte.client.JDTEKeyMappings;
import com.jdte.common.items.EngineeringJournalItem;
import com.jdte.setup.JDTEItems;
import com.mojang.datafixers.util.Either;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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

    private static boolean documented(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(JDTE.MODID);
    }

    private static Item blockTarget(Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return Items.AIR;
        return EngineeringJournalItem.target(mc.level.getBlockState(hit.getBlockPos()));
    }

    private static Item target(Minecraft mc) {
        var block = blockTarget(mc);
        if (block != Items.AIR) return block;
        var main = mc.player.getMainHandItem();
        if (documented(main) && !main.is(JDTEItems.ENGINEERING_JOURNAL.get())) return main.getItem();
        var off = mc.player.getOffhandItem();
        return documented(off) && !off.is(JDTEItems.ENGINEERING_JOURNAL.get()) ? off.getItem() : main.getItem();
    }

    // Consume inspection before useItemOn sends a packet. A server menu would replace the journal.
    public static void inspect(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || mc.player.isSpectator()
                || !(mc.player.isShiftKeyDown() || mc.options.keyShift.isDown())
                || !mc.player.getItemInHand(event.getHand()).is(JDTEItems.ENGINEERING_JOURNAL.get())) return;
        var target = blockTarget(mc);
        if (target == Items.AIR) return;
        event.setSwingHand(false);
        event.setCanceled(true);
        JournalScreen.lookup(BuiltInRegistries.ITEM.getKey(target).toString());
    }

    public static void hud(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || mc.player == null || mc.player.isSpectator()
                || !mc.player.getMainHandItem().is(JDTEItems.ENGINEERING_JOURNAL.get())
                || ClassroomEvents.current() != null) return;
        var item = blockTarget(mc);
        if (item == Items.AIR) return;
        var g = event.getGuiGraphics();
        var hint = Component.translatable("jdte.journal.sneak_lookup",
                mc.options.keyShift.getTranslatedKeyMessage(), mc.options.keyUse.getTranslatedKeyMessage(),
                item.getDescription());
        int x = g.guiWidth() / 2 + 10, y = g.guiHeight() / 2 + 8;
        int available = g.guiWidth() - x - 26;
        int width = Math.min(mc.font.width(hint), available);
        var lines = mc.font.split(hint, available);
        int height = Math.max(16, lines.size() * mc.font.lineHeight);
        g.fill(x - 2, y - 2, x + 22 + width, y + height + 2, 0xb016262d);
        g.renderItem(mc.player.getMainHandItem(), x, y + (height - 16) / 2);
        int textY = y + (height - lines.size() * mc.font.lineHeight + 1) / 2;
        for (var line : lines) {
            g.drawString(mc.font, line, x + 19, textY, 0xfff7ebc9);
            textY += mc.font.lineHeight;
        }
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
            if (mc.player != null && mc.screen == null) JournalScreen.lookup(carrying(mc)
                    ? BuiltInRegistries.ITEM.getKey(target(mc)).toString() : id(mc.player.getMainHandItem()));
        }
    }
}
