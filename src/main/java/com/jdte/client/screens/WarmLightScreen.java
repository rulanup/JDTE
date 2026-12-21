package com.jdte.client.screens;

import com.jdte.JDTE;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.blocks.WarmLightTorchBlock;
import com.jdte.common.manager.WarmLightSettings;
import com.jdte.common.network.data.WarmLightSettingsPayload;
import com.jdte.setup.JDTEBlocks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WarmLightScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final int WIDTH = 224;
    private static final int HEIGHT = 184;
    private final BlockPos pos;
    private final WarmLightSettings original;
    private int range;
    private int brightness;
    private boolean falloff;
    private int x, y;
    private Button mode;

    public WarmLightScreen(BlockPos pos, BlockState state) {
        super(state.getBlock().getName());
        this.pos = pos.immutable();
        original = WarmLightTorchBlock.settings(state);
        range = original.range();
        brightness = original.brightness();
        falloff = original.falloff();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("jdte.warm_light." + key, args);
    }

    @Override
    protected void init() {
        x = (width - WIDTH) / 2;
        y = (height - HEIGHT) / 2;
        step(71, false, () -> range = Math.max(1, range - 1));
        step(71, true, () -> range = Math.min(4, range + 1));
        step(95, false, () -> brightness = Math.max(0, brightness - 1));
        step(95, true, () -> brightness = Math.min(15, brightness + 1));
        mode = addRenderableWidget(Button.builder(modeName(), b -> {
            falloff = !falloff;
            b.setMessage(modeName());
        }).bounds(x + 114, y + 118, 96, 18).build());
        mode.setTooltip(Tooltip.create(text("falloff_tip")));
        addRenderableWidget(Button.builder(text("reset"), b -> {
            range = 3;
            brightness = 14;
            falloff = false;
            mode.setMessage(modeName());
        }).bounds(x + 12, y + 153, 96, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            var updated = new WarmLightSettings(range, brightness, falloff);
            if (!original.equals(updated)) PacketDistributor.sendToServer(new WarmLightSettingsPayload(pos, original, updated));
            onClose();
        }).bounds(x + 116, y + 153, 96, 20).build());
    }

    private Component modeName() {
        return text(falloff ? "fade" : "uniform");
    }

    private void step(int offset, boolean increase, Runnable action) {
        var icon = ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/" + (increase ? "add" : "remove") + ".png");
        addRenderableWidget(new Button(x + (increase ? 194 : 94), y + offset, 16, 16, Component.literal(increase ? "+" : "-"),
                b -> action.run(), supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float delta) {
                g.blit(icon, getX(), getY(), 0, 0, 16, 16, 16, 16);
                if (isHoveredOrFocused()) g.fill(getX(), getY(), getX() + 16, getY() + 16, 0x55FFFFFF);
            }
        });
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        if (minecraft.level == null || minecraft.player == null || !minecraft.player.canInteractWithBlock(pos, 1)
                || !minecraft.level.getBlockState(pos).is(JDTEBlocks.WARM_LIGHT_TORCH.get())) onClose();
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && mx >= x + 12 && mx < x + WIDTH - 12 && my >= y + 139 && my < y + 149) {
            brightness = mx < x + 16 ? 0 : Math.clamp(1 + (int) ((mx - (x + 14)) / 13), 0, 15);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        g.blitSprite(BACKGROUND, x, y, WIDTH, HEIGHT);
        g.renderItem(JDTEBlocks.WARM_LIGHT_TORCH.get().asItem().getDefaultInstance(), x + 10, y + 7);
        g.drawString(font, title, x + 30, y + 11, 0x353535, false);
        g.fill(x + 11, y + 25, x + WIDTH - 11, y + 26, 0xFF8B8B8B);
        g.fill(x + 11, y + 26, x + WIDTH - 11, y + 27, 0xFFEEEEEE);

        var state = minecraft.level.getBlockState(pos);
        boolean off = brightness == 0 || state.getOptionalValue(BlockStateProperties.POWERED).orElse(false);
        int radius = 16 << range;
        int span = radius * 2 + 1;

        // Live radial light-field preview banner
        int px0 = x + 12, py0 = y + 31, px1 = x + WIDTH - 12, py1 = y + 64;
        MachineGuiStyle.drawRecess(g, px0, py0, px1, py1);
        g.fill(px0 + 1, py0 + 1, px1 - 1, py1 - 1, 0xFF1F232C);
        int cx = (px0 + px1) / 2, cy = (py0 + py1) / 2 + 1;
        if (!off) {
            MachineGuiStyle.enableScissor(g, px0 + 1, py0 + 1, px1 - 1, py1 - 1);
            float power = brightness / 15.0F;
            int halfW = Math.min((px1 - px0) / 2, (int) ((px1 - px0) * (0.14F + 0.09F * range)));
            for (int r = halfW; r >= 2; r -= 2) {
                float frac = r / (float) Math.max(1, halfW);
                float alpha = falloff ? (1.0F - frac * frac) * 0.52F * power : 0.34F * power * (frac < 0.85F ? 1.0F : 0.45F);
                int col = ((int) (Math.clamp(alpha, 0.0F, 1.0F) * 255) << 24) | 0xFFD06A;
                g.fill(cx - r, Math.max(py0 + 1, cy - Math.max(4, r / 4)), cx + r, Math.min(py1 - 1, cy + Math.max(4, r / 4)), col);
            }
            g.disableScissor();
        }
        g.renderItem(JDTEBlocks.WARM_LIGHT_TORCH.get().asItem().getDefaultInstance(), cx - 8, cy - 8);
        MachineGuiStyle.drawScaledTextLeft(g, font, text(off ? "off" : "coverage", span, radius + 1).getString(),
                px0 + 5, py0 + 4, 0.7F, off ? 0xFFFF8888 : 0xFFFFF0C4);

        // Control rows
        g.drawString(font, text("radius"), x + 13, y + 75, 0x353535, false);
        g.drawString(font, text("intensity"), x + 13, y + 99, 0x353535, false);
        g.drawString(font, text("mode"), x + 13, y + 123, 0x353535, false);
        value(g, 71, radius + " / " + radius / 2);
        value(g, 95, brightness + " / 15");

        // Recessed mode icon badge
        MachineGuiStyle.drawRecess(g, x + 93, y + 118, x + 111, y + 136);
        g.fill(x + 94, y + 119, x + 110, y + 135, 0xFF2B2F38);
        g.blit(JDTE.id("textures/gui/" + (falloff ? "warm_fade" : "warm_uniform") + ".png"), x + 94, y + 119, 0, 0, 16, 16, 16, 16);

        // Clickable warm-amber intensity pip strip (0..15)
        MachineGuiStyle.drawRecess(g, x + 12, y + 140, x + WIDTH - 12, y + 148);
        for (int i = 0; i < 15; i++) {
            int lx = x + 14 + i * 13;
            g.fill(lx, y + 141, lx + 12, y + 147, 0xFF3E3B35);
            if (i < brightness) {
                int col = MachineGuiStyle.lerpColor(0xFFE08C20, 0xFFFFF0A0, i / 14.0F);
                g.fill(lx, y + 141, lx + 12, y + 147, col);
                g.fill(lx, y + 141, lx + 12, y + 142, 0xFFFFF8D0);
            }
        }
    }

    private void value(GuiGraphics g, int offset, String label) {
        int top = y + offset;
        MachineGuiStyle.drawRecess(g, x + 113, top, x + 191, top + 16);
        g.fill(x + 114, top + 1, x + 190, top + 15, 0xFF2B2F38);
        g.drawCenteredString(font, label, x + 152, top + 4, 0xFFFFE599);
    }
}
