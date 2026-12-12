package com.jdte.client.screens;

import com.jdte.JDTE;
import com.jdte.client.ControlledClonePlayback;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.network.data.PlayerCloneRecordingPayload;
import com.jdte.client.screens.util.MachineGuiStyle;
import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.containers.PlayerCloneContainer.AccessorySlot;
import com.jdte.common.containers.PlayerCloneContainer.State;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static com.jdte.common.containers.PlayerCloneContainer.CLONE_Y;
import static com.jdte.common.containers.PlayerCloneContainer.CURIO_OFFSET;
import static com.jdte.common.containers.PlayerCloneContainer.PLAYER_Y;

public final class PlayerCloneScreen extends AbstractContainerScreen<PlayerCloneContainer> {
    private static final ResourceLocation PANEL = JDTE.id("textures/gui/player_clone.png");
    private static final ResourceLocation DEPLOY = jdtButton("showfakeplayer");
    private static final ResourceLocation SWITCH = jdtButton("positionswap");
    private static final ResourceLocation STORE = jdtButton("pullitems");
    private static final ResourceLocation HEART = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation FOOD = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final String TEXT = "jdte.screen.player_clone.";
    static final WidgetSprites BUTTON = new WidgetSprites(ResourceLocation.withDefaultNamespace("widget/button"),
            ResourceLocation.withDefaultNamespace("widget/button_disabled"),
            ResourceLocation.withDefaultNamespace("widget/button_highlighted"));
    private static final int PANEL_WIDTH = 282;
    private static final int PANEL_HEIGHT = 230;
    private static final int TEXT_COLOR = 0x404040;
    private static final int SUBTLE_TEXT = 0x5E5E5E;
    private static final int RAIL_X = 271;

    private final ItemStack module = new ItemStack(JDTEItems.PLAYER_CLONE_MODULE.get());
    private final PlayerCloneAutomationWindow automation;
    private PlayerCloneEntity preview;
    private int pendingPlayback = -1;

    public PlayerCloneScreen(PlayerCloneContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = PANEL_WIDTH;
        imageHeight = PANEL_HEIGHT;
        automation = new PlayerCloneAutomationWindow(menu, this::sendButton);
    }

