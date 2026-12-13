package com.jdte.client.screens;

import com.jdte.JDTE;
import com.jdte.client.GooNetworkOverlay;
import com.jdte.client.GooNetworkOverlay.View;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooRoute.Mode;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.network.data.GooNetworkPayload.Apply;
import com.jdte.common.utils.GuiUpgradeLayoutConfig;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Slotless menu: keep inventory sidebars and recipe overlays out of the network editor. */
public final class GooControllerScreen extends Screen implements MenuAccess<GooControllerContainer> {
    private final GooControllerContainer menu;
    private int leftPos, topPos, imageWidth, imageHeight;
    private static final ResourceLocation BANNER = JDTE.id("textures/gui/goo_console.png");
    private static final int LEFT = 9, LIST_TOP = 65;
    private static final int BASE = 0xff0b1220, PANEL = 0xff131f32, EDGE = 0xff31435b;
    private static final int WHITE = 0xffedf6ff, MUTED = 0xff9bb1cc, MINT = 0xff64f1cc, LILAC = 0xffbba2ff;
    private static final int[] ACCENTS = {MINT, LILAC};
    private static final Direction[] FACES = Direction.values();
    private final Map<BlockPos, Component> deviceNames = new HashMap<>();
    private final Set<BlockPos> selected = new LinkedHashSet<>();
    private final Port[] ports = {GooRoute.OFF, GooRoute.OFF};
    private final Key[] modes = new Key[Mode.values().length];
    private final Key[][] channels = new Key[2][GooRoute.CHANNELS + 1];
    private final Key[] sides = new Key[2];
    private List<Row> visible = List.of();
    private EditBox search;
    private Key locate, highlight, network, hide;
    private Key same, all, apply, reset, previous, next, activity, inheritance, clear;
    private Mode draft = Mode.MONITOR;
    private int generation = -1, revision = -1;
    private int page, rows, rowHeight, right, listWidth, editorWidth, footer;
    private int picker = -1, facePicker = -1;
    private boolean movingOnly, inherit, pending;
    private int confirmedTicks, sentAt;
    private boolean dirty = true;
    private Status lastStatus;
    private int availableFaces;
    private int peerPort = -1;
    private int peerChannel;
    private BlockPos anchor;
    private long displayedPeak = -1;
    private String rate = "";

