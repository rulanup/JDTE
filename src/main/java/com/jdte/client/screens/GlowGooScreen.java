package com.jdte.client.screens;

import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.items.GooBrushItem;
import com.jdte.common.network.data.GlowBrushPayload;
import com.jdte.common.network.data.GlowSettingsPayload;
import com.jdte.setup.JDTEItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GlowGooScreen extends Screen {
    private static final int WIDTH = 220;
    private static final int HEIGHT = 142;
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final ResourceLocation ADD_ICON = ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/add.png");
    private static final ResourceLocation REMOVE_ICON = ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/remove.png");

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

    private Button iconButton(int bx, int by, Component label, ResourceLocation tex, Runnable action) {
        return addRenderableWidget(new Button(bx, by, 16, 16, label, b -> action.run(), s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float delta) {
                g.blit(tex, getX(), getY(), 0, 0, 16, 16, 16, 16);
                if (isHoveredOrFocused()) g.fill(getX(), getY(), getX() + 16, getY() + 16, 0x55FFFFFF);
            }
        });
    }

    @Override protected void init() {
        x = (width - WIDTH) / 2;
        y = (height - HEIGHT) / 2;
        decrease = iconButton(x + 92, y + 66, Component.literal("−"), REMOVE_ICON, () -> value = Math.max(0, value - 1));
        increase = iconButton(x + 190, y + 66, Component.literal("+"), ADD_ICON, () -> value = Math.min(15, value + 1));
        addRenderableWidget(Button.builder(Component.translatable("jdte.warm_light.reset"), b -> value = 15)
                .bounds(x + 14, y + 112, 92, 20).build());
        done = addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            if (initial != value) save.accept(value);
            onClose();
        }).bounds(x + 114, y + 112, 92, 20).build());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= x + 16 && mx < x + 204 && my >= y + 89 && my < y + 106) {
            value = Math.clamp((int) ((mx - (x + 20)) / 12) + 1, 0, 15);
            if (mx < x + 20) value = 0;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        if (!preview) super.renderBackground(g, mx, my, delta);
        g.blitSprite(BACKGROUND, x, y, WIDTH, HEIGHT);
        g.renderItem(icon.getDefaultInstance(), x + 11, y + 7);
        g.drawString(font, title, x + 31, y + 11, 0x353535, false);
        g.fill(x + 11, y + 25, x + WIDTH - 11, y + 26, 0xFF8B8B8B);
        g.fill(x + 11, y + 26, x + WIDTH - 11, y + 27, 0xFFEEEEEE);

        // Live radial glow preview banner
        int px0 = x + 14, py0 = y + 31, px1 = x + WIDTH - 14, py1 = y + 60;
        MachineGuiStyle.drawRecess(g, px0, py0, px1, py1);
        g.fill(px0 + 1, py0 + 1, px1 - 1, py1 - 1, 0xFF1F232C);
        int cx = (px0 + px1) / 2, cy = (py0 + py1) / 2;
        if (value > 0) {
            MachineGuiStyle.enableScissor(g, px0 + 1, py0 + 1, px1 - 1, py1 - 1);
            float power = value / 15.0F;
            int maxR = Math.max(8, (int) ((px1 - px0 - 20) * 0.45F * power));
            for (int r = maxR; r >= 2; r -= 2) {
                float frac = r / (float) maxR;
                int alpha = (int) (Math.clamp((1.0F - frac * frac) * 0.56F * power, 0.0F, 1.0F) * 255);
                g.fill(cx - r, Math.max(py0 + 1, cy - Math.max(4, r / 3)),
                        cx + r, Math.min(py1 - 1, cy + Math.max(4, r / 3)), (alpha << 24) | 0xFFDC78);
            }
            g.disableScissor();
        }
        g.renderItem(icon.getDefaultInstance(), cx - 8, cy - 8);

        // Stepper row
        g.drawString(font, Component.translatable("jdte.warm_light.intensity"), x + 14, y + 70, 0x353535, false);
        MachineGuiStyle.drawRecess(g, x + 111, y + 66, x + 187, y + 82);
        g.fill(x + 112, y + 67, x + 186, y + 81, 0xFF2B2F38);
        g.drawCenteredString(font, value + " / 15", x + 149, y + 70, value == 0 ? 0xFF9A9AA0 : 0xFFFFEB91);

        // Recessed 15-step warm-amber intensity bar
        MachineGuiStyle.drawRecess(g, x + 18, y + 89, x + 202, y + 105);
        g.fill(x + 19, y + 90, x + 201, y + 104, 0xFF2B2F38);
        for (int i = 0; i < 15; i++) {
            int left = x + 20 + 12 * i;
            g.fill(left, y + 91, left + 11, y + 103, 0xFF3E3B35);
            if (i < value) {
                int body = MachineGuiStyle.lerpColor(0xFFD97C18, 0xFFFFEE96, i / 14.0F);
                g.fill(left + 1, y + 92, left + 10, y + 102, body);
                g.fill(left + 1, y + 92, left + 10, y + 93, 0xFFFFF8D0);
            }
        }
    }
}