    @Override
    protected void init() {
        super.init();
        State state = menu.view().state();
        preview = null;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> sendButton(PlayerCloneContainer.PREVIOUS))
                .bounds(leftPos + 45, topPos + 4, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> sendButton(PlayerCloneContainer.NEXT))
                .bounds(leftPos + 134, topPos + 4, 16, 16).build());
        if ((state == State.DEPLOYED || state == State.CONTROLLING) && minecraft.player != null) {
            var player = minecraft.player;
            preview = new PlayerCloneEntity(JDTEEntities.PLAYER_CLONE.get(), player.level());
            preview.initialize(player, menu::cloneEquipment);
            preview.setAppearance(menu.view().appearance());
        }
        if (state == State.CONTROLLING) {
            addAction(155, SWITCH, "return", "return_tip", false, PlayerCloneContainer.SWITCH_BUTTON);
        } else if (state == State.DEPLOYED) {
            addAction(155, SWITCH, "enter", "enter_tip", true, PlayerCloneContainer.SWITCH_BUTTON);
            addAction(215, STORE, "store", "store_tip", true, PlayerCloneContainer.STORE_BUTTON);
        } else {
            addAction(155, DEPLOY, "deploy", "deploy_tip", true, PlayerCloneContainer.DEPLOY_BUTTON);
        }
        addModule(155, "clips", PlayerCloneAutomationWindow.Panel.RECORDINGS);
        addModule(215, "actions", PlayerCloneAutomationWindow.Panel.ACTIONS);
        automation.resize(width, height);
        updateButtons();
    }

    private void addModule(int x, String key, PlayerCloneAutomationWindow.Panel panel) {
        addRenderableWidget(new CloneActionButton(leftPos + x, topPos + 5, null, key, key + "_tip", false,
                () -> automation.toggle(panel, width / 2, height / 2, width, height)));
    }

    public boolean accepts(PlayerCloneRecordingPayload.Playback playback) {
        return menu.view().state() == State.CONTROLLING && playback.menuId() == menu.containerId
                && PlayerCloneAutomationManager.isRecordingPlayback(pendingPlayback)
                && playback.button() == pendingPlayback && playback.frames().length > 0;
    }

    private void sendButton(int id) {
        if (menu.view().state() == State.CONTROLLING) {
            pendingPlayback = PlayerCloneAutomationManager.isRecordingPlayback(id) ? id : -1;
            if (id == PlayerCloneAutomationManager.STOP) ControlledClonePlayback.stop();
            if (PlayerCloneAutomationManager.isActionButton(id)
                    || id >= PlayerCloneAutomationManager.STANCE && id < PlayerCloneAutomationManager.HOTBAR) {
                ControlledClonePlayback.toggle(id);
                return;
            }
        }
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
        if (preview != null) {
            preview.updateEquipment(menu::cloneEquipment);
        }
    }

    private void updateButtons() {
        for (var child : children()) {
            if (child instanceof CloneActionButton button) {
                button.updateAvailability();
            }
        }
    }

    private void addAction(int x, ResourceLocation icon, String label, String tooltip, boolean needsModule, int buttonId) {
        addRenderableWidget(new CloneActionButton(leftPos + x, topPos + 26, icon, label, tooltip, needsModule,
                () -> sendButton(buttonId)));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        var number = Component.translatable(TEXT + "number", menu.cloneIndex() + 1, Math.max(1, menu.cloneCount()));
        drawFitted(graphics, number, 64, 9, 68, TEXT_COLOR);
        if (isHovering(62, 4, 71, 16, mouseX, mouseY)) {
            var list = new java.util.ArrayList<Component>();
            list.add(title);
            for (int i = 0; i < menu.cloneCount(); i++) {
                String key = menu.working(i) ? "action_running" : menu.deployed(i) ? "state.deployed" : "state.stored";
                list.add(Component.literal((i == menu.cloneIndex() ? "> " : "  ") + (i + 1) + "  ").append(Component.translatable(TEXT + key)));
            }
            setTooltipForNextRenderPass(list.stream().map(Component::getVisualOrderText).toList());
        }
        State state = menu.view().state();
        int light = switch (state) {
            case CONTROLLING -> 0xFFEAB04F;
            case DEPLOYED -> 0xFF79DDBE;
            case STORED -> 0xFF96BEDC;
            case UNDEPLOYED -> 0xFF898F8E;
        };
        drawIndicator(graphics, 46, 24, light);
        String status = switch (state) {
            case CONTROLLING -> "state.controlling";
            case DEPLOYED -> menu.automation() != 0 ? "action_running" : "state.deployed";
            case STORED -> "state.stored";
            case UNDEPLOYED -> "state.undeployed";
        };
        drawFitted(graphics, Component.translatable(TEXT + status), 54, 22, 97, TEXT_COLOR);
        drawFitted(graphics, location(), 45, 35, 107, SUBTLE_TEXT);

        renderBodyLabels(graphics, true, CLONE_Y);
        renderBodyLabels(graphics, false, PLAYER_Y);
    }

    private Component location() {
        var view = menu.view();
        var position = menu.clonePosition();
        if (position == null || view.dimension() == null) {
            return Component.translatable(TEXT + (view.state() == State.STORED ? "inventory_retained" : "choose_location"));
        }
        var dimension = view.dimension();
        String key = dimension.getNamespace().equals("minecraft")
                ? TEXT + "dimension." + dimension.getPath() : dimension.toLanguageKey("dimension");
        return Component.translatableWithFallback(key, dimension.toString()).append("  ").append(position.toShortString());
    }

    private void renderBodyLabels(GuiGraphics graphics, boolean clone, int y) {
        boolean live = menu.view().isLive(clone);
        drawIndicator(graphics, 12, y - 9, live ? 0xFFEAB04F : 0xFF8DA3A0);
        Component name = Component.translatable(TEXT + (clone ? "clone_inventory" : "player_inventory"));
        drawFitted(graphics, name, 20, y - 11, 72, TEXT_COLOR);
        if (live && minecraft.player != null) {
            var player = minecraft.player;
            graphics.blitSprite(HEART, 96, y - 12, 9, 9);
            drawFitted(graphics, Component.literal(Integer.toString((int) Math.ceil(player.getHealth()))),
                    106, y - 11, 15, 0x782B2B);
            graphics.blitSprite(FOOD, 122, y - 12, 9, 9);
            graphics.drawString(font, Integer.toString(player.getFoodData().getFoodLevel()), 132, y - 11, 0x62492F, false);
            drawFitted(graphics, Component.literal("Lv " + player.experienceLevel), 148, y - 11, 24, 0x3A5C33);
        } else if (!clone || menu.view().state() != State.UNDEPLOYED) {
            if (clone) {
                graphics.blitSprite(HEART, 96, y - 12, 9, 9);
                drawFitted(graphics, Component.literal(Integer.toString((int) Math.ceil(menu.cloneHealth()))),
                        106, y - 11, 19, 0x782B2B);
            }
            graphics.drawString(font, menu.occupiedSlots(clone) + " / 41", 127, y - 11, SUBTLE_TEXT, false);
        }
        graphics.drawString(font, Component.translatable(TEXT + "equipment"), 181, y - 11, TEXT_COLOR, false);
        graphics.drawString(font, Component.translatable(TEXT + "accessories"), 181, y + 20, TEXT_COLOR, false);
        if (menu.pages(clone) > 1) {
            String range = (menu.page(clone) + 1) + " / " + menu.pages(clone);
            graphics.drawString(font, range, 269 - font.width(range), y + 20, SUBTLE_TEXT, false);
        }
        if (clone && menu.view().state() == State.UNDEPLOYED) {
            drawCentered(graphics, Component.translatable(TEXT + "empty_clone"), 90, y + 32);
        }
        if (menu.view().keys(clone).isEmpty()) {
            String key = !menu.view().curiosInstalled() ? "curios_optional" : "no_accessories";
            drawCentered(graphics, Component.translatable(TEXT + key), 225, y + 44);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(PANEL, leftPos, topPos, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, 512, 256);
        for (var slot : menu.slots) {
            if (slot instanceof AccessorySlot && slot.isActive()) {
                graphics.blit(PANEL, leftPos + slot.x - 1, topPos + slot.y - 1, 288, 0, 18, 18, 512, 256);
            }
        }
        if (menu.view().state() == State.UNDEPLOYED) {
            graphics.fill(leftPos + 10, topPos + CLONE_Y - 1, leftPos + 172, topPos + CLONE_Y + 73, 0x99C6C6C6);
            graphics.fill(leftPos + 180, topPos + CLONE_Y - 1, leftPos + 270, topPos + CLONE_Y + 17, 0x99C6C6C6);
        }
        renderRail(graphics, true, CLONE_Y);
        renderRail(graphics, false, PLAYER_Y);
        if (preview != null) {
            MachineGuiStyle.renderEntityInBox(graphics, leftPos + 10, topPos + 7, leftPos + 37, topPos + 46, preview, -35.0F);
        } else {
            graphics.renderItem(module, leftPos + 15, topPos + 19);
        }
    }

    private void renderRail(GuiGraphics graphics, boolean clone, int y) {
        int pages = menu.pages(clone);
        if (pages <= 1) {
            return;
        }
        int x = leftPos + RAIL_X;
        int top = topPos + y + CURIO_OFFSET - 1;
        graphics.fill(x, top, x + 6, top + 36, 0xFF373737);
        graphics.fill(x + 1, top + 1, x + 6, top + 36, 0xFFFFFFFF);
        graphics.fill(x + 1, top + 1, x + 5, top + 35, 0xFF8B8B8B);
        int size = Math.max(6, 34 / pages);
        int start = top + 1 + (34 - size) * menu.page(clone) / (pages - 1);
        graphics.fill(x + 1, start, x + 5, start + size, 0xFF555555);
        graphics.fill(x + 1, start, x + 4, start + size - 1, 0xFFFFFFFF);
        graphics.fill(x + 2, start + 1, x + 4, start + size - 1, 0xFFC6C6C6);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (automation.covers(mouseX, mouseY)) {
            return true;
        }
        if (scrollY != 0) {
            for (boolean clone : new boolean[]{true, false}) {
                if (overCurios(mouseX, mouseY, clone, 178) && menu.pages(clone) > 1) {
                    scrollAccessories(clone, scrollY < 0);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (automation.click(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            for (boolean clone : new boolean[]{true, false}) {
                if (overCurios(mouseX, mouseY, clone, RAIL_X) && menu.pages(clone) > 1) {
                    int y = clone ? CLONE_Y : PLAYER_Y;
                    scrollAccessories(clone, mouseY >= topPos + y + CURIO_OFFSET + 17);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return automation.drag(mouseX, mouseY, button, width, height) || (!automation.covers(mouseX, mouseY)
                && super.mouseDragged(mouseX, mouseY, button, dx, dy));
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return automation.release(mouseX, mouseY, button) || super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && automation.close()) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean overCurios(double x, double y, boolean clone, int startX) {
        int top = (clone ? CLONE_Y : PLAYER_Y) + CURIO_OFFSET - 1;
        return inside(x, y, startX, top, 277, top + 36);
    }

    private void scrollAccessories(boolean clone, boolean forward) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                    PlayerCloneContainer.SCROLL_BUTTON + (clone ? 0 : 2) + (forward ? 1 : 0));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean overAutomation = automation.covers(mouseX, mouseY);
        super.render(graphics, overAutomation ? -1000 : mouseX, overAutomation ? -1000 : mouseY, partialTick);
        automation.render(graphics, font, mouseX, mouseY);
        if (overAutomation) {
            return;
        }
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            renderTooltip(graphics, mouseX, mouseY);
        } else if (hoveredSlot instanceof AccessorySlot accessory) {
            var key = accessory.key();
            Component type = key.type().isEmpty() ? Component.translatable(TEXT + "retained_accessory")
                    : Component.translatableWithFallback("curios.identifier." + key.type(), key.type());
            Component label = Component.translatable(TEXT + (key.cosmetic() ? "cosmetic_slot" : "accessory_slot"),
                    type, key.index() + 1);
            if (accessory.locked()) {
                graphics.renderComponentTooltip(font, List.of(label, Component.translatable(TEXT + "transfer_paused")),
                        mouseX, mouseY);
            } else {
                graphics.renderTooltip(font, label, mouseX, mouseY);
            }
        } else if (inside(mouseX, mouseY, 45, 34, 151, 46) && menu.view().position() != null) {
            graphics.renderTooltip(font, location(), mouseX, mouseY);
        } else if (menu.view().state() != State.UNDEPLOYED
                && (inside(mouseX, mouseY, 10, CLONE_Y - 12, 93, CLONE_Y - 1)
                || inside(mouseX, mouseY, 10, PLAYER_Y - 12, 93, PLAYER_Y - 1))) {
            graphics.renderTooltip(font, Component.translatable(TEXT + "transfer_tip"),
                    mouseX, mouseY);
        } else {
            int y = menu.view().isLive(true) ? CLONE_Y : PLAYER_Y;
            if (inside(mouseX, mouseY, 95, y - 13, 174, y - 1) && minecraft.player != null) {
                var player = minecraft.player;
                graphics.renderTooltip(font, Component.translatable(TEXT + "vitals", (int) Math.ceil(player.getHealth()),
                        (int) Math.ceil(player.getMaxHealth()), player.getFoodData().getFoodLevel(), player.experienceLevel),
                        mouseX, mouseY);
            } else if (!menu.view().isLive(true) && menu.view().state() != State.UNDEPLOYED
                    && inside(mouseX, mouseY, 95, CLONE_Y - 13, 126, CLONE_Y - 1)) {
                graphics.renderTooltip(font, Component.translatable(TEXT + "clone_health",
                        menu.cloneHealth(), menu.cloneHealthLimit()), mouseX, mouseY);
            }
        }
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int right, int bottom) {
        return mouseX >= leftPos + x && mouseX < leftPos + right && mouseY >= topPos + y && mouseY < topPos + bottom;
    }

    private void drawCentered(GuiGraphics graphics, Component text, int x, int y) {
        graphics.drawString(font, text, x - font.width(text) / 2, y, SUBTLE_TEXT, false);
    }

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color) {
        if (font.width(text) <= maxWidth) {
            graphics.drawString(font, text, x, y, color, false);
        } else {
            String shortened = font.substrByWidth(text, maxWidth - font.width("…")).getString() + "…";
            graphics.drawString(font, shortened, x, y, color, false);
        }
    }

    private void drawShadowFitted(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color, boolean center) {
        String shown = font.width(text) <= maxWidth ? text.getString()
                : font.substrByWidth(text, maxWidth - font.width("…")).getString() + "…";
        int left = center ? x + (maxWidth - font.width(shown)) / 2 : x;
        graphics.drawString(font, shown, left, y, color, true);
    }

    private static void drawIndicator(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x - 1, y - 1, x + 4, y + 4, 0xFF353A3B);
        graphics.fill(x, y, x + 3, y + 3, color);
        graphics.fill(x, y, x + 2, y + 1, MachineGuiStyle.lerpColor(color, 0xFFFFFFFF, 0.58F));
    }

    private static ResourceLocation jdtButton(String name) {
        return ResourceLocation.fromNamespaceAndPath("justdirethings", "textures/gui/buttons/" + name + ".png");
    }

    private final class CloneActionButton extends Button {
        private final ResourceLocation icon;
        private final boolean needsModule;
        private final Tooltip enabledTip;
        private final Tooltip disabledTip = Tooltip.create(Component.translatable(TEXT + "module_required"));

        private CloneActionButton(int x, int y, ResourceLocation icon, String label, String tooltip,
                                  boolean needsModule, Runnable action) {
            super(x, y, 57, icon == null ? 14 : 18, Component.translatable(TEXT + label), button -> action.run(), DEFAULT_NARRATION);
            this.icon = icon;
            this.needsModule = needsModule;
            enabledTip = Tooltip.create(Component.translatable(TEXT + tooltip));
        }

        private void updateAvailability() {
            active = !needsModule || menu.hasModule();
            setTooltip(active ? enabledTip : disabledTip);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            graphics.blitSprite(BUTTON.get(active, isHoveredOrFocused()), x, y, getWidth(), getHeight());
            int color = active ? 0xFFFFFF : 0xA0A0A0;
            if (icon == null) {
                drawShadowFitted(graphics, getMessage(), x + 3, y + (getHeight() - 8) / 2, getWidth() - 6, color, true);
                return;
            }
            graphics.blit(icon, x + 1, y + 1, 0, 0, 16, 16, 16, 16);
            if (!active) {
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x66404040);
            }
            drawShadowFitted(graphics, getMessage(), x + 19, y + 5, getWidth() - 22, color, false);
        }
    }
}