    public GooControllerScreen(GooControllerContainer menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override public GooControllerContainer getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void onClose() {
        minecraft.player.closeContainer();
        super.onClose();
    }

    @Override public void removed() {
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("jdte.screen.goo." + key, args);
    }

    private static Component label(Enum<?> value) { return text(value.name().toLowerCase(Locale.ROOT)); }

    private static void plate(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private void centered(GuiGraphics g, Component message, int x, int y, int width, int color) {
        var fit = font.substrByWidth(message, width - 2);
        g.drawString(font, fit.getString(), x + (width - font.width(fit)) / 2, y, color, false);
    }

    private final class Key extends Button {
        private int accent;
        private boolean chosen;
        private int peers;

        Key(int x, int y, int w, int h, Component name, int accent, Runnable action) {
            super(GooControllerScreen.this.leftPos + x, GooControllerScreen.this.topPos + y, w, h, name,
                    button -> { action.run(); GooControllerScreen.this.dirty = true; }, DEFAULT_NARRATION);
            this.accent = accent;
            setTooltipDelay(Duration.ofMillis(400));
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            boolean hover = active && (isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard());
            int bg = chosen ? accent : 0xff22324a;
            if (hover) bg = chosen ? 0xffcbfff3 : 0xff374f6a;
            if (!active) bg = 0xff19263a;
            plate(g, getX(), getY(), width, height, bg);
            int ink = !active ? 0xff7388a5 : chosen ? BASE : hover ? WHITE : 0xffc9d9eb;
            centered(g, getMessage(), getX(), getY() + (height - 8) / 2, width, ink);
            if (peers > 0 && !chosen) {
                int center = getX() + width / 2;
                g.fill(center - 3, getY() + height - 2, center + 3, getY() + height - 1, accent);
            }
        }
    }

    private Key key(int x, int y, int w, int h, Component name, Runnable action) {
        return addRenderableWidget(new Key(x, y, w, h, name, MINT, action));
    }

    @Override protected void init() {
        var layout = GuiUpgradeLayoutConfig.getInstance();
        imageWidth = Math.clamp(width - 16, 316, layout.getGooControllerWidth());
        imageHeight = Math.clamp(height - 10, 226, Math.max(226, 96 + 25 * layout.getGooControllerRows()));
        super.init();
        leftPos = (width - imageWidth) / 2;
        topPos = (height - imageHeight) / 2;
        listWidth = (imageWidth - 28) * 46 / 100;
        right = LEFT + listWidth + 10;
        editorWidth = imageWidth - right - LEFT;
        footer = imageHeight - 28;
        rows = Math.min(layout.getGooControllerRows(), (footer - LIST_TOP - 4) / 23);
        rowHeight = Math.min(29, (footer - LIST_TOP - 4) / rows);
        String query = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + LEFT + 17, topPos + 47, listWidth - 80, 11, text("find")));
        search.setBordered(false);
        search.setTextColor(WHITE);
        search.setHint(text("find"));
        search.setValue(query);
        search.setResponder(value -> { page = 0; filter(); });
        clear = key(LEFT + listWidth - 62, 43, 14, 14, Component.literal("×"), () -> search.setValue(""));
        clear.setTooltip(Tooltip.create(text("clear")));
        activity = key(LEFT + listWidth - 43, 41, 43, 18, text("all"), () -> {
            movingOnly = !movingOnly;
            page = 0;
            filter();
        });
        locate = viewKey(0, "locate", View.SELECTED);
        highlight = viewKey(1, "highlight", View.ALL);
        network = viewKey(2, "network", View.NETWORK);
        hide = viewKey(3, "hide", View.OFF);
        previous = key(LEFT, footer, 14, 19, Component.literal("<"), () -> page--);
        next = key(LEFT + 53, footer, 14, 19, Component.literal(">"), () -> page++);
        int group = (listWidth - 73) / 2;
        same = key(LEFT + 71, footer, group, 19, text("same"), () -> selectGroup(true));
        same.setTooltip(Tooltip.create(text("same_hint")));
        all = key(LEFT + 73 + group, footer, group, 19, text("select"), () -> selectGroup(false));
        all.setTooltip(Tooltip.create(text("select_hint")));
        inheritance = key(right + editorWidth - 65, 41, 65, 18, text("inherit"), () -> inherit = !inherit);
        inheritance.setTooltip(Tooltip.create(text("inherit_hint")));
        for (var mode : Mode.values()) {
            int i = mode.ordinal();
            int x = i * (editorWidth + 2) / modes.length;
            int end = (i + 1) * (editorWidth + 2) / modes.length;
            modes[i] = key(right + x, 64, end - x - 2, 19, label(mode), () -> draft = mode);
            modes[i].setTooltip(Tooltip.create(text(mode.name().toLowerCase(Locale.ROOT) + "_hint")));
        }
        for (int port = 0; port < 2; port++) initPort(port);
        reset = key(right, footer, 46, 19, text("reset"), this::restore);
        apply = key(right + 50, footer, editorWidth - 50, 19, Component.empty(), this::submit);
        apply.chosen = true;
        filter();
        refresh();
    }

    private Key viewKey(int index, String name, View view) {
        var button = key(imageWidth - 104 + index * 24, 7, 22, 21, text(name), () -> {
            GooNetworkOverlay.show(menu, view, selected);
            if (view != View.OFF) onClose();
        });
        button.setTooltip(Tooltip.create(text(name + "_hint")));
        return button;
    }

    private int portTop(int port) { return 89 + port * 53 + (imageHeight - 226) * (port + 1) / 3; }

    private void initPort(int port) {
        int top = portTop(port);
        sides[port] = key(right + editorWidth - 86, top + 4, 57, 17, Component.empty(), () -> {
            facePicker = port;
            setFocused(null);
        });
        sides[port].setTooltip(Tooltip.create(text("face_hint")));
        for (int i = 0; i < channels[port].length; i++) {
            int channel = i;
            int x = i * (editorWidth - 8) / channels[port].length;
            int end = (i + 1) * (editorWidth - 8) / channels[port].length;
            var button = key(right + 5 + x, top + 25, end - x - 2, 17,
                    Component.literal(i == 0 ? "×" : Integer.toString(i)), () -> setChannel(port, channel));
            button.accent = i == 0 ? MUTED : ACCENTS[port];
            button.setTooltipDelay(Duration.ofMillis(650));
            channels[port][i] = button;
        }
    }

