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

    private static boolean documented(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(JDTE.MODID);
    }

    private static net.minecraft.world.item.Item target(Minecraft mc) {
        if (mc.level != null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var target = com.jdte.common.items.EngineeringJournalItem.target(mc.level.getBlockState(hit.getBlockPos()));
            if (target != net.minecraft.world.item.Items.AIR) return target;
        }
        var main = mc.player.getMainHandItem();
        if (documented(main) && !main.is(JDTEItems.ENGINEERING_JOURNAL.get())) return main.getItem();
        var off = mc.player.getOffhandItem();
        return documented(off) && !off.is(JDTEItems.ENGINEERING_JOURNAL.get()) ? off.getItem() : main.getItem();
    }

    // Consume inspection before useItemOn sends a packet. A server menu would replace the journal.
    public static void inspect(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || mc.level == null || mc.player.isSpectator()
                || !(mc.player.isShiftKeyDown() || mc.options.keyShift.isDown())
                || !mc.player.getItemInHand(event.getHand()).is(JDTEItems.ENGINEERING_JOURNAL.get())
                || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        var target = com.jdte.common.items.EngineeringJournalItem.target(mc.level.getBlockState(hit.getBlockPos()));
        if (target == net.minecraft.world.item.Items.AIR) return;
        event.setSwingHand(false);
        event.setCanceled(true);
        JournalScreen.lookup(BuiltInRegistries.ITEM.getKey(target).toString());
    }

    public static void slots(net.neoforged.neoforge.client.event.ContainerScreenEvent.Render.Foreground event) {
        var mc = Minecraft.getInstance();
        if (JDTEKeyMappings.JOURNAL.isUnbound() || !carrying(mc)) return;
        var screen = event.getContainerScreen();
        var g = event.getGuiGraphics();
        g.pose().pushPose();
        g.pose().translate(0,0,320);
        // Foreground coordinates are relative to the menu. Draw a small bookmark, clear of stack counts.
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || slot.x < 0 || slot.y < 0 || slot.x > screen.getXSize() || slot.y > screen.getYSize()
                    || !documented(slot.getItem())) continue;
            int x = slot.x + 12, y = slot.y;
            g.fill(x-1,y-1,x+5,y+5,0xff173d48);
            g.fill(x,y,x+4,y+4,0xffffcf65);
            g.fill(x+1,y+3,x+3,y+5,0xff173d48);
        }
        g.pose().popPose();
    }

    private static net.minecraft.world.item.Item hudTarget;
    private static Component prompt;
    private static boolean withBook;
    private static com.mojang.blaze3d.platform.InputConstants.Key binding;

    public static void hud(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || mc.player == null || mc.player.isSpectator()
                || ClassroomEvents.current() != null || !carrying(mc)) return;
        var item = target(mc);
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(JDTE.MODID)
                || item == JDTEItems.ENGINEERING_JOURNAL.get()) return;
        boolean book = mc.player.getMainHandItem().is(JDTEItems.ENGINEERING_JOURNAL.get())
                && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && com.jdte.common.items.EngineeringJournalItem.target(mc.level.getBlockState(hit.getBlockPos())) == item;
        if (!book && JDTEKeyMappings.JOURNAL.isUnbound()) return;
        if (item != hudTarget || book != withBook || binding != JDTEKeyMappings.JOURNAL.getKey()) {
            hudTarget = item;
            withBook = book;
            binding = JDTEKeyMappings.JOURNAL.getKey();
            prompt = book ? Component.translatable("jdte.journal.sneak_lookup", mc.options.keyShift.getTranslatedKeyMessage(),
                    mc.options.keyUse.getTranslatedKeyMessage(),item.getDescription())
                    : Component.translatable("jdte.journal.world_lookup",JDTEKeyMappings.JOURNAL.getTranslatedKeyMessage(),item.getDescription());
        }
        var g = event.getGuiGraphics();
        int x = g.guiWidth()/2, y = g.guiHeight()/2 + 22;
        int half = mc.font.width(prompt) / 2 + 5;
        g.fill(x-half,y-3,x+half,y+11,0xb51a2e37);
        g.drawCenteredString(mc.font,prompt,x,y,0xffffdf91);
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
