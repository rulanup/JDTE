package com.jdte.client.screens;

import com.jdte.JDTE;
import com.jdte.client.GooNetworkOverlay;
import com.jdte.client.GooNetworkOverlay.View;
import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooRoute.Mode;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooRoute.Stock;
import com.jdte.common.blockentities.GooRoute.Ports;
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
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Slotless menu: keep inventory sidebars and recipe overlays out of the network editor. */
public final class GooControllerScreen extends Screen implements MenuAccess<GooControllerContainer> {
    private final GooControllerContainer menu;
    private int leftPos, topPos, imageWidth, imageHeight;
    private static final ResourceLocation ATLAS = JDTE.id("textures/gui/goo_console.png");
    private static final int LEFT = 9, LIST_TOP = 65;
    private static final int BASE = 0xff313233, PANEL = 0xff48494a, EDGE = 0xff171819;
    private static final int WHITE = 0xffffffff, MUTED = 0xffd1d2d4, GREEN = 0xff94ec56;
    private static final int[] ACCENTS = {0xffb1ee87, 0xffffd17c};
    private enum Skin { NORMAL, ACTIVE, HOVER, DISABLED, DARK, INSET, PEER }
    private enum Icon { PIN, ALL, EYE, CLOSE, EDIT, SEARCH, DOWN, LEFT, RIGHT, INPUT, OUTPUT, ROUTE, RANK, PLUS }
    private static final Direction[] FACES = Direction.values();
    private final Map<BlockPos, Component> deviceNames = new HashMap<>();
    private final Set<BlockPos> selected = new LinkedHashSet<>();
    private final Port[][] lines = new Port[Medium.values().length][2];
    private Medium medium = Medium.ITEM;
    private Port[] ports = lines[0];
    private final Key[] media = new Key[Medium.values().length];
    private float guiScale;
    private final Key[] modes = new Key[Mode.values().length];
    private final Key[][] channels = new Key[2][GooRoute.CHANNELS + 1];
    private final Key[] sides = new Key[2];
    private List<Row> visible = List.of();
    private EditBox search;
    private Key edit, policy, rank, ingredients;
    private Stock stock = Stock.EMPTY;
    private Distribution distribution = Distribution.ROUND_ROBIN;
    private int priority, order;
    private boolean labeling;
    private Dialog dialog;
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
        for (var pair : lines) java.util.Arrays.fill(pair, GooRoute.OFF);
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
        g.fill(x, y, x + w, y + h, color);
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h) {
        plate(g, x + 2, y + 3, w, h, 0x88000000);
        plate(g, x, y, w, h, EDGE);
        plate(g, x + 1, y + 1, w - 2, h - 2, 0xff68696b);
        plate(g, x + 1, y + 1, w - 3, h - 4, WHITE);
        plate(g, x + 3, y + 3, w - 6, h - 8, MUTED);
    }

    // Crop the middle of the strip so even narrow buttons keep a one-pixel bevel.
    private static void tile(GuiGraphics g, int x, int y, int w, int h, Skin skin) {
        int v = skin.ordinal() * 20;
        g.blit(ATLAS, x, y, w - 2, h, 0, v, w - 2, 20, 256, 256);
        g.blit(ATLAS, x + w - 2, y, 2, h, 254, v, 2, 20, 256, 256);
    }

    private static void icon(GuiGraphics g, Icon icon, int x, int y, boolean light) {
        g.blit(ATLAS, x, y, icon.ordinal() * 16, light ? 160 : 144, 16, 16, 256, 256);
    }

    private void centered(GuiGraphics g, Component message, int x, int y, int width, int color) {
        var fit = font.substrByWidth(message, width - 2);
        g.drawString(font, fit.getString(), x + (width - font.width(fit)) / 2, y, color, false);
    }

    private final class Key extends Button {
        private Icon icon;
        private boolean chosen;
        private int peers;
        private int dye = -1;

        Key(int x, int y, int w, int h, Component name, Runnable action) {
            super(GooControllerScreen.this.leftPos + x, GooControllerScreen.this.topPos + y, w, h, name,
                    button -> { action.run(); GooControllerScreen.this.dirty = true; }, DEFAULT_NARRATION);
            setTooltipDelay(Duration.ofMillis(350));
        }

        Key glyph(Icon symbol) {
            icon = symbol;
            return this;
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
            boolean hover = active && (isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard());
            Skin skin = !active ? Skin.DISABLED : hover ? Skin.HOVER : chosen ? Skin.ACTIVE
                    : peers > 0 ? Skin.PEER : Skin.NORMAL;
            tile(g, getX(), getY(), width, height, skin);
            boolean light = active && (chosen || hover);
            int ink = !active ? 0xff3b3c3e : light ? WHITE : EDGE;
            int mid = getY() + (height - 1) / 2;
            if (dye > 0) {
                plate(g, getX() + 4, getY() + 4, width - 8, height - 9, 0xff000000 | GooNetworkOverlay.dye(dye));
            } else if (icon != null && width <= 24) {
                icon(g, icon, getX() + width / 2 - 8, mid - 8, light);
            } else {
                int offset = icon == null ? 0 : 17;
                if (icon != null) icon(g, icon, getX() + 3, mid - 8, light);
                centered(g, getMessage(), getX() + offset, mid - 4, width - offset, ink);
            }
        }
    }

    private Key key(int x, int y, int w, int h, Component name, Runnable action) {
        return addRenderableWidget(new Key(x, y, w, h, name, action));
    }

    @Override protected void init() {
        var layout = GuiUpgradeLayoutConfig.getInstance();
        guiScale = Math.min(1f, Math.min(width * .84f / 382, height * .82f / 250));
        imageWidth = Math.clamp(Math.round(width * .82f / guiScale), 382, Math.max(382, layout.getGooControllerWidth()));
        imageHeight = Math.clamp(Math.round(height * .82f / guiScale), 250, Math.max(250, 96 + 25 * layout.getGooControllerRows()));
        super.init();
        dirty = true;
        dialog = null;
        leftPos = (width - imageWidth) / 2;
        topPos = (height - imageHeight) / 2;
        listWidth = (imageWidth - 28) * 46 / 100;
        right = LEFT + listWidth + 10;
        editorWidth = imageWidth - right - LEFT;
        footer = imageHeight - 28;
        rows = Math.min(layout.getGooControllerRows(), (footer - LIST_TOP - 4) / 23);
        rowHeight = Math.min(29, (footer - LIST_TOP - 4) / rows);
        String query = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + LEFT + 20, topPos + 47, listWidth - 86, 11, text("find")));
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
        previous.glyph(Icon.LEFT);
        next.glyph(Icon.RIGHT);
        edit = key(right + editorWidth - 82, 40, 20, 18, text("edit"), () -> open(DialogType.LABEL)).glyph(Icon.EDIT);
        edit.setTooltip(Tooltip.create(text("edit")));
        inheritance = key(right + editorWidth - 60, 40, 60, 18, text("inherit"), () -> inherit = !inherit);
        inheritance.setTooltip(Tooltip.create(text("inherit_hint")));
        for (var mode : Mode.values()) {
            int i = mode.ordinal();
            int x = i * (editorWidth + 2) / modes.length;
            int end = (i + 1) * (editorWidth + 2) / modes.length;
            modes[i] = key(right + x, 61, end - x - 2, 18, label(mode), () -> draft = mode);
            modes[i].setTooltip(Tooltip.create(text(mode.name().toLowerCase(Locale.ROOT) + "_hint")));
        }
        for (var type : Medium.values()) {
            int i = type.ordinal();
            int x = i * (editorWidth + 2) / media.length;
            int end = (i + 1) * (editorWidth + 2) / media.length;
            media[i] = key(right + x, 82, end - x - 2, 18, label(type), () -> switchMedium(type));
        }
        for (int port = 0; port < 2; port++) initPort(port);
        ingredients = key(right + 23, portTop(0) + 4, editorWidth - 113, 17, text("ingredients"), () -> open(DialogType.STOCK));
        ingredients.setTooltip(Tooltip.create(text("stock_hint")));
        int split = editorWidth * 55 / 100;
        policy = key(right, footer - 23, split, 19, Component.empty(), () -> open(DialogType.POLICY)).glyph(Icon.ROUTE);
        rank = key(right + split + 2, footer - 23, editorWidth - split - 2, 19, text("rank"),
                () -> open(DialogType.RANK)).glyph(Icon.RANK);
        reset = key(right, footer, 46, 19, text("reset"), this::restore);
        apply = key(right + 50, footer, editorWidth - 50, 19, Component.empty(), this::submit);
        apply.chosen = true;
        filter();
        refresh();
    }

    private Key viewKey(int index, String name, View view) {
        var button = key(imageWidth - 104 + index * 24, 7, 22, 21, text(name), () -> {
            GooNetworkOverlay.show(menu, view, selected, medium);
            if (view != View.OFF) onClose();
        });
        button.glyph(switch (view) {
            case SELECTED -> Icon.PIN;
            case ALL -> Icon.ALL;
            case NETWORK -> Icon.EYE;
            case OFF -> Icon.CLOSE;
        });
        button.setTooltip(Tooltip.create(text(name + "_hint")));
        return button;
    }

    private int portTop(int port) { return 103 + port * 46 + (imageHeight - 250) * (port + 1) / 3; }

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
            var button = key(right + 5 + x, top + 24, end - x - 2, 17,
                    Component.literal(i == 0 ? "×" : Integer.toString(i)), () -> setChannel(port, channel));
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
        if (i == 0 && filter != null) stock = Stock.EMPTY;
    }

    private void switchMedium(Medium type) {
        medium = type;
        ports = lines[type.ordinal()];
        dirty = true;
    }

    private Ports pair(Medium type) {
        var line = lines[type.ordinal()];
        return new Ports(line[0], line[1]);
    }

    private GooRoute route() {
        return new GooRoute(draft, lines[0][0], lines[0][1], distribution, priority, order,
                pair(Medium.ENERGY), pair(Medium.FLUID), pair(Medium.CHEMICAL), stock);
    }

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
                || row.label().code().contains(query)
                || row.label().alias().toLowerCase(Locale.ROOT).contains(query)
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
        stock = original.stock();
        distribution = original.distribution();
        priority = original.priority();
        order = original.order();
        for (var type : Medium.values()) {
            lines[type.ordinal()][0] = original.input(type);
            lines[type.ordinal()][1] = original.output(type);
        }
        if (row != null && medium.faces(row.faces()) == 0) {
            for (var type : Medium.values()) {
                if (type.faces(row.faces()) == 0) continue;
                switchMedium(type);
                break;
            }
        }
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

    private int peerLine(Row row, int port) {
        if (!row.route().logistics()) return 0;
        return (port == 0 ? row.route().output(medium) : row.route().input(medium)).channel();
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
                var proposal = route();
                boolean applied = pending && !labeling && selected.stream().allMatch(pos ->
                        menu.row(pos) != null && menu.row(pos).route().equals(proposal));
                pending = false;
                revision = menu.revision();
                GooNetworkOverlay.refresh(menu);
                selected.removeIf(pos -> menu.row(pos) == null);
                if (selected.isEmpty()) select(visible.isEmpty() ? null : visible.getFirst());
                else if (!labeling) restore();
                labeling = false;
                dialog = null;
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
        int available = 15;
        var proposed = route();
        boolean changed = false;
        for (var pos : selected) {
            var row = menu.row(pos);
            canBoost &= row.canAccelerate();
            canRoute &= row.faces() != 0;
            singleType &= row.block() == first.block();
            faces &= medium.faces(row.faces());
            for (var type : Medium.values()) {
                int mask = type.faces(row.faces());
                if (mask == 0) available &= ~(1 << type.ordinal());
                if (proposed.logistics() && (!proposed.input(type).supported(mask) || !proposed.output(type).supported(mask))) {
                    canRoute = false;
                }
            }
            changed |= !row.route().equals(proposed);
        }
        availableFaces = faces;
        for (var type : Medium.values()) {
            var tab = media[type.ordinal()];
            tab.chosen = type == medium;
            tab.active = !pending;
            tab.setTooltip(Tooltip.create((available & (1 << type.ordinal())) == 0 ? text("missing", label(type)) : text("medium_hint", label(type))));
        }
        boolean portAvailable = active && (available & (1 << medium.ordinal())) != 0;
        ingredients.visible = medium == Medium.ITEM;
        ingredients.active = active && portAvailable;
        ingredients.chosen = !stock.ingredients().isEmpty();
        edit.active = active && menu.status() != Status.CONFLICT && menu.status() != Status.OVERFLOW;
        policy.active = rank.active = canRoute;
        policy.setMessage(label(distribution));
        policy.setTooltip(Tooltip.create(text("distribution", label(distribution))));
        rank.setTooltip(Tooltip.create(text("ranks", order, priority)));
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
                channels[i][j].active = portAvailable || active && j == 0;
                channels[i][j].chosen = (enabled ? port.channel() : 0) == j;
            }
            sides[i].active = portAvailable && enabled;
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

        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        frame(g, 0, 0, imageWidth, imageHeight);
        g.blit(ATLAS, 7, 5, 0, 184, 24, 24, 256, 256);
        plate(g, 3, 33, imageWidth - 6, 1, 0xff8e8f91);
        plate(g, 3, 34, imageWidth - 6, 1, WHITE);
        tile(g, LEFT, 40, listWidth - 46, 20, Skin.INSET);
        icon(g, Icon.SEARCH, LEFT + 2, 42, true);
        if (search.isFocused()) g.renderOutline(LEFT, 40, listWidth - 46, 20, WHITE);
        plate(g, LEFT - 1, LIST_TOP - 2, listWidth + 2, footer - LIST_TOP - 1, EDGE);
        plate(g, LEFT, LIST_TOP - 1, listWidth, footer - LIST_TOP - 3, BASE);
        for (int i = 0; i < 2; i++) {
            int y = portTop(i);
            plate(g, right, y, editorWidth, 44, EDGE);
            plate(g, right + 1, y + 1, editorWidth - 2, 42, PANEL);
            icon(g, i == 0 ? Icon.INPUT : Icon.OUTPUT, right + 4, y + 4, true);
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
        g.drawString(font, title, 36, 7, EDGE, false);
        int status = menu.status() == Status.ONLINE ? 0xff205a12 : 0xff932416;
        plate(g, 36, 21, 5, 5, status);
        g.drawString(font, label(menu.status()), 45, 19, status, false);
        int end = imageWidth - 111;
        g.drawString(font, text("peak"), end - font.width(text("peak")), 7, BASE, false);
        g.drawString(font, rate(), end - font.width(rate()), 19, EDGE, false);
        var summary = text("summary", menu.rows().size(), menu.links());
        int start = Math.max(36 + font.width(title), 45 + font.width(label(menu.status()))) + 5;
        if (font.width(summary) > end - 62 - start) summary = Component.literal(menu.rows().size() + " / " + menu.links());
        if (font.width(summary) <= end - 62 - start) centered(g, summary, start, 13, end - 62 - start, BASE);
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
        centered(g, Component.literal((page + 1) + "/" + pages()), LEFT + 14, footer + 6, 39, BASE);
        var first = primary();
        String name = first == null ? text("mode_none").getString() : selected.size() == 1
                ? first.label().code() + "  " + displayName(first) : text("chosen", selected.size()).getString();
        g.drawString(font, shorten(name, editorWidth - 85), right, 45, EDGE, false);
        if (imageHeight >= 295) {
            centered(g, text("ranks", order, priority), right, footer - 36, editorWidth, BASE);
        }
        for (int i = 0; i < 2; i++) {
            int y = portTop(i);
            int x = right + editorWidth - 24;
            if (i != 0 || medium != Medium.ITEM) {
                g.drawString(font, text(i == 0 ? "in" : "out"), right + 22, y + 8, ACCENTS[i], false);
            }
            if (medium != Medium.ITEM) continue;
            boolean hover = sides[i].active && inside(mx, my, x, y + 3, 19, 19);
            tile(g, x, y + 3, 19, 19, hover ? Skin.HOVER : Skin.INSET);
            if (ports[i].filter() == null) icon(g, Icon.PLUS, x + 2, y + 4, sides[i].active);
            else g.renderItem(BuiltInRegistries.ITEM.get(ports[i].filter()).getDefaultInstance(), x + 2, y + 5);
        }
    }

    private String displayName(Row row) {
        return row.label().alias().isEmpty() ? deviceName(row).getString() : row.label().alias();
    }

    private String shorten(String name, int width) {
        return font.width(name) <= width ? name : font.plainSubstrByWidth(name, width - font.width("…")) + "…";
    }

    private void drawRow(GuiGraphics g, Row row, int y, boolean hover) {
        boolean chosen = selected.contains(row.pos());
        boolean peer = peerPort >= 0 && peerLine(row, peerPort) == peerChannel;
        int end = LEFT + listWidth;
        tile(g, LEFT, y, listWidth, rowHeight - 1, hover ? Skin.HOVER : chosen ? Skin.ACTIVE : peer ? Skin.PEER : Skin.DARK);
        int mid = y + rowHeight / 2 - 1;
        g.renderItem(row.block().asItem().getDefaultInstance(), LEFT + 5, mid - 8);
        if (row.label().color() > 0) {
            plate(g, LEFT + 15, mid + 1, 9, 9, EDGE);
            plate(g, LEFT + 16, mid + 2, 7, 7, 0xff000000 | GooNetworkOverlay.dye(row.label().color()));
        }
        if (row.moving()) {
            plate(g, LEFT + 3, mid - 9, 6, 6, EDGE);
            plate(g, LEFT + 4, mid - 8, 4, 4, GREEN);
        }
        String code = row.label().code();
        int start = LEFT + 30 + font.width(code);
        int ink = peer && !chosen && !hover ? EDGE : WHITE;
        int secondary = chosen || hover ? WHITE : peer ? BASE : MUTED;
        g.drawString(font, code, LEFT + 26, mid - 9, ink, false);
        g.drawString(font, shorten(displayName(row), end - start - 5), start, mid - 9, ink, false);
        var mode = label(row.route().mode());
        g.drawString(font, mode, LEFT + 26, mid + 1, secondary, false);
        var pos = row.pos();
        String coords = pos.getX() + " " + pos.getY() + " " + pos.getZ();
        int last = end - 5;
        if (row.route().logistics()) {
            String ports = channel(row.route().input(medium)) + " → " + channel(row.route().output(medium));
            last -= font.width(ports);
            g.drawString(font, ports, last, mid + 1, ink, false);
        }
        start = LEFT + 34 + font.width(mode);
        if (start + font.width(coords) < last - 3) g.drawString(font, coords, start, mid + 1, secondary, false);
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
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0x99000000);
        plate(g, x - 8, y - 25, 214, 120, EDGE);
        plate(g, x - 7, y - 24, 212, 118, PANEL);
        g.drawString(font, text("pick"), x, y - 16, ACCENTS[picker], false);
        g.drawString(font, "×", x + 189, y - 16, WHITE, false);
        int index = inventoryIndex(mx, my);
        for (int i = 0; i < 36; i++) {
            int sx = x + i % 9 * 22, sy = y + i / 9 * 22;
            int slot = (i + 9) % 36;
            plate(g, sx, sy, 20, 20, index == slot ? ACCENTS[picker] : i < 27 ? BASE : 0xff666769);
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
            int ink = !active ? 0xff8b8c8e : side == ports[facePicker].side() ? ACCENTS[facePicker] : WHITE;
            centered(g, side == null ? text("auto") : label(side), x, y + 5 + 18 * i, 63, ink);
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        g.pose().scale(guiScale, guiScale, 1);
        g.pose().translate(-width / 2f, -height / 2f, 0);
        drawConsole(g, (int) localX(mx), (int) localY(my), partialTick);
        g.pose().popPose();
    }

    private double localX(double x) { return (x - width / 2.0) / guiScale + width / 2.0; }
    private double localY(double y) { return (y - height / 2.0) / guiScale + height / 2.0; }

    private void drawConsole(GuiGraphics g, int mx, int my, float partialTick) {
        refresh();
        boolean popup = picker >= 0 || facePicker >= 0 || dialog != null;
        super.render(g, popup ? -1 : mx, popup ? -1 : my, partialTick);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        renderLabels(g, mx, my);
        g.pose().popPose();
        if (popup) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            if (picker >= 0) drawInventory(g, mx, my);
            else if (dialog != null) dialog.render(g, mx, my, partialTick);
            else drawFaces(g, mx, my);
            g.pose().popPose();
            return;
        }
        var row = hovered(mx, my);
        if (row != null && inside(mx, my, LEFT, LIST_TOP, 26, rows * rowHeight)) {
            var original = Component.literal(row.label().code() + "  ").append(deviceName(row));
            g.renderComponentTooltip(font, List.of(original, Component.literal(row.pos().toShortString()),
                    text(row.canAccelerate() ? "speed_yes" : "speed_no"), text("multi")), mx, my);
        }
        if (inside(mx, my, 36, 0, imageWidth - 210, 34)) g.renderTooltip(font, text("summary", menu.rows().size(), menu.links()), mx, my);
        if (inside(mx, my, imageWidth - 174, 0, 66, 34)) g.renderTooltip(font, text("rate_hint", menu.peak()), mx, my);
        for (int i = 0; i < 2; i++) {
            if ((i != 0 || medium != Medium.ITEM) && inside(mx, my, right, portTop(i), editorWidth - 88, 22)) g.renderTooltip(font, text("channel_hint"), mx, my);
            if (medium == Medium.ITEM && inside(mx, my, right + editorWidth - 24, portTop(i) + 3, 19, 19)) {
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
        x = localX(x);
        y = localY(y);
        refresh();
        if (dialog != null && picker < 0) {
            dialog.mouseClicked(x, y, button);
            return true;
        }
        dirty = true;
        if (picker >= 0) {
            int index = inventoryIndex(x, y);
            if (index >= 0 && button == 0) {
                var stack = minecraft.player.getInventory().getItem(index);
                if (!stack.isEmpty()) {
                    var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (dialog != null) dialog.ingredient(id);
                    else setFilter(picker, id);
                }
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
        if (pending) return true;
        var row = hovered(x, y);
        if (row != null && button == 1 && menu.status() != Status.CONFLICT && menu.status() != Status.OVERFLOW) {
            select(row);
            open(DialogType.LABEL);
            return true;
        }
        if (row != null && button == 0) {
            choose(row);
            return true;
        }
        for (int i = 0; i < 2; i++) {
            if (medium == Medium.ITEM && inside(x, y, right + editorWidth - 24, portTop(i) + 3, 19, 19) && sides[i].active) {
                setFocused(null);
                if (button == 1) setFilter(i, null);
                else picker = i;
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        x = localX(x);
        y = localY(y);
        if (dialog != null || picker >= 0 || facePicker >= 0) return true;
        if (inside(x, y, LEFT, LIST_TOP, listWidth, footer - LIST_TOP)) {
            dirty = true;
            page = Math.clamp(page - (int) Math.signum(vertical), 0, pages() - 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        refresh();
        if (dialog != null && picker < 0) {
            dialog.keyPressed(key, scan, mods);
            return true;
        }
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

    @Override public boolean charTyped(char c, int modifiers) {
        return dialog == null ? super.charTyped(c, modifiers) : dialog.charTyped(c, modifiers);
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        x = localX(x);
        y = localY(y);
        return dialog == null ? super.mouseReleased(x, y, button) : dialog.mouseReleased(x, y, button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        x = localX(x);
        y = localY(y);
        dx /= guiScale;
        dy /= guiScale;
        return dialog == null ? super.mouseDragged(x, y, button, dx, dy) : dialog.mouseDragged(x, y, button, dx, dy);
    }

    private enum DialogType { LABEL, POLICY, RANK, STOCK }

    private void open(DialogType type) {
        setFocused(null);
        dialog = new Dialog(type);
        dialog.init(minecraft, width, height);
    }

    // A nested screen keeps focus and keyboard navigation inside the editor without closing the menu.
    private final class Dialog extends Screen {
        private final DialogType type;
        private final int x = imageWidth / 2 - 111;
        private final int y;
        private final int dialogHeight;
        private EditBox alias, priorityBox, orderBox, sets;
        private final EditBox[] counts = new EditBox[Stock.LIMIT];
        private final ResourceLocation[] items = new ResourceLocation[Stock.LIMIT];
        private final Key[] choices = new Key[Stock.LIMIT];
        private int ingredientSlot;
        private int color;
        private Key save;
        private final Key[] swatches = new Key[17];

        Dialog(DialogType type) {
            super(text(switch (type) {
                case STOCK -> "stock_title";
                case LABEL -> "edit";
                case POLICY -> "policy";
                case RANK -> "rank_title";
            }));
            this.type = type;
            dialogHeight = type == DialogType.STOCK ? 202 : type == DialogType.POLICY ? 178 : 144;
            y = (imageHeight - dialogHeight) / 2;
        }

        private Key button(int dx, int dy, int width, Component name, Runnable action) {
            return addRenderableWidget(new Key(x + dx, y + dy, width, 19, name, action));
        }

        private EditBox field(int dx, int dy, int width, Component name) {
            var field = addRenderableWidget(new EditBox(font, leftPos + x + dx, topPos + y + dy, width, 18, name));
            field.setTextColor(WHITE);
            return field;
        }

        @Override protected void init() {
            button(194, 6, 21, Component.translatable("gui.cancel"), this::onClose).glyph(Icon.CLOSE);
            if (type == DialogType.POLICY) {
                for (var value : Distribution.values()) {
                    var option = button(10, 30 + 23 * value.ordinal(), 202, label(value), () -> {
                        distribution = value;
                        onClose();
                    });
                    option.chosen = distribution == value;
                    option.setTooltipDelay(Duration.ofMillis(450));
                    option.setTooltip(Tooltip.create(text(value.name().toLowerCase(Locale.ROOT) + "_hint")));
                }
                return;
            }
            if (type == DialogType.STOCK) {
                initStock();
                return;
            }
            button(10, 115, 98, Component.translatable("gui.cancel"), this::onClose);
            save = button(114, 115, 98, Component.translatable("gui.done"), this::confirm);
            save.chosen = true;
            if (type == DialogType.LABEL) {
                var first = primary();
                if (selected.size() == 1) {
                    alias = field(10, 30, 178, text("name"));
                    alias.setMaxLength(GooControllerBE.NAME_LENGTH);
                    alias.setValue(first.label().alias());
                    alias.setHint(Component.literal(shorten(deviceName(first).getString(), 164)));
                    setInitialFocus(alias);
                    button(192, 30, 20, text("clear_name"), () -> alias.setValue(""))
                            .glyph(Icon.CLOSE).setTooltip(Tooltip.create(text("clear_name")));
                }
                for (int i = 0; i < swatches.length; i++) {
                    int index = i;
                    var name = i == 0 ? text("default_color") : Component.translatable("color.minecraft."
                            + DyeColor.byId(i - 1).getName());
                    var key = button(12 + i % 9 * 22, 69 + i / 9 * 21, 20, name, () -> setColor(index));
                    key.setTooltip(Tooltip.create(name));
                    key.dye = i;
                    if (i == 0) key.glyph(Icon.CLOSE);
                    swatches[i] = key;
                }
                setColor(selected.size() == 1 ? first.label().color() : -1);
            } else {
                orderBox = number(30, order, false);
                priorityBox = number(68, priority, true);
                priorityBox.setResponder(value -> save.active = !value.equals("-"));
                setInitialFocus(orderBox);
            }
        }

        private void initStock() {
            button(10, 174, 98, Component.translatable("gui.cancel"), this::onClose);
            save = button(114, 174, 98, Component.translatable("gui.done"), this::confirm);
            save.chosen = true;
            int k = 0;
            for (var item : stock.ingredients().keySet()) items[k++] = item;
            for (int i = 0; i < Stock.LIMIT; i++) {
                int slot = i;
                int top = 29 + 24 * i;
                choices[i] = button(10, top, 108, text("choose"), () -> {
                    ingredientSlot = slot;
                    picker = 0;
                    setFocused(null);
                });
                counts[i] = field(121, top, 66, text("quantity"));
                counts[i].setMaxLength(10);
                counts[i].setFilter(s -> s.matches("[0-9]{0,10}"));
                counts[i].setValue(items[i] == null ? "1" : stock.ingredients().get(items[i]).toString());
                counts[i].setResponder(s -> validateStock());
                button(191, top, 21, text("clear"), () -> {
                    ingredientSlot = slot;
                    ingredient(null);
                }).glyph(Icon.CLOSE);
            }
            sets = number(127, stock.sets(), false);
            sets.setResponder(s -> validateStock());
            validateStock();
        }

        private void ingredient(ResourceLocation id) {
            items[ingredientSlot] = id;
            validateStock();
        }

        private Stock plan() {
            var recipe = new java.util.LinkedHashMap<ResourceLocation, Integer>();
            for (int i = 0; i < items.length; i++) {
                if (items[i] == null) continue;
                String count = counts[i].getValue();
                if (count.isEmpty() || Long.parseLong(count) > Integer.MAX_VALUE
                        || recipe.put(items[i], Integer.parseInt(count)) != null) return null;
            }
            if (recipe.isEmpty()) return Stock.EMPTY;
            if (sets.getValue().isEmpty()) return null;
            return new Stock(recipe, Integer.parseInt(sets.getValue()));
        }

        private void validateStock() {
            for (int i = 0; i < items.length; i++) {
                var name = items[i] == null ? text("choose") : BuiltInRegistries.ITEM.get(items[i]).getDefaultInstance().getHoverName();
                choices[i].setMessage(Component.literal(shorten(name.getString(), 99)));
                choices[i].setTooltip(Tooltip.create(name));
                counts[i].active = items[i] != null;
            }
            var recipe = plan();
            save.active = recipe != null && recipe.valid();
        }

        private void setColor(int index) {
            color = index;
            for (var swatch : swatches) swatch.chosen = swatch.dye == index;
            save.active = index >= 0;
        }

        private EditBox number(int dy, int value, boolean signed) {
            var field = field(144, dy, 68, text(signed ? "priority_value" : "order_value"));
            field.setMaxLength(signed ? 5 : 4);
            field.setFilter(s -> s.isEmpty() || signed && s.equals("-")
                    || s.matches(signed ? "-?[0-9]{1,4}" : "[0-9]{1,4}"));
            field.setValue(Integer.toString(value));
            field.setHighlightPos(0);
            return field;
        }

        private void confirm() {
            if (save == null || !save.active) return;
            if (type == DialogType.STOCK) {
                stock = plan();
                if (!stock.ingredients().isEmpty()) setFilter(0, null);
            } else if (type == DialogType.LABEL) {
                labeling = pending = true;
                sentAt = menu.snapshots();
                PacketDistributor.sendToServer(new Apply(menu.containerId, revision, List.copyOf(selected),
                        null, false, alias == null ? null : alias.getValue(), color));
            } else {
                order = orderBox.getValue().isEmpty() ? 0 : Integer.parseInt(orderBox.getValue());
                priority = priorityBox.getValue().isEmpty() ? 0 : Integer.parseInt(priorityBox.getValue());
            }
            onClose();
        }

        @Override public void onClose() {
            dialog = null;
            dirty = true;
        }

        @Override public boolean keyPressed(int key, int scan, int mods) {
            if (key == GLFW.GLFW_KEY_ENTER && getFocused() instanceof EditBox) {
                confirm();
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }

        @Override public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
            g.fill(0, 0, width, height, 0x9f000000);
            int left = leftPos + x, top = topPos + y;
            frame(g, left, top, 222, dialogHeight);
            g.drawString(font, title, left + 10, top + 11, EDGE, false);
            if (type == DialogType.LABEL) {
                if (alias == null) g.drawString(font, text("bulk", selected.size()), left + 10, top + 34, BASE, false);
                g.drawString(font, text("color"), left + 11, top + 55, BASE, false);
                if (color >= 0) {
                    var colorName = swatches[color].getMessage();
                    g.drawString(font, colorName, left + 210 - font.width(colorName), top + 55, BASE, false);
                }
            } else if (type == DialogType.STOCK) {
                g.drawString(font, text("sets"), left + 10, top + 132, EDGE, false);
                g.drawString(font, text(save.active ? "plan" : "invalid_plan"), left + 10, top + 155, save.active ? BASE : 0xff982115, false);
            } else if (type == DialogType.RANK) {
                g.drawString(font, text("order_value"), left + 10, top + 34, EDGE, false);
                g.drawString(font, text("order_hint"), left + 10, top + 53, BASE, false);
                g.drawString(font, text("priority_value"), left + 10, top + 72, EDGE, false);
                g.drawString(font, text("priority_value_hint"), left + 10, top + 91, BASE, false);
            }
        }
    }
}
