package com.jdte.client.screens;

import com.jdte.JDTE;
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
    private static final int WIDTH = 212;
    private static final int HEIGHT = 166;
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
        step(32, false, () -> range = Math.max(1, range - 1));
        step(32, true, () -> range = Math.min(4, range + 1));
        step(58, false, () -> brightness = Math.max(0, brightness - 1));
        step(58, true, () -> brightness = Math.min(15, brightness + 1));
        mode = addRenderableWidget(Button.builder(modeName(), b -> {
            falloff = !falloff;
            b.setMessage(modeName());
        }).bounds(x + 87, y + 81, 112, 20).build());
        mode.setTooltip(Tooltip.create(text("falloff_tip")));
        addRenderableWidget(Button.builder(text("reset"), b -> {
            range = 3;
            brightness = 14;
            falloff = false;
            mode.setMessage(modeName());
        }).bounds(x + 12, y + 134, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            var updated = new WarmLightSettings(range, brightness, falloff);
            if (!original.equals(updated)) PacketDistributor.sendToServer(new WarmLightSettingsPayload(pos, original, updated));
            onClose();
        }).bounds(x + 110, y + 134, 90, 20).build());
    }

    private Component modeName() {
        return text(falloff ? "fade" : "uniform");
    }

    private void step(int offset, boolean increase, Runnable action) {
        var icon = ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/" + (increase ? "add" : "remove") + ".png");
        addRenderableWidget(new Button(x + (increase ? 181 : 89), y + offset, 16, 16, Component.literal(increase ? "+" : "-"),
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

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        g.blitSprite(BACKGROUND, x, y, WIDTH, HEIGHT);
        g.renderItem(JDTEBlocks.WARM_LIGHT_TORCH.get().asItem().getDefaultInstance(), x + 10, y + 8);
        g.drawString(font, title, x + 30, y + 12, 0x404040, false);
        g.fill(x + 11, y + 26, x + 201, y + 27, 0xff929292);
        g.fill(x + 11, y + 27, x + 201, y + 28, 0xffeeeeee);
        g.drawString(font, text("radius"), x + 13, y + 36, 0x404040, false);
        g.drawString(font, text("intensity"), x + 13, y + 62, 0x404040, false);
        g.drawString(font, text("mode"), x + 13, y + 87, 0x404040, false);
        int radius = 16 << range;
        value(g, 32, radius + " / " + radius / 2);
        value(g, 58, brightness + " / 15");
        var state = minecraft.level.getBlockState(pos);
        boolean off = brightness == 0 || state.getOptionalValue(BlockStateProperties.POWERED).orElse(false);
        g.blit(JDTE.id("textures/gui/" + (falloff ? "warm_fade" : "warm_uniform") + ".png"), x + 66, y + 83, 0, 0, 16, 16, 16, 16);
        int span = radius * 2 + 1;
        g.drawString(font, text(off ? "off" : "coverage", span, radius + 1), x + 13, y + 113, off ? 0x8b2525 : 0x30512e, false);
    }

    private void value(GuiGraphics g, int offset, String label) {
        int top = y + offset;
        g.fill(x + 109, top, x + 177, top + 16, 0xffffffff);
        g.fill(x + 109, top, x + 176, top + 15, 0xff373737);
        g.fill(x + 110, top + 1, x + 176, top + 15, 0xff666666);
        g.drawCenteredString(font, label, x + 143, top + 4, 0xfff5c0);
    }
}
