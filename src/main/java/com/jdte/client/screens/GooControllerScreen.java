package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooRoute.Mode;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.network.data.GooNetworkPayload.Apply;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class GooControllerScreen extends AbstractContainerScreen<GooControllerContainer> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath("justdirethings", "background");
    private static final int LEFT = 9;
    private static final int RIGHT = 181;
    private static final int LIST_TOP = 49;
    private static final int ROW_HEIGHT = 22;
    private static final int INK = 0x363636;
    private final Set<BlockPos> selected = new LinkedHashSet<>();
    private List<Row> visible = List.of();
    private EditBox search;
    private Button mode, same, all, apply, previous, next;
    private final Button[] channels = new Button[2];
    private final Button[] sides = new Button[2];
    private final Port[] ports = {GooRoute.OFF, GooRoute.OFF};
    private Mode draft = Mode.MONITOR;
    private int generation = -1;
    private int revision = -1;
    private int page;
    private int rows;
    private int picker = -1;
    private boolean movingOnly;
    private Button activity;
    private Button inheritance;
    private boolean inherit;

    public GooControllerScreen(GooControllerContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 316;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("jdte.screen.goo." + key, args);
    }

    private static Component label(Enum<?> value) { return text(value.name().toLowerCase(Locale.ROOT)); }

    private Button button(int x, int y, int width, Component name, Runnable action) {
        return addRenderableWidget(Button.builder(name, b -> action.run()).bounds(leftPos + x, topPos + y, width, 18).build());
    }

    @Override protected void init() {
        rows = Math.clamp((height - 84) / ROW_HEIGHT, 3, GuiUpgradeLayoutConfig.getInstance().getGooControllerRows());
        imageHeight = Math.max(195, 83 + rows * ROW_HEIGHT);
        super.init();
        String query = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + LEFT + 1, topPos + 28, 111, 16, text("find")));
        search.setHint(text("find"));
        search.setValue(query);
        search.setResponder(value -> { page = 0; filter(); });
        activity = button(124, 27, 48, Component.empty(), () -> { movingOnly = !movingOnly; page = 0; filter(); });
        int footer = imageHeight - 27;
        previous = button(LEFT, footer, 17, Component.literal("<"), () -> page--);
        next = button(60, footer, 17, Component.literal(">"), () -> page++);
        same = button(80, footer, 44, text("same"), () -> selectGroup(true));
        same.setTooltip(Tooltip.create(text("same_hint")));
        all = button(126, footer, 46, text("select"), () -> selectGroup(false));
        all.setTooltip(Tooltip.create(text("select_hint")));
        mode = button(RIGHT, 44, 126, Component.empty(), () -> draft = Mode.values()[(draft.ordinal() + 1) % Mode.values().length]);
        for (int i = 0; i < 2; i++) {
            int port = i;
            int top = 82 + 42 * i;
            channels[i] = button(RIGHT, top, 50, Component.empty(), () -> cycleChannel(port));
            channels[i].setTooltip(Tooltip.create(text("channel_hint")));
            sides[i] = button(RIGHT + 52, top, 53, Component.empty(), () -> cycleSide(port));
            sides[i].setTooltip(Tooltip.create(text("face_hint")));
        }
        inheritance = button(RIGHT, footer - 21, 126, Component.empty(), () -> inherit = !inherit);
        inheritance.setTooltip(Tooltip.create(text("inherit_hint")));
        apply = button(RIGHT, footer, 126, Component.empty(), () -> PacketDistributor.sendToServer(
                new Apply(menu.containerId, revision, List.copyOf(selected), route(), inheritance.active && inherit)));
        filter();
    }

    private void cycleChannel(int i) {
        var port = ports[i];
        ports[i] = new Port(Math.floorMod(port.channel() + (hasShiftDown() ? -1 : 1), GooRoute.CHANNELS + 1),
                port.side(), port.filter());
    }

    private void cycleSide(int i) {
        var port = ports[i];
        int side = port.side() == null ? 0 : port.side().ordinal() + 1;
        side = Math.floorMod(side + (hasShiftDown() ? -1 : 1), 7);
        ports[i] = new Port(port.channel(), side == 0 ? null : Direction.values()[side - 1], port.filter());
    }

    private void setFilter(int i, ResourceLocation filter) {
        var port = ports[i];
        ports[i] = new Port(port.channel(), port.side(), filter);
        picker = -1;
    }

    private GooRoute route() { return new GooRoute(draft, ports[0], ports[1]); }

    private void filter() {
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        visible = menu.rows().stream().filter(row -> !movingOnly || row.moving()).filter(row -> query.isEmpty()
                || row.block().getName().getString().toLowerCase(Locale.ROOT).contains(query)
                || BuiltInRegistries.BLOCK.getKey(row.block()).toString().contains(query)
                || row.pos().toShortString().contains(query)
                || label(row.route().mode()).getString().toLowerCase(Locale.ROOT).contains(query)).toList();
        page = Math.clamp(page, 0, pages() - 1);
    }

    private int pages() { return Math.max(1, (visible.size() + rows - 1) / rows); }

    private void select(Row row) {
        selected.clear();
        if (row == null) return;
        selected.add(row.pos());
        inherit = row.inherit();
        draft = row.route().mode();
        ports[0] = row.route().input();
        ports[1] = row.route().output();
    }

    private void selectGroup(boolean sameType) {
        if (visible.isEmpty()) return;
        if (selected.isEmpty() || menu.row(selected.iterator().next()) == null) select(visible.getFirst());
        var first = menu.row(selected.iterator().next());
        selected.clear();
        for (var row : visible) {
            if (!sameType || row.block() == first.block()) selected.add(row.pos());
        }
    }

    private boolean supports(Row row) {
        if ((draft == Mode.ACCELERATE || draft == Mode.COMBINED) && !row.canAccelerate()) return false;
        if (draft != Mode.LOGISTICS && draft != Mode.COMBINED) return true;
        if (row.faces() == 0) return false;
        for (var port : ports) {
            if (port.channel() != 0 && port.side() != null && (row.faces() & 1 << port.side().ordinal()) == 0) return false;
        }
        return true;
    }

    private void refresh() {
        if (generation != menu.updates()) {
            generation = menu.updates();
            filter();
            if (revision != menu.revision()) {
                revision = menu.revision();
                selected.removeIf(pos -> menu.row(pos) == null);
                if (selected.isEmpty()) select(visible.isEmpty() ? null : visible.getFirst());
                else {
                    var group = List.copyOf(selected);
                    select(menu.row(group.getFirst()));
                    selected.addAll(group);
                }
                picker = -1;
            }
        }
        boolean active = !selected.isEmpty();
        activity.setMessage(text(movingOnly ? "moving" : "all"));
        mode.setMessage(label(draft));
        mode.active = active;
        previous.active = page > 0;
        next.active = page + 1 < pages();
        all.active = !visible.isEmpty();
        same.active = all.active && active;
        for (int i = 0; i < 2; i++) {
            var port = ports[i];
            channels[i].setMessage(port.channel() == 0 ? text("off") : text("channel", port.channel()));
            sides[i].setMessage(port.side() == null ? text("auto") : label(port.side()));
            channels[i].active = active && route().logistics();
            sides[i].active = channels[i].active && port.channel() > 0;
        }
        var first = active ? menu.row(selected.iterator().next()) : null;
        inheritance.active = active;
        boolean compatible = true;
        for (var pos : selected) {
            var row = menu.row(pos);
            if (row.block() != first.block()) inheritance.active = false;
            if (!supports(row)) compatible = false;
        }
        inheritance.setMessage(text(inheritance.active && inherit ? "inherit_on" : "inherit_off"));
        apply.active = active && compatible && menu.status() != Status.CONFLICT && menu.status() != Status.OVERFLOW;
        apply.setMessage(compatible ? text("apply", selected.size()) : text("unsupported"));
    }

    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blitSprite(BACKGROUND, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, LEFT + 9, 10, INK, false);
        var summary = text("summary", menu.rows().size(), menu.links());
        g.drawString(font, summary, 307 - font.width(summary), 10, INK, false);
        line(g, 9, 22, 298, 1);
        line(g, 175, 27, 1, imageHeight - 36);
        g.drawString(font, label(menu.status()), RIGHT + 2, 30, menu.status() == Status.ONLINE ? 0x236428 : 0x962913, false);
        for (int i = 0; i < 2; i++) {
            int y = 69 + 42 * i;
            g.drawString(font, text(i == 0 ? "in" : "out"), RIGHT + 2, y, INK, false);
            int x = RIGHT + 108;
            slot(g, x, y + 13);
            if (ports[i].filter() != null) g.renderItem(BuiltInRegistries.ITEM.get(ports[i].filter()).getDefaultInstance(), x + 1, y + 14);
            else g.drawCenteredString(font, "+", x + 9, y + 18, 0xffdddddd);
        }
        var hint = text(draft.name().toLowerCase(Locale.ROOT) + "_hint");
        if (imageHeight >= 208) g.drawWordWrap(font, hint, RIGHT + 2, 148, 124, INK);
        g.fill(LEFT, LIST_TOP - 1, 172, LIST_TOP + rows * ROW_HEIGHT + 1, 0xff373737);
        if (visible.isEmpty()) g.drawWordWrap(font, text(menu.rows().isEmpty() ? "empty" : "none"), 17, 60, 148, 0xffffff);
        for (int i = 0; i < rows && page * rows + i < visible.size(); i++) {
            var row = visible.get(page * rows + i);
            int y = LIST_TOP + i * ROW_HEIGHT;
            boolean hover = inside(mx, my, LEFT, y, 163, ROW_HEIGHT);
            int fill = selected.contains(row.pos()) ? 0xff205e55 : hover ? 0xff545e62 : 0xff434449;
            g.fill(LEFT + 1, y, 171, y + ROW_HEIGHT - 1, fill);
            if (selected.contains(row.pos())) g.fill(LEFT + 1, y, LEFT + 3, y + ROW_HEIGHT - 1, 0xff76ffce);
            g.renderItem(row.block().asItem().getDefaultInstance(), LEFT + 5, y + 2);
            g.drawString(font, font.plainSubstrByWidth(row.block().getName().getString(), 83), 33, y + 2, 0xffffff, false);
            g.drawString(font, font.plainSubstrByWidth(row.pos().toShortString(), 100), 33, y + 12, 0xc7d5db, false);
            var modeName = label(row.route().mode());
            g.drawString(font, modeName, 167 - font.width(modeName), y + 2, row.moving() ? 0x82ff9b : 0xffdfa0, false);
            if (row.route().logistics()) {
                String ports = channel(row.route().input()) + " → " + channel(row.route().output());
                g.drawString(font, ports, 167 - font.width(ports), y + 12, 0xbbffff, false);
            }
        }
        g.drawCenteredString(font, (page + 1) + "/" + pages(), 43, imageHeight - 22, 0xffffff);
    }

    private static String channel(Port port) { return port.channel() == 0 ? "-" : Integer.toString(port.channel()); }

    private static void line(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xff888888);
        g.fill(x + 1, y + 1, x + w + 1, y + h + 1, 0xffeeeeee);
    }

    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xffffffff);
        g.fill(x, y, x + 17, y + 17, 0xff373737);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xff8b8b8b);
    }

    private boolean inside(double x, double y, int left, int top, int w, int h) {
        return x >= leftPos + left && x < leftPos + left + w && y >= topPos + top && y < topPos + top + h;
    }

    private Row hovered(double x, double y) {
        if (!inside(x, y, LEFT, LIST_TOP, 163, rows * ROW_HEIGHT)) return null;
        int index = page * rows + ((int)y - topPos - LIST_TOP) / ROW_HEIGHT;
        return index < visible.size() ? visible.get(index) : null;
    }

    private int inventoryIndex(double x, double y) {
        if (!inside(x, y, 77, 72, 162, 72)) return -1;
        int index = ((int)x - leftPos - 77) / 18 + ((int)y - topPos - 72) / 18 * 9;
        return (index + 9) % 36;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        refresh();
        super.render(g, mx, my, partialTick);
        if (picker >= 0) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0x88000000);
            g.blitSprite(BACKGROUND, leftPos + 67, topPos + 49, 182, 105);
            g.drawString(font, text("pick"), leftPos + 77, topPos + 58, INK, false);
            for (int i = 0; i < 36; i++) {
                int x = leftPos + 77 + i % 9 * 18;
                int y = topPos + 72 + i / 9 * 18;
                slot(g, x, y);
                g.renderItem(minecraft.player.getInventory().getItem((i + 9) % 36), x + 1, y + 1);
            }
            int index = inventoryIndex(mx, my);
            if (index >= 0) {
                var stack = minecraft.player.getInventory().getItem(index);
                if (!stack.isEmpty()) g.renderTooltip(font, stack, mx, my);
            }
            g.pose().popPose();
            return;
        }
        var row = hovered(mx, my);
        if (row != null && inside(mx, my, LEFT, LIST_TOP, 23, rows * ROW_HEIGHT)) {
            g.renderComponentTooltip(font, List.of(row.block().getName(), Component.literal(row.pos().toShortString()),
                    text(row.canAccelerate() ? "speed_yes" : "speed_no"), text("multi")), mx, my);
        }
        for (int i = 0; i < 2; i++) {
            if (inside(mx, my, RIGHT + 108, 82 + 42 * i, 18, 18)) {
                var item = ports[i].filter();
                var title = item == null ? text("any") : BuiltInRegistries.ITEM.get(item).getDefaultInstance().getHoverName();
                g.renderComponentTooltip(font, List.of(title, text("filter_hint")), mx, my);
            }
        }
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (picker >= 0) {
            int index = inventoryIndex(x, y);
            if (index >= 0 && button == 0) {
                var stack = minecraft.player.getInventory().getItem(index);
                if (!stack.isEmpty()) setFilter(picker, BuiltInRegistries.ITEM.getKey(stack.getItem()));
            }
            picker = -1;
            return true;
        }
        var row = hovered(x, y);
        if (row != null) {
            setFocused(null);
            if (hasControlDown() || hasShiftDown()) {
                if (selected.isEmpty()) select(row);
                else if (!selected.add(row.pos())) selected.remove(row.pos());
            } else select(row);
            return true;
        }
        for (int i = 0; i < 2; i++) {
            if (inside(x, y, RIGHT + 108, 82 + 42 * i, 18, 18) && channels[i].active) {
                if (button == 1) setFilter(i, null);
                else picker = i;
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (picker < 0 && hovered(x, y) != null) {
            page = Math.clamp(page - (int) Math.signum(vertical), 0, pages() - 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (picker >= 0 && key == GLFW.GLFW_KEY_ESCAPE) {
            picker = -1;
            return true;
        }
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            return search.keyPressed(key, scan, mods) || search.canConsumeInput();
        }
        return super.keyPressed(key, scan, mods);
    }
}