    private void setChannel(int i, int channel) {
        var port = ports[i];
        if (channel > 0 && !route().logistics()) draft = draft == Mode.ACCELERATE ? Mode.COMBINED : Mode.LOGISTICS;
        ports[i] = new Port(channel, port.side(), port.filter());
    }

    private void setFilter(int i, ResourceLocation filter) {
        var port = ports[i];
        ports[i] = new Port(port.channel(), port.side(), filter);
    }

    private GooRoute route() { return new GooRoute(draft, ports[0], ports[1]); }

    private Component deviceName(Row row) {
        return deviceNames.computeIfAbsent(row.pos(), pos -> {
            var level = minecraft.level;
            if (level != null && level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof Nameable named
                    && level.getBlockState(pos).is(row.block())) {
                return named.getDisplayName();
            }
            // Some block translations need variant arguments supplied by the block item.
            var icon = row.block().asItem().getDefaultInstance();
            return icon.isEmpty() ? row.block().getName() : icon.getHoverName();
        });
    }

    private void filter() {
        dirty = true;
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        visible = menu.rows().stream().filter(row -> !movingOnly || row.moving()).filter(row -> query.isEmpty()
                || deviceName(row).getString().toLowerCase(Locale.ROOT).contains(query)
                || BuiltInRegistries.BLOCK.getKey(row.block()).toString().contains(query)
                || row.pos().toShortString().contains(query)
                || label(row.route().mode()).getString().toLowerCase(Locale.ROOT).contains(query)).toList();
        page = Math.clamp(page, 0, pages() - 1);
    }

    private int pages() { return Math.max(1, (visible.size() + rows - 1) / rows); }
    private Row primary() { return selected.isEmpty() ? null : menu.row(selected.iterator().next()); }

    private void restore() {
        var row = primary();
        inherit = row != null && row.inherit();
        var original = row == null ? GooRoute.DEFAULT : row.route();
        draft = original.mode();
        ports[0] = original.input();
        ports[1] = original.output();
        confirmedTicks = 0;
    }

    private void select(Row row) {
        selected.clear();
        anchor = row == null ? null : row.pos();
        if (row != null) selected.add(row.pos());
        restore();
    }

    private void selectGroup(boolean sameType) {
        if (visible.isEmpty()) return;
        if (primary() == null) select(visible.getFirst());
        var first = primary();
        selected.clear();
        for (var row : visible) {
            if (!sameType || row.block() == first.block()) selected.add(row.pos());
        }
        confirmedTicks = 0;
    }

    private void submit() {
        if (!apply.active || pending) return;
        pending = true;
        dirty = true;
        sentAt = menu.snapshots();
        PacketDistributor.sendToServer(new Apply(menu.containerId, revision, List.copyOf(selected), route(), inheritance.active && inherit));
    }

    @Override public void tick() {
        super.tick();
        if (!minecraft.player.isAlive() || minecraft.player.isRemoved()) minecraft.player.closeContainer();
        if (confirmedTicks > 0 && --confirmedTicks == 0) dirty = true;
    }

    private static int peerLine(Row row, int port) {
        if (!row.route().logistics()) return 0;
        return (port == 0 ? row.route().output() : row.route().input()).channel();
    }

    private void updatePeers() {
        for (int i = 0; i < 2; i++) {
            for (var key : channels[i]) key.peers = 0;
            for (var row : menu.rows()) {
                int line = peerLine(row, i);
                if (line > 0 && !selected.contains(row.pos())) channels[i][line].peers++;
            }
            for (int j = 1; j < channels[i].length; j++) {
                var key = channels[i][j];
                key.setTooltip(Tooltip.create(text(i == 0 ? "sources" : "targets", j, key.peers)));
            }
        }
    }

