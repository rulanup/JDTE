package com.jdte.client.screens;

import com.jdte.common.network.data.GlowSettingsPayload;
import com.jdte.common.network.data.GlowBrushPayload;
import com.jdte.common.items.GooBrushItem;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.jdte.setup.JDTEItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GlowGooScreen extends Screen {
    private final java.util.function.IntConsumer save;
    private final net.minecraft.world.item.Item icon;
    private final int initial;
    private int value;
    private boolean preview;
    private Button decrease;
    private Button increase;
    private Button done;

    public static GlowGooScreen preview(int light, java.util.function.IntConsumer localSave) {
        var screen = new GlowGooScreen(JDTEItems.GLOW_GOO_BRUSH.get(), light, localSave);
        screen.preview = true;
        return screen;
    }

    public Button previewTarget(boolean confirm) {
        return preview ? (confirm ? done : decrease) : null;
    }

    /** Stable targets for the real brush screen, including after GUI scale changes. */
    public Button lightDecreaseButton() { return decrease; }
    public Button confirmButton() { return done; }
    public int selectedLight() { return value; }

    public Button previewIncrease() { return preview ? increase : null; }
    public int previewLight() { return value; }

    @Override public void onClose() {
        if (!preview) super.onClose();
    }
    private int x, y;

    public static void open(BlockPos pos, int value) {
        var target = pos.immutable();
        Minecraft.getInstance().setScreen(new GlowGooScreen(JDTEItems.GLOW_GOO.get(), value,
                next -> PacketDistributor.sendToServer(new GlowSettingsPayload(target, value, next))));
    }

    public static void leftClick(PlayerInteractEvent.LeftClickEmpty event) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || mc.player != event.getEntity() || mc.player.isSpectator()) return;
        var brush = JDTEItems.GLOW_GOO_BRUSH.get();
        var hand = mc.player.getMainHandItem().is(brush) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        var stack = mc.player.getItemInHand(hand);
        if (!stack.is(brush)) return;
        int value = GooBrushItem.light(stack);
        int slot = mc.player.getInventory().selected;
        mc.setScreen(new GlowGooScreen(brush, value,
                next -> PacketDistributor.sendToServer(new GlowBrushPayload(hand, slot, value, next))));
    }

    private GlowGooScreen(net.minecraft.world.item.Item icon, int value, java.util.function.IntConsumer save) {
        super(icon.getDescription());
        this.icon = icon;
        this.save = save;
        initial = this.value = value;
    }

    @Override protected void init() {
        x = width / 2 - 105;
        y = height / 2 - 56;
        decrease = addRenderableWidget(Button.builder(Component.literal("−"), b -> value = Math.max(0, value - 1))
                .bounds(x + 85, y + 31, 20, 20).build());
        increase = addRenderableWidget(Button.builder(Component.literal("+"), b -> value = Math.min(15, value + 1))
                .bounds(x + 178, y + 31, 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("jdte.warm_light.reset"), b -> value = 15)
                .bounds(x + 12, y + 80, 90, 20).build());
        done = addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (initial != value) save.accept(value);
            onClose();
        }).bounds(x + 108, y + 80, 90, 20).build());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= x + 15 && mx < x + 195 && my >= y + 54 && my < y + 73) {
            value = 1 + (int) (mx - x - 15) / 12;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        if (!preview) super.renderBackground(g, mx, my, delta);
        g.blitSprite(ResourceLocation.fromNamespaceAndPath("justdirethings", "background"), x, y, 210, 112);
        g.renderItem(icon.getDefaultInstance(), x + 11, y + 8);
        g.drawString(font, title, x + 32, y + 12, 0x404040, false);
        g.drawString(font, Component.translatable("jdte.warm_light.intensity"), x + 13, y + 37, 0x404040, false);
        g.fill(x + 108, y + 32, x + 175, y + 50, 0xff383838);
        g.drawCenteredString(font, value + " / 15", x + 142, y + 37, 0xffffeb91);
        for (int i = 0; i < 15; i++) {
            int left = x + 15 + 12 * i;
            g.fill(left, y + 57, left + 11, y + 70, 0xff494844);
            if (i < value) g.fill(left + 1, y + 58, left + 10, y + 69, 0xffff9900 + 0x604 * i);
        }
    }
}