    private void refresh() {
        if (generation != menu.updates()) {
            generation = menu.updates();
            if (revision != menu.revision()) deviceNames.clear();
            filter();
            if (revision != menu.revision() || pending && sentAt != menu.snapshots()) {
                boolean applied = pending && selected.stream().allMatch(pos -> menu.row(pos) != null && menu.row(pos).route().equals(route()));
                pending = false;
                revision = menu.revision();
                GooNetworkOverlay.refresh(menu);
                selected.removeIf(pos -> menu.row(pos) == null);
                if (selected.isEmpty()) select(visible.isEmpty() ? null : visible.getFirst());
                else restore();
                if (applied) confirmedTicks = 25;
                picker = facePicker = -1;
            }
        }
        if (!dirty && lastStatus == menu.status()) return;
        dirty = false;
        lastStatus = menu.status();
        updatePeers();
        clear.visible = !search.getValue().isEmpty();
        activity.chosen = movingOnly;
        activity.setMessage(text(movingOnly ? "moving" : "all"));
        previous.active = page > 0;
        next.active = page + 1 < pages();
        var first = primary();
        boolean active = first != null && !pending;
        var view = GooNetworkOverlay.view(menu);
        locate.active = active;
        highlight.active = network.active = !menu.rows().isEmpty() && !pending;
        locate.chosen = view == View.SELECTED;
        highlight.chosen = view == View.ALL;
        network.chosen = view == View.NETWORK;
        all.active = !pending && !visible.isEmpty();
        same.active = all.active && active;
        boolean canBoost = active, canRoute = active, singleType = active;
        int faces = 63;
        var proposed = route();
        boolean changed = false;
        for (var pos : selected) {
            var row = menu.row(pos);
            canBoost &= row.canAccelerate();
            canRoute &= row.faces() != 0;
            singleType &= row.block() == first.block();
            faces &= row.faces();
            changed |= !row.route().equals(proposed);
        }
        availableFaces = faces;
        inheritance.active = singleType;
        inheritance.chosen = singleType && inherit;
        changed |= singleType && inherit != first.inherit();
        modes[0].active = active;
        modes[1].active = canRoute;
        modes[2].active = canBoost;
        modes[3].active = canBoost && canRoute;
        for (int i = 0; i < modes.length; i++) modes[i].chosen = draft.ordinal() == i;
        boolean compatible = modes[draft.ordinal()].active;
        for (int i = 0; i < 2; i++) {
            var port = ports[i];
            boolean enabled = proposed.logistics() && port.channel() > 0;
            for (int j = 0; j < channels[i].length; j++) {
                channels[i][j].active = canRoute;
                channels[i][j].chosen = (enabled ? port.channel() : 0) == j;
            }
            sides[i].active = canRoute && enabled;
            sides[i].setMessage((port.side() == null ? text("auto") : label(port.side())).copy().append(" ▾"));
            if (enabled && port.side() != null && (faces & (1 << port.side().ordinal())) == 0) compatible = false;
        }
        if (changed) confirmedTicks = 0;
        reset.active = active && changed;
        apply.active = active && changed && compatible && menu.status() != Status.CONFLICT && menu.status() != Status.OVERFLOW;
        if (pending) apply.setMessage(text("pending"));
        else if (confirmedTicks > 0) apply.setMessage(text("sent"));
        else if (active && !compatible) apply.setMessage(text("unsupported"));
        else apply.setMessage(text("apply", selected.size()));
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        plate(g, -2, -2, imageWidth + 4, imageHeight + 5, 0x99030812);
        plate(g, -1, -1, imageWidth + 2, imageHeight + 2, EDGE);
        plate(g, 0, 0, imageWidth, imageHeight, BASE);
        g.blit(BANNER, 0, 0, 0, 0, imageWidth, 34, 504, 34);
        g.fill(0, 34, imageWidth, 35, EDGE);
        g.fill(right - 6, 41, right - 5, imageHeight - 9, 0xff203049);
        plate(g, LEFT, 41, listWidth - 46, 18, search.isFocused() ? MINT : EDGE);
        plate(g, LEFT + 1, 42, listWidth - 48, 16, PANEL);
        plate(g, LEFT + 5, 46, 6, 6, MUTED);
        plate(g, LEFT + 6, 47, 4, 4, PANEL);
        g.fill(LEFT + 10, 51, LEFT + 12, 53, MUTED);
        for (int i = 0; i < 2; i++) {
            int y = portTop(i);
            plate(g, right, y, editorWidth, 47, PANEL);
            g.fill(right, y + 5, right + 2, y + 20, ACCENTS[i]);
        }
        g.pose().popPose();
    }

    private String rate() {
        if (displayedPeak != menu.peak()) {
            displayedPeak = menu.peak();
            double amount = displayedPeak;
            int unit = 0;
            while (amount >= 1000 && unit < 3) {
                amount /= 1000;
                unit++;
            }
            String digits = amount == Math.floor(amount) ? Long.toString((long) amount) : String.format(Locale.ROOT, "%.2f", amount);
            rate = digits + new String[]{"", "k", "M", "G"}[unit] + "/t";
        }
        return rate;
    }

    private void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 36, 7, WHITE, false);
        int status = menu.status() == Status.ONLINE ? MINT : 0xffffb36d;
        plate(g, 36, 21, 5, 5, status);
        g.drawString(font, label(menu.status()), 45, 19, status, false);
        int end = imageWidth - 112;
        g.drawString(font, text("peak"), end - font.width(text("peak")), 7, MUTED, false);
        g.drawString(font, rate(), end - font.width(rate()), 19, MINT, false);
        var summary = text("summary", menu.rows().size(), menu.links());
        if (font.width(summary) > end - 78 - Math.max(36 + font.width(title), 45 + font.width(label(menu.status())))) {
            summary = Component.literal(menu.rows().size() + " / " + menu.links());
        }
        if (end - 73 - font.width(summary) > 42 + font.width(title)) {
            g.drawString(font, summary, end - 73 - font.width(summary), 13, WHITE, false);
        }
        g.fill(end - 64, 8, end - 63, 26, EDGE);
        peerPort = -1;
        for (int i = 0; i < 2; i++) {
            for (int j = 1; j < channels[i].length; j++) {
                if (channels[i][j].isHovered()) {
                    peerPort = i;
                    peerChannel = j;
                }
            }
        }
        if (visible.isEmpty()) {
            g.drawWordWrap(font, text(menu.rows().isEmpty() ? "empty" : "none"), LEFT + 7, LIST_TOP + 12, listWidth - 14, MUTED);
        }
        for (int i = 0; i < rows && page * rows + i < visible.size(); i++) {
            int y = LIST_TOP + i * rowHeight;
            drawRow(g, visible.get(page * rows + i), y, inside(mx, my, LEFT, y, listWidth, rowHeight));
        }
        centered(g, Component.literal((page + 1) + "/" + pages()), LEFT + 14, footer + 6, 39, MUTED);
        var first = primary();
        var name = first == null ? text("mode_none") : selected.size() == 1 ? deviceName(first) : text("chosen", selected.size());
        if (first != null) g.renderItem(first.block().asItem().getDefaultInstance(), right, 42);
        g.drawString(font, font.substrByWidth(name, editorWidth - 88).getString(), right + 20, 46, WHITE, false);
        if (imageHeight >= 267) {
            var hint = text(draft.name().toLowerCase(Locale.ROOT) + "_hint");
            centered(g, hint, right, 86 + (imageHeight - 226) / 6, editorWidth, MUTED);
        }
        for (int i = 0; i < 2; i++) {
            int y = portTop(i);
            int x = right + editorWidth - 24;
            g.drawString(font, text(i == 0 ? "in" : "out"), right + 8, y + 9, ACCENTS[i], false);
            boolean hover = sides[i].active && inside(mx, my, x, y + 3, 19, 19);
            plate(g, x, y + 3, 19, 19, hover ? ACCENTS[i] : EDGE);
            plate(g, x + 1, y + 4, 17, 17, BASE);
            if (ports[i].filter() == null) centered(g, Component.literal("+"), x, y + 9, 19, sides[i].active ? WHITE : MUTED);
            else g.renderItem(BuiltInRegistries.ITEM.get(ports[i].filter()).getDefaultInstance(), x + 2, y + 5);
        }
    }

    private void drawRow(GuiGraphics g, Row row, int y, boolean hover) {
        boolean chosen = selected.contains(row.pos());
        int end = LEFT + listWidth;
        int background = chosen ? (hover ? 0xff21555c : 0xff163e49) : hover ? 0xff233650 : PANEL;
        plate(g, LEFT, y, listWidth, rowHeight - 2, background);
        if (chosen) g.fill(LEFT, y + 1, LEFT + 2, y + rowHeight - 3, MINT);
        else if (peerPort >= 0 && peerLine(row, peerPort) == peerChannel) {
            g.fill(end - 2, y + 1, end, y + rowHeight - 3, ACCENTS[peerPort]);
        }
        int mid = y + rowHeight / 2 - 1;
        plate(g, LEFT + 5, mid - 9, 18, 18, 0xff0c1929);
        g.renderItem(row.block().asItem().getDefaultInstance(), LEFT + 6, mid - 8);
        if (row.moving()) {
            int pulse = (int) (minecraft.level.getGameTime() % 10);
            plate(g, LEFT + 17, mid + 3, 7, 7, pulse < 5 ? 0xff24867a : 0xff195460);
            plate(g, LEFT + 19, mid + 5, 3, 3, MINT);
        }
        var modeName = label(row.route().mode());
        int nameWidth = listWidth - 36 - font.width(modeName);
        String name = deviceName(row).getString();
        if (font.width(name) > nameWidth) name = font.plainSubstrByWidth(name, nameWidth - 6) + "…";
        g.drawString(font, name, LEFT + 27, mid - 9, WHITE, false);
        g.drawString(font, modeName, end - 5 - font.width(modeName), mid - 9, row.route().accelerates() ? LILAC : MUTED, false);
        var pos = row.pos();
        String coords = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        g.drawString(font, font.plainSubstrByWidth(coords, listWidth - 61), LEFT + 27, mid + 1, MUTED, false);
        if (row.route().logistics()) {
            g.drawString(font, channel(row.route().input()), end - 28, mid + 1, MINT, false);
            g.drawString(font, "→", end - 20, mid + 1, MUTED, false);
            g.drawString(font, channel(row.route().output()), end - 10, mid + 1, LILAC, false);
        }
    }

    private static String channel(Port port) { return port.channel() == 0 ? "-" : Integer.toString(port.channel()); }

    private boolean inside(double x, double y, int left, int top, int w, int h) {
        return x >= leftPos + left && x < leftPos + left + w && y >= topPos + top && y < topPos + top + h;
    }

    private Row hovered(double x, double y) {
        if (!inside(x, y, LEFT, LIST_TOP, listWidth, rows * rowHeight)) return null;
        int index = page * rows + ((int)y - topPos - LIST_TOP) / rowHeight;
        return index < visible.size() ? visible.get(index) : null;
    }

    private int inventoryIndex(double x, double y) {
        int left = imageWidth / 2 - 99, top = imageHeight / 2 - 34;
        if (!inside(x, y, left, top, 198, 88)) return -1;
        int index = ((int)x - leftPos - left) / 22 + ((int)y - topPos - top) / 22 * 9;
        return (index + 9) % 36;
    }

    private void drawInventory(GuiGraphics g, int mx, int my) {
        int x = leftPos + imageWidth / 2 - 99, y = topPos + imageHeight / 2 - 34;
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xc0070d17);
        plate(g, x - 8, y - 25, 214, 120, EDGE);
        plate(g, x - 7, y - 24, 212, 118, PANEL);
        g.drawString(font, text("pick"), x, y - 16, ACCENTS[picker], false);
        g.drawString(font, "×", x + 189, y - 16, WHITE, false);
        int index = inventoryIndex(mx, my);
        for (int i = 0; i < 36; i++) {
            int sx = x + i % 9 * 22, sy = y + i / 9 * 22;
            int slot = (i + 9) % 36;
            plate(g, sx, sy, 20, 20, index == slot ? ACCENTS[picker] : i < 27 ? BASE : 0xff25384f);
            g.renderItem(minecraft.player.getInventory().getItem(slot), sx + 2, sy + 2);
        }
        if (index >= 0) {
            var stack = minecraft.player.getInventory().getItem(index);
            if (!stack.isEmpty()) g.renderTooltip(font, stack, mx, my);
        }
    }

    private int faceIndex(double x, double y) {
        if (!inside(x, y, right + editorWidth - 90, 61, 63, 126)) return -1;
        return ((int)y - topPos - 61) / 18;
    }

    private boolean allowed(int index) {
        return index == 0 || (availableFaces & (1 << (index - 1))) != 0;
    }

    private void drawFaces(GuiGraphics g, int mx, int my) {
        int x = leftPos + right + editorWidth - 90, y = topPos + 61;
        plate(g, x - 2, y - 2, 67, 130, EDGE);
        plate(g, x - 1, y - 1, 65, 128, BASE);
        for (int i = 0; i <= FACES.length; i++) {
            var side = i == 0 ? null : FACES[i - 1];
            boolean active = allowed(i);
            if (active && i == faceIndex(mx, my)) plate(g, x, y + 18 * i, 63, 18, EDGE);
            int ink = !active ? 0xff59677e : side == ports[facePicker].side() ? ACCENTS[facePicker] : WHITE;
            centered(g, side == null ? text("auto") : label(side), x, y + 5 + 18 * i, 63, ink);
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        refresh();
        boolean popup = picker >= 0 || facePicker >= 0;
        super.render(g, popup ? -1 : mx, popup ? -1 : my, partialTick);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        renderLabels(g, mx, my);
        g.pose().popPose();
        if (popup) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            if (picker >= 0) drawInventory(g, mx, my);
            else drawFaces(g, mx, my);
            g.pose().popPose();
            return;
        }
        var row = hovered(mx, my);
        if (row != null && inside(mx, my, LEFT, LIST_TOP, 24, rows * rowHeight)) {
            g.renderComponentTooltip(font, List.of(deviceName(row), Component.literal(row.pos().toShortString()),
                    text(row.canAccelerate() ? "speed_yes" : "speed_no"), text("multi")), mx, my);
        }
        if (inside(mx, my, 36, 0, imageWidth - 210, 34)) g.renderTooltip(font, text("summary", menu.rows().size(), menu.links()), mx, my);
        if (inside(mx, my, imageWidth - 174, 0, 66, 34)) g.renderTooltip(font, text("rate_hint", menu.peak()), mx, my);
        for (int i = 0; i < 2; i++) {
            if (inside(mx, my, right, portTop(i), editorWidth - 88, 22)) g.renderTooltip(font, text("channel_hint"), mx, my);
            if (inside(mx, my, right + editorWidth - 24, portTop(i) + 3, 19, 19)) {
                var item = ports[i].filter();
                var name = item == null ? text("any") : BuiltInRegistries.ITEM.get(item).getDefaultInstance().getHoverName();
                g.renderComponentTooltip(font, List.of(name, text("filter_hint")), mx, my);
            }
        }
    }

    private void choose(Row row) {
        setFocused(null);
        int start = anchor == null ? -1 : visible.indexOf(menu.row(anchor));
        if (hasShiftDown() && start >= 0) {
            int end = visible.indexOf(row);
            if (!hasControlDown()) selected.clear();
            for (int i = Math.min(start, end); i <= Math.max(start, end); i++) selected.add(visible.get(i).pos());
        } else if (hasControlDown() && !selected.isEmpty()) {
            if (!selected.add(row.pos())) selected.remove(row.pos());
            anchor = row.pos();
            if (selected.isEmpty()) restore();
        } else select(row);
        confirmedTicks = 0;
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        dirty = true;
        if (picker >= 0) {
            int index = inventoryIndex(x, y);
            if (index >= 0 && button == 0) {
                var stack = minecraft.player.getInventory().getItem(index);
                if (!stack.isEmpty()) setFilter(picker, BuiltInRegistries.ITEM.getKey(stack.getItem()));
            }
            picker = -1;
            return true;
        }
        if (facePicker >= 0) {
            int index = faceIndex(x, y);
            if (index >= 0 && allowed(index) && button == 0) {
                var port = ports[facePicker];
                ports[facePicker] = new Port(port.channel(), index == 0 ? null : FACES[index - 1], port.filter());
            }
            facePicker = -1;
            return true;
        }
        refresh();
        if (pending) return true;
        dirty = true;
        var row = hovered(x, y);
        if (row != null && button == 0) {
            choose(row);
            return true;
        }
        for (int i = 0; i < 2; i++) {
            if (inside(x, y, right + editorWidth - 24, portTop(i) + 3, 19, 19) && sides[i].active) {
                setFocused(null);
                if (button == 1) setFilter(i, null);
                else picker = i;
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (picker >= 0 || facePicker >= 0) return true;
        if (inside(x, y, LEFT, LIST_TOP, listWidth, footer - LIST_TOP)) {
            dirty = true;
            page = Math.clamp(page - (int) Math.signum(vertical), 0, pages() - 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (picker >= 0 || facePicker >= 0) {
            if (key == GLFW.GLFW_KEY_ESCAPE) picker = facePicker = -1;
            return true;
        }
        dirty = true;
        if (hasControlDown() && key == GLFW.GLFW_KEY_F) {
            setFocused(search);
            search.setHighlightPos(0);
            return true;
        }
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                setFocused(null);
                if (key == GLFW.GLFW_KEY_ENTER && !visible.isEmpty()) select(visible.getFirst());
                return true;
            }
            return search.keyPressed(key, scan, mods) || search.canConsumeInput();
        }
        if (!pending && hasControlDown() && key == GLFW.GLFW_KEY_A) {
            selectGroup(false);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER && apply.active) {
            submit();
            return true;
        }
        if (minecraft.options.keyInventory.isActiveAndMatches(com.mojang.blaze3d.platform.InputConstants.getKey(key, scan))) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
