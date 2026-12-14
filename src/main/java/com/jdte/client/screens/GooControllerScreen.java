package com.jdte.client.screens;

import com.jdte.JDTE;
import com.jdte.client.GooNetworkOverlay;
import com.jdte.client.screens.GooGraph.Point;
import com.jdte.client.GooNetworkOverlay.View;
import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.blockentities.GooControllerBE.Status;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
import com.jdte.common.blockentities.GooProfile.Material;
import com.jdte.common.blockentities.GooFilter;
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
import net.neoforged.fml.ModList;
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
    enum Skin { NORMAL, ACTIVE, HOVER, DISABLED, DARK, INSET, PEER }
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
    private Overview overview;
    private boolean inspected;
    private final Map<BlockPos,Material> products = new HashMap<>();
    private final Map<Material,String> materialNames = new HashMap<>();

    private String materialName(Material sample) {
        return materialNames.computeIfAbsent(sample, key -> switch (key.medium()) {
            case ITEM -> BuiltInRegistries.ITEM.get(key.id()).getDescription().getString();
            case FLUID -> BuiltInRegistries.FLUID.get(key.id()).getFluidType().getDescription().getString();
            case CHEMICAL -> Component.translatableWithFallback(key.id().toLanguageKey("chemical"),key.id().getPath()).getString();
            case ENERGY -> "FE";
        });
    }

    public BlockPos peek() {
        return overview != null && hasAltDown() ? overview.peek : null;
    }
    private GooPlanner.Index index;
    GooPlanner.Index recipeIndex() {
        if (index==null || index.generation!=GooPlanScreen.generation() || index.manager!=minecraft.level.getRecipeManager()) index=new GooPlanner.Index(minecraft.level);
        return index;
    }
    void arrangePlan(List<Row> chosen) {
        if (overview!=null) {
            overview.update();
            overview.activeChannel=0;
            overview.allMedia=true;
            overview.selectBlueprint(chosen);
        }
    }

    private Overview resume;
    private BlockPos copiedNode;
    private GooRoute copiedRoute;
    private List<GooWire> copiedLinks = List.of();

    private void openFilter(GooFilter rules, java.util.function.Consumer<GooFilter> save, Overview editor) {
        resume = editor;
        minecraft.setScreen(new GooFilterScreen(this, rules, save, editor));
    }
    private Key overviewKey, signalKey;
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

    static Component text(String key, Object... args) {
        return Component.translatable("jdte.screen.goo." + key, args);
    }

    static Component label(Enum<?> value) { return text(value.name().toLowerCase(Locale.ROOT)); }

    private static void plate(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h) {
        plate(g, x + 2, y + 3, w, h, 0x88000000);
        plate(g, x, y, w, h, EDGE);
        plate(g, x + 1, y + 1, w - 2, h - 2, 0xff68696b);
        plate(g, x + 1, y + 1, w - 3, h - 4, WHITE);
        plate(g, x + 3, y + 3, w - 6, h - 8, MUTED);
    }

    // Crop the middle of the strip so even narrow buttons keep a one-pixel bevel.
    static void tile(GuiGraphics g, int x, int y, int w, int h, Skin skin) {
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
        private int swatch;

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
            if (swatch != 0) {
                plate(g, getX() + 4, mid - 3, 6, 6, EDGE);
                plate(g, getX() + 5, mid - 2, 4, 4, swatch);
            }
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
        overview = resume;
        resume = null;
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
        int overviewX = Math.min(150, imageWidth - 259);
        overviewKey = key(overviewX, 7, Math.min(100, imageWidth - overviewX - 201), 21, text("overview"), () -> {
            setFocused(null);
            overview = new Overview();
            overview.init(minecraft, width, height);
        });
        overviewKey.setTooltip(Tooltip.create(text("overview_hint")));
        signalKey = key(imageWidth - 199, 7, 22, 21, Component.empty(), () -> {
            int nextMode = (menu.signal().ordinal() + 1) % com.jdte.common.blockentities.GooControllerBE.Signal.values().length;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, nextMode);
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
        if (overview != null) overview.init(minecraft, width, height);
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
        ports[i] = new Port(channel, port.side(), port.filter(), port.rules());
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
        boolean pinyin = !query.isEmpty() && ModList.get().isLoaded("jecharacters");
        // A factory often has hundreds of identical names. Match each label once per query.
        Map<String, Boolean> matches = new HashMap<>();
        java.util.function.Predicate<String> contains = name -> !name.isEmpty() && matches.computeIfAbsent(name, key -> {
            String lower = key.toLowerCase(Locale.ROOT);
            return lower.contains(query) || pinyin && me.towdium.jecharacters.utils.Match.contains(lower, query);
        });
        visible = menu.rows().stream().filter(row -> !movingOnly || row.moving()).filter(row -> query.isEmpty()
                || row.label().code().contains(query)
                || contains.test(row.label().alias())
                || contains.test(deviceName(row).getString())
                || BuiltInRegistries.BLOCK.getKey(row.block()).toString().contains(query)
                || row.pos().toShortString().contains(query)
                || contains.test(label(row.route().mode()).getString())).toList();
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
            products.keySet().removeIf(pos -> menu.row(pos) == null);
            for (var row : menu.rows()) {
                if (!row.profile().samples().isEmpty()) products.put(row.pos(),row.profile().samples().getFirst());
            }
            if (!inspected && menu.inspect() != null && menu.row(menu.inspect()) != null) {
                inspected = true;
                overview = new Overview();
                overview.init(minecraft,width,height);
                overview.centerOn(menu.inspect());
            }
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
        overviewKey.active = !pending;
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
        g.drawString(font, shorten(title.getString(), overviewKey.getX() - leftPos - 40), 36, 7, EDGE, false);
        int status = menu.status() == Status.ONLINE ? 0xff205a12 : 0xff932416;
        plate(g, 36, 21, 5, 5, status);
        g.drawString(font, label(menu.status()), 45, 19, status, false);
        int end = imageWidth - 111;
        g.drawString(font, text("peak"), end - font.width(text("peak")), 7, BASE, false);
        g.drawString(font, rate(), end - font.width(rate()), 19, EDGE, false);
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
        if (!row.label().alias().isEmpty()) return row.label().alias();
        var product = products.get(row.pos());
        return deviceName(row).getString() + (product == null ? "" : " · " + materialName(product));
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
        if (overview != null && overview.preview == null && overview.section == Overview.Page.SPACE && hasAltDown()) {
            var row = overview.node((int)localX(mx)-leftPos,(int)localY(my)-topPos);
            if (row != null && overview.editing.isEmpty()) {
                overview.peek = row.pos();
                g.fill(0,0,width,height,0x36000000);
                g.drawCenteredString(font,row.label().code()+" "+displayName(row)+" · "+row.pos().toShortString(),width/2,20,WHITE);
                return;
            }
        }
        if (overview != null) overview.peek = null;
        super.renderBackground(g, mx, my, partialTick);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f, 0);
        g.pose().scale(guiScale, guiScale, 1);
        g.pose().translate(-width / 2f, -height / 2f, 0);
        drawConsole(g, (int) localX(mx), (int) localY(my), partialTick);
        g.pose().popPose();
    }

    /** Resolve live screen-space targets without changing the editor or its selection. */
    public net.minecraft.client.renderer.Rect2i lessonTarget(int step, BlockPos source, BlockPos destination) {
        int x, y;
        if (step <= 2) {
            if (step > 0 && overview == null) return null;
            var button = step == 0 ? overviewKey : overview.rail[step == 1 ? 1 : 0];
            x = button.getX()+button.getWidth()/2;
            y = button.getY()+button.getHeight()/2;
        } else {
            if (overview == null || overview.waiting >= 0 || overview.activeChannel != 0) return null;
            var a = overview.nodes.get(source);
            var b = overview.nodes.get(destination);
            if (a == null || b == null) return null;
            int dx = step == 3 ? a.x()+48 : step == 4 ? b.x() : (a.x()+b.x())/2;
            int dy = step == 3 ? a.y()+10 : step == 4 ? b.y()
                    : b.x()-a.x() < 122 ? Math.min(a.y(),b.y())-26 : (a.y()+b.y())/2+10;
            if (step==5) {
                var wire=menu.wires().stream().filter(w -> w.from().equals(source) && w.to().equals(destination)
                        && w.medium()==Medium.ITEM).findFirst().orElse(null);
                if (wire==null) return null;
                var badge=overview.path(wire).badge();
                dx=badge.x; dy=badge.y;
            }
            x = leftPos+overview.cx()+Math.round(dx*overview.zoom);
            y = topPos+overview.cy()+Math.round(dy*overview.zoom);
        }
        return new net.minecraft.client.renderer.Rect2i(Math.round((x-width/2f)*guiScale+width/2f)-4,
                Math.round((y-height/2f)*guiScale+height/2f)-4,8,8);
    }

    private double localX(double x) { return (x - width / 2.0) / guiScale + width / 2.0; }
    private double localY(double y) { return (y - height / 2.0) / guiScale + height / 2.0; }

    private void drawConsole(GuiGraphics g, int mx, int my, float partialTick) {
        refresh();
        if (overview != null) {
            overview.render(g, mx, my, partialTick);
            return;
        }
        boolean popup = picker >= 0 || facePicker >= 0 || dialog != null;
        super.render(g, popup ? -1 : mx, popup ? -1 : my, partialTick);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        renderLabels(g, mx, my);
        g.renderItem(net.minecraft.world.item.Items.REDSTONE.getDefaultInstance(), imageWidth - 196, 9);
        plate(g, imageWidth - 195, 24, 14, 2, switch (menu.signal()) {
            case HIGH -> 0xffff4444;
            case LOW -> 0xff651c19;
            case IGNORE -> GREEN;
            case STOP -> EDGE;
        });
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
        if (signalKey.isHovered()) g.renderTooltip(font, text("signal", label(menu.signal())), mx, my);
        var row = hovered(mx, my);
        if (row != null && inside(mx, my, LEFT, LIST_TOP, 26, rows * rowHeight)) {
            var original = Component.literal(row.label().code() + "  ").append(deviceName(row));
            g.renderComponentTooltip(font, List.of(original, Component.literal(row.pos().toShortString()),
                    text(row.canAccelerate() ? "speed_yes" : "speed_no"), text("multi")), mx, my);
        }
        if (inside(mx, my, 36, 0, overviewKey.getX() - leftPos - 36, 34)) g.renderTooltip(font, text("summary", menu.rows().size(), menu.links()), mx, my);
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
        if (overview != null) return overview.mouseClicked(x, y, button);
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
                ports[facePicker] = new Port(port.channel(), index == 0 ? null : FACES[index - 1], port.filter(), port.rules());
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
                else {
                    int index = i;
                    openFilter(ports[i].rules(), rules -> {
                        ports[index] = ports[index].withRules(rules);
                        if (index == 0 && !rules.empty()) stock = Stock.EMPTY;
                        dirty = true;
                    }, null);
                }
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        x = localX(x);
        y = localY(y);
        if (overview != null) return overview.mouseScrolled(x, y, horizontal, vertical);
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
        if (overview != null) return overview.keyPressed(key, scan, mods);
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
        if (overview != null || picker >= 0) return true;
        return dialog == null ? super.charTyped(c, modifiers) : dialog.charTyped(c, modifiers);
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        x = localX(x);
        y = localY(y);
        if (overview != null) return overview.mouseReleased(x, y, button);
        return dialog == null ? super.mouseReleased(x, y, button) : dialog.mouseReleased(x, y, button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        x = localX(x);
        y = localY(y);
        dx /= guiScale;
        dy /= guiScale;
        if (overview != null) return overview.mouseDragged(x, y, button, dx, dy);
        return dialog == null ? super.mouseDragged(x, y, button, dx, dy) : dialog.mouseDragged(x, y, button, dx, dy);
    }

    final class Overview extends Screen {
        private enum Page { SPACE, LINES, ISSUES }
        private enum Drag { MOVE, PAN, BOX, SEND, RECEIVE }
        private final Key[] tabs = new Key[3];
        private final Key[] types = new Key[4];
        private final int bottom = imageHeight - 32;
        private final int capacity = (bottom - 41) / 31;
        private final int panel = (imageWidth - 88) / 2;
        private Page section = Page.SPACE;
        private BlockPos peek, preview, lastNode;
        private Material draggingMaterial;
        private boolean allMedia = true;

        private record Fold(String name,BlockPos anchor,Set<BlockPos> members) {}
        private final Map<BlockPos,Fold> folds=new HashMap<>();
        private Key blueprints;
        void fold(String name,Set<BlockPos> selection) {
            if (selection.size()<2 || selection.stream().anyMatch(p->menu.row(p)==null || folds.containsKey(p))) return;
            var anchor=selection.stream().min(java.util.Comparator.comparingInt(p->menu.row(p).label().number())).orElseThrow();
            var fold=new Fold(name,anchor,selection);
            for (var pos:selection) folds.put(pos,fold);
            group.clear();
            selectedWires.clear();
            paths.clear();
            centerOn(anchor);
            group.clear();
            update();
        }
        private void expand(Fold fold) {
            for (var pos:fold.members) folds.remove(pos);
            group.clear();
            group.addAll(fold.members);
            paths.clear();
            update();
        }
        void selectBlueprint(List<Row> rows) {
            update();
            group.clear();
            rows.forEach(row->group.add(row.pos()));
            selectedWires.clear();
            arrange();
        }
        private BlockPos representative(BlockPos pos) {
            var fold=folds.get(pos);
            return fold==null?pos:fold.anchor;
        }
        private void library() {
            if (waiting<0 && drag==null && editing.isEmpty()) minecraft.pushGuiLayer(
                    new GooBlueprintScreen(menu,this,group));
        }
        private boolean visibleWire(GooWire wire) {
            if (!folds.isEmpty() && representative(wire.from()).equals(representative(wire.to()))) return false;
            return activeChannel == 0 && (allMedia || wire.medium() == type);
        }

        private void materialIcon(GuiGraphics g, Material sample, int x, int y) {
            if (sample.medium() == Medium.ITEM) {
                g.renderItem(BuiltInRegistries.ITEM.get(sample.id()).getDefaultInstance(),x,y);
                return;
            }
            if (sample.medium() == Medium.ENERGY) {
                g.renderItem(net.minecraft.world.item.Items.REDSTONE.getDefaultInstance(),x,y);
                return;
            }
            ResourceLocation texture = null;
            int tint = -1;
            if (sample.medium() == Medium.FLUID) {
                var fluid = BuiltInRegistries.FLUID.get(sample.id());
                var ext = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(fluid);
                texture = ext.getStillTexture();
                tint = ext.getTintColor();
            } else if (ModList.get().isLoaded("mekanism")) {
                var material = com.jdte.common.integrations.MekanismGooIntegration.icon(sample.id());
                texture = material.texture();
                tint = material.tint();
            }
            if (texture == null) return;
            var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(texture);
            g.blit(x,y,0,16,16,sprite,((tint>>16)&255)/255f,((tint>>8)&255)/255f,(tint&255)/255f,1);
        }

        private Material sampleAt(Row row, int offset) {
            if (offset < -48 || offset >= 48) return null;
            int index = (offset+48)/16;
            var samples = row.profile().samples();
            if (index < samples.size()) return samples.get(index);
            if (index == samples.size() && row.profile().allowed(Medium.ENERGY,row.faces(),true)!=0)
                return new Material(Medium.ENERGY,JDTE.id("energy"),63);
            return null;
        }

        private boolean compatible(Row row, boolean output) {
            return row.profile().allowed(type,row.faces(),output)!=0;
        }

        private Direction automatic(Row row, boolean output) {
            int sides = row.profile().allowed(type,row.faces(),output);
            if (output && draggingMaterial != null && origin.equals(row.pos())) sides &= draggingMaterial.sides();
            return Integer.bitCount(sides)==1 ? FACES[Integer.numberOfTrailingZeros(sides)] : null;
        }

        private GooFilter draggedFilter() {
            if (draggingMaterial==null || type==Medium.ENERGY) return GooFilter.EMPTY;
            return type==Medium.ITEM ? GooFilter.exact(List.of(draggingMaterial.id())) : GooFilter.resource(draggingMaterial.id());
        }

        private List<Material> choices() {
            return menu.row(editing.getFirst().from()).profile().samples().stream()
                    .filter(sample -> sample.medium()==type).toList();
        }
        private long lastClick;
        private float yaw = -32;

        private void centerOn(BlockPos pos) {
            var p = nodes.get(pos);
            if (p == null) return;
            group.clear();
            group.add(pos);
            zoom = 1;
            panX = -p.x;
            panY = -p.y;
        }

        private String sides(Row row, Medium medium, boolean out) {
            int mask = row.profile().allowed(medium,row.faces(),out);
            if (mask == 0) return "—";
            if (medium.faces(row.profile().known()) == 0) return text("unknown_side").getString();
            var names = new java.util.StringJoiner(" ");
            for (var side : FACES) if ((mask & 1 << side.ordinal()) != 0)
                names.add(label(side).getString());
            return names.toString();
        }

        private void drawPreview(GuiGraphics g, Row row) {
            int x=leftPos+imageWidth/2, y=topPos+imageHeight/2;
            plate(g,leftPos,topPos,imageWidth,imageHeight,0xc0091118);
            frame(g,x-155,y-85,310,170);
            g.drawString(font,shorten(row.label().code()+" "+displayName(row),288),x-145,y-75,EDGE,false);
            g.drawString(font,row.pos().toShortString(),x-145,y-60,EDGE,false);
            var level=minecraft.level;
            var pose=g.pose();
            g.flush();
            pose.pushPose();
            pose.translate(x-95,y+6,120);
            pose.scale(24,-24,24);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(30));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            pose.translate(-.5,-.5,-.5);
            for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
                var pos=row.pos().offset(dx,0,dz);
                boolean center=dx==0 && dz==0;
                var state=level.hasChunkAt(pos) ? level.getBlockState(pos) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
                if (center && !state.is(row.block())) state=row.block().defaultBlockState();
                if (state.getRenderShape()!=net.minecraft.world.level.block.RenderShape.MODEL) continue;
                pose.pushPose();
                pose.translate(dx,center?.5:0,dz);
                minecraft.getBlockRenderer().renderSingleBlock(state,pose,g.bufferSource(),
                        net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            g.flush();
            pose.popPose();
            for (var m : Medium.values()) {
                int yy=y-52+m.ordinal()*27;
                g.drawString(font,label(m),x-28,yy,EDGE,false);
                g.drawString(font,shorten("→ "+sides(row,m,false),145),x+4,yy,0xff195778,false);
                g.drawString(font,shorten("← "+sides(row,m,true),145),x+4,yy+11,0xff853919,false);
            }
            centered(g,text("preview_keys"),x-150,y+64,300,EDGE);
        }
        private Key back, forward, center, settings, removeNodes, recoverNodes, copy, paste;
        private int scroll, snapshot = -1;
        private GooProductionLines production;
        private Medium type = medium;
        private final Set<BlockPos> group = new LinkedHashSet<>();
        private final Map<BlockPos, Point> nodes = new HashMap<>();
        private GooGraph graph;
        private boolean spatial;
        private int focus;
        private Set<BlockPos> focused = Set.of();
        private Set<BlockPos> focusSeed = Set.of();
        private final Map<BlockPos,Point> pinned = new HashMap<>();
        private record Pair(BlockPos from,BlockPos to) {}
        private final Map<Pair,Integer> parallels=new HashMap<>();
        private final Map<GooWire,GooGraph.Path> paths = new java.util.IdentityHashMap<>();
        private GooGraph.Obstacles obstacles;
        private final Map<BlockPos,Point> manual = new HashMap<>();

        private void refreshFocus() {
            focusSeed = Set.copyOf(group);
            if (group.isEmpty() || focus == 0) focused = Set.of();
            else if (focus == 3) focused = focusSeed;
            else focused = graph.walk(group,focus==2);
        }

        private boolean related(GooWire wire) {
            if (focused.isEmpty()) return group.isEmpty() || group.contains(wire.from()) || group.contains(wire.to());
            return focus==3 ? focused.contains(wire.from()) || focused.contains(wire.to())
                    : focused.contains(wire.from()) && focused.contains(wire.to());
        }

        private GooGraph.Path path(GooWire wire) {
            var current=paths.get(wire);
            if (current!=null) return current;
            var a=nodes.get(representative(wire.from()));
            var b=nodes.get(representative(wire.to()));
            int lane = wire.medium().ordinal();
            if (parallels.getOrDefault(new Pair(wire.from(),wire.to()),0)>1) lane+=4;
            if (obstacles==null) obstacles=new GooGraph.Obstacles(nodes.values());
            current=GooGraph.route(a,b,obstacles,lane);
            paths.put(wire,current);
            return current;
        }
        private int panX, panY, startX, startY, lastX, lastY;
        private float zoom = 1;
        private Drag drag;
        private BlockPos origin;
        private List<GooWire> editing = List.of();
        private GooFilter rules = GooFilter.EMPTY;
        Direction exit, entry;
        boolean existing;
        private int editRevision, waiting = -1;
        private GooWire hoverWire;
        private final Map<Integer, List<GooWire>> bundles = new HashMap<>();
        private int bundleRevision = -1;

        private List<GooWire> siblings(GooWire wire) {
            var bundle = bundles.get(wire.group());
            return bundle == null ? List.of(wire) : bundle;
        }

        private void drawBundle(GuiGraphics g, List<GooWire> wires, int ink) {
            if (wires.size()<2 || !visibleWire(wires.getFirst())) return;
            boolean outgoing = wires.getFirst().from().equals(wires.getLast().from());
            int left = Integer.MAX_VALUE, top = Integer.MAX_VALUE;
            int right = Integer.MIN_VALUE, low = Integer.MIN_VALUE;
            for (var wire : wires) {
                var point = nodes.get(outgoing ? wire.to() : wire.from());
                if (point == null) return;
                left = Math.min(left, point.x - 59);
                right = Math.max(right, point.x + 59);
                top = Math.min(top, point.y - 27);
                low = Math.max(low, point.y + 28);
            }
            g.fill(left, top, right, low, (ink & 0xffffff) | 0x10000000);
            g.renderOutline(left, top, right - left, low - top, (ink & 0xffffff) | 0x99000000);
        }
        private final Set<GooWire> selectedWires = new LinkedHashSet<>();

        private void disconnectSelection() {
            if (waiting >= 0 || selectedWires.isEmpty()) return;
            waiting = menu.snapshots();
            PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Connect(
                    menu.containerId, menu.revision(), List.copyOf(selectedWires), true, false));
        }

        private void removeSelection() {
            if (!selectedWires.isEmpty()) disconnectSelection();
            else toggleNodes(false);
        }
        private Component hint;
        private final int[] colors = {0xffffc568, 0xffff8275, 0xff62cbff, 0xffc998ff};

        Overview() { super(text("overview")); }

        private Key control(int x, int y, int w, Component title, Runnable action) {
            return addRenderableWidget(new Key(x, y, w, 20, title, action));
        }

        @Override protected void init() {
            for (int i = 0; i < rail.length; i++) {
                int number = i;
                int y = 36 + (bottom - 36) * i / rail.length;
                int end = 36 + (bottom - 36) * (i + 1) / rail.length;
                rail[i] = addRenderableWidget(new Key(10, y, CANVAS - 12, end - y - 1,
                        i == 0 ? text("rail_all") : Component.literal(Integer.toString(i)), () -> {
                    activeChannel = number;
                    selectedWires.clear();
                    drag = null;
                    update();
                }));
                rail[i].setTooltip(Tooltip.create(i == 0 ? text("rail_direct") : text("rail_hint", i)));
                rail[i].swatch = CHANNEL_COLORS[i];
            }
            int size = (imageWidth - 223) / 4;
            control(9+3*size,8,size-3,text("planner_plan"),()-> {
                resume=this;
                minecraft.setScreen(new GooPlanScreen(GooControllerScreen.this));
            });
            copy = control(imageWidth - 213, 8, 40, text("copy"), this::copyNode);
            copy.setTooltip(Tooltip.create(text("copy_hint")));
            paste = control(imageWidth - 171, 8, 40, text("paste"), this::pasteNodes);
            paste.setTooltip(Tooltip.create(text("paste_hint")));
            removeNodes = control(imageWidth - 129, 8, 42, text("remove_nodes"), this::removeSelection);
            removeNodes.setTooltip(Tooltip.create(text("remove_hint")));
            recoverNodes = control(imageWidth - 85, 8, 52, text("recover_nodes", 0), () -> toggleNodes(true));
            recoverNodes.setTooltip(Tooltip.create(text("recover_hint")));
            for (var tab : Page.values()) {
                tabs[tab.ordinal()] = control(9 + tab.ordinal() * size, 8, size - 3, label(tab), () -> {
                    section = tab;
                    scroll = 0;
                    drag = null;
                    update();
                });
            }
            control(imageWidth - 30, 8, 21, text("back"), this::onClose).glyph(Icon.CLOSE);
            back = control(9, footer, 20, text("previous"), () -> step(-1)).glyph(Icon.LEFT);
            forward = control(87, footer, 20, text("next"), () -> step(1)).glyph(Icon.RIGHT);
            int width = (imageWidth - 203) / 4;
            blueprints=control(imageWidth-193,footer,46,text("blueprints"),this::library);
            blueprints.setTooltip(Tooltip.create(text("bp_help")));
            for (var resource : Medium.values()) {
                int index = resource.ordinal();
                types[index] = control(9 + width * index, footer, width - 2,label(resource), () -> {
                    selectedWires.clear();
                    allMedia = !allMedia && type == resource;
                    type = resource;
                    update();
                });
            }
            for (var key : types) key.setTooltip(Tooltip.create(text("media_help")));
            settings = control(imageWidth - 145, footer, 76, text("configure"), () ->
                    pick(group.stream().map(menu::row).toList(), type, false));
            center = control(imageWidth - 67, footer, 58, text("arrange"), () -> {
                if (hasShiftDown()) spatial=!spatial;
                manual.clear();
                arrange();
            });
            center.setTooltip(Tooltip.create(text("arrange_help")));
            update();
        }

        private void update() {
            if (snapshot != menu.updates()) {
                snapshot = menu.updates();
                if (bundleRevision != menu.revision()) {
                    bundleRevision = menu.revision();
                    if (!folds.isEmpty()) {
                        for (var fold:new java.util.HashSet<>(folds.values())) {
                            if (fold.members.stream().anyMatch(pos->menu.row(pos)==null)) fold.members.forEach(folds::remove);
                        }
                    }
                    graph = new GooGraph(menu.rows(),menu.wires());
                    paths.clear();
                    pinned.keySet().removeIf(pos->menu.row(pos)==null);
                    manual.keySet().removeIf(pos->menu.row(pos)==null);
                    refreshFocus();
                    bundles.clear();
                    parallels.clear();
                    for (var wire : menu.wires()) {
                        parallels.merge(new Pair(wire.from(),wire.to()),1,Integer::sum);
                        if (wire.group() > 0 && menu.row(wire.from()) != null && menu.row(wire.to()) != null)
                            bundles.computeIfAbsent(wire.group(), id -> new java.util.ArrayList<>()).add(wire);
                    }
                }
                production = new GooProductionLines(menu.rows());
                production.measure(menu);
                group.removeIf(pos -> menu.row(pos) == null);
                if (!selectedWires.isEmpty()) selectedWires.retainAll(new java.util.HashSet<>(menu.wires()));
                if (drag != null && origin != null && menu.row(origin) == null) drag = null;
                if (nodes.size() != menu.rows().size() || menu.rows().stream().anyMatch(r -> !nodes.containsKey(r.pos()))) arrange();
                tabs[2].setMessage(label(Page.ISSUES).copy().append("  " + production.faults.size()));
            }
            for (int i = 0; i < tabs.length; i++) tabs[i].chosen = section.ordinal() == i;
            for (var resource : Medium.values()) {
                var key = types[resource.ordinal()];
                key.visible = section == Page.SPACE;
                key.chosen = type == resource;
                key.swatch = allMedia && activeChannel == 0 || type == resource ? colors[resource.ordinal()] : 0;
            }
            for (int i = 0; i < rail.length; i++) {
                rail[i].visible = section == Page.SPACE;
                rail[i].chosen = activeChannel == i;
            }
            if (!focusSeed.equals(group)) refreshFocus();
            blueprints.visible = settings.visible = center.visible = section == Page.SPACE;
            settings.active = !group.isEmpty();
            copy.active = section == Page.SPACE && group.size() == 1;
            copy.chosen = copiedNode != null;
            paste.active = section == Page.SPACE && copiedNode != null && !group.isEmpty()
                    && (group.size() > 1 || !group.contains(copiedNode));
            removeNodes.active = section == Page.SPACE && (!group.isEmpty() || !selectedWires.isEmpty());
            removeNodes.setMessage(text(selectedWires.isEmpty() ? "remove_nodes" : "cut_wire"));
            removeNodes.setTooltip(Tooltip.create(text(selectedWires.isEmpty() ? "remove_hint" : "cut_hint")));
            recoverNodes.active = !menu.removedNodes().isEmpty();
            recoverNodes.setMessage(text("recover_nodes", menu.removedNodes().size()));
            back.visible = forward.visible = section != Page.SPACE;
            scroll = Math.clamp(scroll, 0, pagesCount() - 1);
            back.active = scroll > 0;
            forward.active = scroll + 1 < pagesCount();
        }

        private int pagesCount() {
            int count = section == Page.LINES ? production.lines.size() : production.faults.size();
            return Math.max(1, (count + capacity - 1) / capacity);
        }

        private void step(int amount) {
            scroll += amount;
            update();
        }

        private List<GooWire> copiedConnections() {
            return menu.wires().stream().filter(w -> w.from().equals(copiedNode) || w.to().equals(copiedNode)).toList();
        }

        private void copyNode() {
            if (!copy.active || waiting >= 0) return;
            copiedNode = group.iterator().next();
            copiedRoute = menu.row(copiedNode).route();
            copiedLinks = copiedConnections();
            paste.setTooltip(Tooltip.create(text("paste_hint").copy().append("  " + menu.row(copiedNode).label().code())));
            update();
        }

        private void pasteNodes() {
            if (!paste.active || waiting >= 0) return;
            var source = menu.row(copiedNode);
            if (source == null || !source.route().equals(copiedRoute) || !copiedConnections().equals(copiedLinks)) {
                copiedNode = null;
                minecraft.player.displayClientMessage(text("copy_changed"), true);
                update();
                return;
            }
            waiting = menu.snapshots();
            PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Nodes(
                    menu.containerId, menu.revision(), List.copyOf(group), false, copiedNode));
        }

        private void toggleNodes(boolean restore) {
            if (waiting >= 0 || !editing.isEmpty()) return;
            var positions = restore ? menu.removedNodes() : List.copyOf(group);
            if (positions.isEmpty()) return;
            waiting = menu.snapshots();
            PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Nodes(
                    menu.containerId, menu.revision(), positions, restore, null));
        }

        private void arrange() {
            if (graph==null) graph=new GooGraph(menu.rows(),menu.wires());
            nodes.clear();
            obstacles=null;
            paths.clear();
            nodes.putAll(graph.arrange(spatial));
            nodes.putAll(manual);
            nodes.putAll(pinned);
            int minX=0,maxX=0,minY=0,maxY=0;
            for (var p:nodes.values()) {
                minX=Math.min(minX,p.x); maxX=Math.max(maxX,p.x);
                minY=Math.min(minY,p.y); maxY=Math.max(maxY,p.y);
            }
            zoom=Math.clamp(Math.min((imageWidth-CANVAS-22f)/(maxX-minX+124),
                    (bottom-44f)/(maxY-minY+84)),.375f,1f);
            panX=-Math.round((minX+maxX)*zoom/2);
            panY=-Math.round((minY+maxY+16)*zoom/2);
            center.setMessage(text(spatial?"spatial":"arrange"));
        }

        private int cx() { return (imageWidth + CANVAS - 10) / 2 + panX; }
        private int cy() { return (bottom + 36) / 2 + panY; }
        private int worldX(int x) { return Math.round((x - cx()) / zoom); }
        private int worldY(int y) { return Math.round((y - cy()) / zoom); }
        private boolean visibleAt(int x, int y) { return x >= (section == Page.SPACE ? CANVAS : 10) && x < imageWidth - 10 && y >= 36 && y < bottom; }

        private Row node(int x, int y) {
            if (!visibleAt(x, y)) return null;
            Row hit = null;
            for (var row : menu.rows()) {
                if (!representative(row.pos()).equals(row.pos())) continue;
                var point = nodes.get(row.pos());
                if (point != null && Math.abs(worldX(x) - point.x) <= 55 && worldY(y) >= point.y-22
                        && worldY(y) <= point.y+(sampleAt(row,-48)==null ? 22 : 42)) hit = row;
            }
            return hit;
        }

        // Use the same orthogonal segments for clicks and marquee selection, including return bends.
        private record Box(int left, int top, int right, int bottom) {
            boolean intersects(int x, int y, int tx, int ty) {
                return Math.max(x, tx) >= left && Math.min(x, tx) <= right
                        && Math.max(y, ty) >= top && Math.min(y, ty) <= bottom;
            }

            boolean crosses(GooGraph.Path path) {
                var points=path.points();
                for (int i=1;i<points.size();i++) {
                    var a=points.get(i-1);
                    var b=points.get(i);
                    if (intersects(a.x,a.y,b.x,b.y)) return true;
                }
                return false;
            }
        }

        private void selectWires(int mx, int my, boolean click) {
            int pad = click ? Math.max(2, Math.round(3 / zoom)) : 0;
            var box = new Box(worldX(Math.min(startX, mx)) - pad, worldY(Math.min(startY, my)) - pad,
                    worldX(Math.max(startX, mx)) + pad, worldY(Math.max(startY, my)) + pad);
            GooWire hit = null;
            for (var wire : menu.wires()) {
                if (!visibleWire(wire)) continue;
                var a = nodes.get(representative(wire.from()));
                var b = nodes.get(representative(wire.to()));
                if (a == null || b == null || !box.crosses(path(wire))) continue;
                if (click) hit = wire;
                else selectedWires.add(wire);
            }
            if (hit != null && !selectedWires.add(hit) && hasControlDown()) selectedWires.remove(hit);
        }

        private static final int CANVAS = 45;
        private int activeChannel;
        private final Key[] rail = new Key[GooRoute.CHANNELS + 1];

        private void applyChannel(java.util.Collection<BlockPos> senders, java.util.Collection<BlockPos> receivers, int number) {
            var positions = new java.util.ArrayList<>(senders);
            positions.addAll(receivers);
            waiting = menu.snapshots();
            PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Channel(
                    menu.containerId, menu.revision(), positions, type, senders.size(), number));
        }
        private static final int[] CHANNEL_COLORS = {0, 0xff63d7f4, 0xffffaf5e, 0xffaaed71, 0xffda9afa,
                0xffff8481, 0xff68edd2, 0xffffe585, 0xffb1baff};

        // One trunk per channel, even for hundreds of senders and receivers.
        private void channelLines(GuiGraphics g) {
            for (var line : production.lines) {
                if ((!allMedia || activeChannel!=0) && line.medium != type || activeChannel != 0 && line.channel != activeChannel || line.channel == 0 || line.senders.members.isEmpty() || line.receivers.members.isEmpty()) continue;
                if (!folds.isEmpty()) {
                    var folded=folds.get(line.senders.members.getFirst().pos());
                    if (folded!=null && line.senders.members.stream().allMatch(r->folded.members.contains(r.pos()))
                            && line.receivers.members.stream().allMatch(r->folded.members.contains(r.pos()))) continue;
                }
                int left = Integer.MIN_VALUE, right = Integer.MAX_VALUE, top = Integer.MAX_VALUE, low = Integer.MIN_VALUE;
                for (var row : line.senders.members) {
                    var p = nodes.get(representative(row.pos()));
                    left = Math.max(left, p.x + 55);
                    top = Math.min(top, p.y + 10);
                    low = Math.max(low, p.y + 10);
                }
                for (var row : line.receivers.members) {
                    var p = nodes.get(representative(row.pos()));
                    right = Math.min(right, p.x - 55);
                    top = Math.min(top, p.y + 10);
                    low = Math.max(low, p.y + 10);
                }
                int x = (left + right) / 2;
                if (right - left >= 40) x += ((line.channel - 1) % 4) * 5;
                int y = (top + low) / 2;
                int ink = CHANNEL_COLORS[line.channel];
                if (!focused.isEmpty() && line.senders.members.stream().noneMatch(r -> focused.contains(r.pos()))
                        && line.receivers.members.stream().noneMatch(r -> focused.contains(r.pos()))) ink=0xff51565a;
                plate(g, x, top, 2, low - top + 2, ink);
                for (var row : line.senders.members) {
                    var p = nodes.get(representative(row.pos()));
                    if (p.x + 55 < x) plate(g, p.x + 52, p.y + 10, x - p.x - 51, 2, ink);
                    else cable(g, p.x + 52, p.y + 10, x, y, ink);
                }
                for (var row : line.receivers.members) {
                    var p = nodes.get(representative(row.pos()));
                    if (p.x - 55 > x) plate(g, x, p.y + 10, p.x - x - 52, 2, ink);
                    else cable(g, x, y, p.x - 52, p.y + 10, ink);
                }
                plate(g, x - 7, y - 7, 16, 16, ink);
                plate(g, x - 6, y - 6, 14, 14, EDGE);
                centered(g, Component.literal(String.valueOf(line.channel)), x - 6, y - 3, 14, ink);
            }
        }

        private void cable(GuiGraphics g, int x, int y, int tx, int ty, int color) {
            int mid = (x + tx) / 2;
            if (tx - x < 18) {
                int bend = Math.min(y, ty) - 36;
                plate(g, x, y, 10, 2, color);
                plate(g, x + 8, bend, 2, y - bend, color);
                plate(g, tx - 10, bend, x - tx + 20, 2, color);
                plate(g, tx - 10, bend, 2, ty - bend, color);
                plate(g, tx - 10, ty, 10, 2, color);
            } else {
                plate(g, x, y, mid - x + 1, 2, color);
                plate(g, mid, Math.min(y, ty), 2, Math.abs(y - ty) + 2, color);
                plate(g, mid, ty, tx - mid, 2, color);
            }
            for (int i = 0; i < 4; i++) plate(g, tx - 3 - i, ty - i, 1, 2 + i * 2, color);
        }

        private GooWire badgeAt(int x, int y) {
            for (var wire : menu.wires()) {
                if (!visibleWire(wire)) continue;
                var bundle = bundles.get(wire.group());
                if (bundle != null && bundle.get(bundle.size() / 2) != wire) continue;
                var a = nodes.get(representative(wire.from()));
                var b = nodes.get(representative(wire.to()));
                if (a == null || b == null) continue;
                var badge=path(wire).badge();
                int bx=badge.x, by=badge.y;
                if (!focused.isEmpty() && !related(wire)) continue;
                if (Math.abs(x - bx) <= 10 && Math.abs(y - by) <= 10) return wire;
            }
            return null;
        }

        private void drawSpace(GuiGraphics g, int mx, int my) {
            var hover = node(mx, my);
            hoverWire = null;
            hint = null;
            int ink = activeChannel == 0 ? colors[type.ordinal()] : CHANNEL_COLORS[activeChannel];
            com.jdte.client.screens.util.MachineGuiStyle.enableScissor(g, CANVAS, 36, imageWidth - 10, bottom);
            plate(g, CANVAS, 36, imageWidth - CANVAS - 10, bottom - 36, 0xff222627);
            for (int x = CANVAS + Math.floorMod(cx() - CANVAS, 16); x < imageWidth - 10; x += 16)
                for (int y = 36 + Math.floorMod(cy() - 36, 16); y < bottom; y += 16) plate(g, x, y, 1, 1, 0xff505657);
            g.pose().pushPose();
            g.pose().translate(cx(), cy(), 0);
            g.pose().scale(zoom, zoom, 1);
            int x = worldX(mx), y = worldY(my);
            channelLines(g);
            for (var bundle : bundles.values()) drawBundle(g, bundle, ink);
            for (var wire : menu.wires()) {
                if (!visibleWire(wire)) continue;
                var a = nodes.get(representative(wire.from()));
                var b = nodes.get(representative(wire.to()));
                if (a == null || b == null) continue;
                if (Math.max(a.x, b.x) < worldX(CANVAS) - 64 || Math.min(a.x, b.x) > worldX(imageWidth - 10) + 64
                        || Math.max(a.y, b.y) < worldY(36) - 24 || Math.min(a.y, b.y) > worldY(bottom) + 48) continue;
                boolean related=related(wire);
                if (hover!=null && drag==null && group.isEmpty())
                    related=wire.from().equals(hover.pos()) || wire.to().equals(hover.pos());
                int color = selectedWires.contains(wire) ? GREEN
                        : related && selectedWires.isEmpty() ? colors[wire.medium().ordinal()] : 0xff64696b;
                var points=path(wire).points();
                for (int i=1;i<points.size();i++) {
                    var prev=points.get(i-1);
                    var next=points.get(i);
                    int lx=Math.min(prev.x,next.x), ly=Math.min(prev.y,next.y);
                    int w=Math.abs(prev.x-next.x)+2,h=Math.abs(prev.y-next.y)+2;
                    // Dark edging separates unrelated wires at crossings.
                    plate(g,lx-1,ly-1,w+2,h+2,0xff161b1d);
                    plate(g,lx,ly,w,h,color);
                }
                for (int i=0;i<4;i++) plate(g,b.x-55-i,b.y+10-i,1,1+2*i,color);
            }
            // Draw badges after all branches so a crossing cannot cover the shared editor.
            for (var wire : menu.wires()) {
                if (!visibleWire(wire)) continue;
                var bundle = bundles.get(wire.group());
                if (bundle != null && bundle.get(bundle.size() / 2) != wire) continue;
                var a = nodes.get(representative(wire.from()));
                var b = nodes.get(representative(wire.to()));
                if (a == null || b == null) continue;
                int color = selectedWires.contains(wire) ? GREEN : colors[wire.medium().ordinal()];
                var badge=path(wire).badge();
                int bx=badge.x, by=badge.y;
                if (!focused.isEmpty() && !related(wire)) continue;
                if (bx < worldX(CANVAS) - 12 || bx > worldX(imageWidth - 10) + 12
                        || by < worldY(36) - 12 || by > worldY(bottom) + 12) continue;
                boolean over = Math.abs(x - bx) <= 10 && Math.abs(y - by) <= 10;
                if (over) hoverWire = wire;
                plate(g, bx - 10, by - 10, 20, 20, over ? WHITE : color);
                plate(g, bx - 9, by - 9, 18, 18, EDGE);
                if (bundle != null && bundle.size() > 1) {
                    String count = "×" + bundle.size();
                    plate(g, bx - 9, by + 10, font.width(count) + 4, 11, EDGE);
                    g.drawString(font, count, bx - 7, by + 12, color, false);
                }
                if (wire.filter().empty()) icon(g, Icon.EDIT, bx - 8, by - 8, true);
                else {
                    materialIcon(g,new Material(wire.medium(),wire.filter().icon(),0),bx-8,by-8);
                    if (wire.filter().rules().size() > 1) g.drawString(font, "+" + (wire.filter().rules().size() - 1), bx + 3, by + 3, WHITE);
                }
            }
            if (drag == Drag.SEND || drag == Drag.RECEIVE) {
                var a = nodes.get(origin);
                if (drag == Drag.SEND) cable(g, a.x + 52, a.y + 10, x, y, WHITE);
                else cable(g, x, y, a.x - 52, a.y + 10, WHITE);
            }
            for (var row : menu.rows()) {
                if (!representative(row.pos()).equals(row.pos())) continue;
                var p = nodes.get(row.pos());
                if (p.x < worldX(CANVAS) - 56 || p.x > worldX(imageWidth - 10) + 56
                        || p.y < worldY(36) - 44 || p.y > worldY(bottom) + 24) continue;
                var fold=folds.get(row.pos());
                if (fold!=null) {
                    plate(g,p.x-51,p.y-22,102,46,row==hover?WHITE:0xff64c5af);
                    plate(g,p.x-49,p.y-20,98,42,0xff204440);
                    centered(g,Component.literal(shorten(fold.name,92)),p.x-47,p.y-14,94,WHITE);
                    int entering=0,leaving=0;
                    for (var link:menu.wires()) {
                        boolean aIn=fold.members.contains(link.from()),bIn=fold.members.contains(link.to());
                        if (aIn && !bIn) leaving++;
                        if (!aIn && bIn) entering++;
                    }
                    centered(g,Component.literal(entering+" →  "+fold.members.size()+"  → "+leaving),p.x-47,p.y+5,94,0xffa9efc6);
                    if (hover==row) hint=text("bp_expand",fold.name);
                    continue;
                }
                boolean enabled = type.faces(row.faces()) != 0;
                boolean chosen = group.contains(row.pos());
                boolean linking = drag == Drag.SEND || drag == Drag.RECEIVE;
                boolean candidate = linking && !row.pos().equals(origin) && compatible(row,drag==Drag.RECEIVE);
                int edge = candidate ? GREEN : row == hover ? WHITE : chosen ? GREEN : EDGE;
                plate(g, p.x - 48, p.y - 19, 100, 45, 0x99000000);
                plate(g, p.x - 50, p.y - 22, 100, 45, edge);
                tile(g, p.x - 48, p.y - 20, 96, 22, chosen ? Skin.ACTIVE : Skin.NORMAL);
                g.renderItem(row.block().asItem().getDefaultInstance(), p.x - 46, p.y - 18);
                boolean product = row.label().alias().isEmpty() && products.containsKey(row.pos());
                var name = row.label().alias().isEmpty() ? deviceName(row).getString() : row.label().alias();
                g.drawString(font,shorten(row.label().code()+" "+name,72),p.x-27,p.y-(product?19:14),chosen?WHITE:EDGE,false);
                if (product) g.drawString(font,shorten(materialName(products.get(row.pos())),72),p.x-27,p.y-9,
                        chosen?WHITE:0xff265f61,false);
                plate(g, p.x - 48, p.y + 2, 96, 19, 0xff3b4244);
                if (enabled) {
                    for (int sign : new int[]{-1, 1}) {
                        int px = p.x + sign * 48;
                        plate(g, px - 7, p.y + 4, 14, 14, EDGE);
                        plate(g, px - 5, p.y + 6, 10, 10, !compatible(row,sign>0) ? BASE :
                                row == hover && Math.abs(x - px) < 12 ? WHITE : ink);
                        for (int i = 0; i < 4; i++) plate(g, px + 2 - i, p.y + 11 - i, 1, 1 + 2 * i, EDGE);
                    }
                    var route = row.route();
                    String in = route.logistics() ? channel(route.input(type)) : "-";
                    String out = route.logistics() ? channel(route.output(type)) : "-";
                    int inputInk = activeChannel == 0 ? MUTED : in.equals(String.valueOf(activeChannel)) ? ink : 0xffa0a9aa;
                    int outputInk = activeChannel == 0 || out.equals(String.valueOf(activeChannel)) ? ink : 0xffa0a9aa;
                    g.drawString(font, text("wire_in", in.equals("-") ? "" : in), p.x - 38, p.y + 7, inputInk, false);
                    var output = text("wire_out", out.equals("-") ? "" : out);
                    g.drawString(font, output, p.x + 38 - font.width(output), p.y + 7, outputInk, false);
                } else if (row.faces()!=0 && allMedia && activeChannel==0) {
                    int slot=p.x-44;
                    for (var m : Medium.values()) if (m.faces(row.faces())!=0) {
                        g.drawString(font,shorten(label(m).getString(),27),slot,p.y+7,colors[m.ordinal()],false);
                        slot+=30;
                    }
                } else centered(g, text("no_port"), p.x - 46, p.y + 7, 92, MUTED);
                if (pinned.containsKey(row.pos())) icon(g,Icon.PIN,p.x-55,p.y-27,true);
                if (row.label().color()>0) plate(g,p.x+40,p.y-20,8,8,0xff000000 | GooNetworkOverlay.dye(row.label().color()));
                if (row == hover) hint = y > p.y && enabled
                        ? text("directions",label(type),sides(row,type,false),sides(row,type,true))
                        : Component.literal(displayName(row) + " · " + row.pos().toShortString()).append(text("node_help"));
                if (sampleAt(row,-48)!=null) {
                    plate(g,p.x-50,p.y+22,100,20,edge);
                    plate(g,p.x-48,p.y+22,96,18,0xff252d30);
                    for (int i=0;i<6;i++) {
                        int sx=p.x-48+i*16;
                        var sample=sampleAt(row,i*16-48);
                        if (sample==null) break;
                        materialIcon(g,sample,sx,p.y+22);
                        plate(g,sx,p.y+38,15,2,colors[sample.medium().ordinal()]);
                        if (row == hover && y>=p.y+22 && x>=sx && x<sx+16)
                            hint=text("drag_material",materialName(sample),label(sample.medium()));
                    }
                }
                if (linking && !candidate && !row.pos().equals(origin) || !focused.isEmpty() && focus!=3 && !focused.contains(row.pos())) plate(g,p.x-50,p.y-22,100,64,0x990c1112);
            }
            g.pose().popPose();
            if (drag == Drag.BOX) {
                int left = Math.min(startX, mx), top = Math.min(startY, my);
                int w = Math.abs(startX - mx), h = Math.abs(startY - my);
                plate(g, left, top, w, h, 0x404bea88);
                g.renderOutline(left, top, w, h, GREEN);
            }
            if (focus!=0 && !group.isEmpty()) {
                var title=text("focus_"+focus);
                plate(g,CANVAS+3,39,font.width(title)+10,15,EDGE);
                g.drawString(font,title,CANVAS+8,42,GREEN,false);
            }
            if (menu.rows().isEmpty()) centered(g, text("empty"), 16, cy(), imageWidth - 32, MUTED);
            g.disableScissor();
            if (hoverWire != null && hover == null) {
                int count = siblings(hoverWire).size();
                hint = count > 1 ? text("bundle", count)
                        : text("edit_wire", menu.row(hoverWire.from()).label().code(), menu.row(hoverWire.to()).label().code());
            }
        }

        private void group(GuiGraphics g, GooProductionLines.Group machines,
                           int x, int y, int mx, int my) {
            var members = machines.members;
            boolean hover = mx >= x && mx < x + panel && my >= y && my < y + 28;
            tile(g, x, y, panel, 28, members.isEmpty() ? Skin.INSET : hover ? Skin.HOVER : Skin.DARK);
            if (members.isEmpty()) {
                centered(g, text("unlinked"), x, y + 10, panel, 0xffffa58a);
                return;
            }
            var row = members.getFirst();
            g.renderItem(row.block().asItem().getDefaultInstance(), x + 5, y + 6);
            String name = members.size() == 1 ? displayName(row) : deviceName(row).getString();
            if (machines.types.size() > 1) name = text("kinds", machines.types.size()).getString();
            String quantity = members.size() > 1 ? " ×" + members.size() : "";
            g.drawString(font, shorten(name, panel - 29 - font.width(quantity)) + quantity, x + 25, y + 5, WHITE, false);
            g.drawString(font, shorten(machines.codes, panel - 30), x + 25, y + 15, MUTED, false);
        }

        private String throughput(GooProductionLines.Line line, boolean exact) {
            if (line.rate<0) return text("rate_blocked").getString();
            String unit=switch (line.medium) {
                case ITEM -> text("unit_items").getString();
                case ENERGY -> "FE";
                case FLUID, CHEMICAL -> "mB";
            };
            long value=line.rate;
            if (exact || value<1000) return value+" "+unit+"/s";
            String[] suffix={"","K","M","G","T","P","E"};
            int scale=0;
            double n=value;
            while (n>=1000 && scale<6) { n/=1000; scale++; }
            return (Math.round(n*10)/10d)+suffix[scale]+unit+"/s";
        }

        private void drawList(GuiGraphics g, int mx, int my) {
            boolean flow = section == Page.LINES;
            int count = flow ? production.lines.size() : production.faults.size();
            if (count == 0) centered(g, menu.status() == Status.ONLINE ? text(flow ? "no_lines" : "no_issues") : label(menu.status()),
                    12, imageHeight / 2, imageWidth - 24, MUTED);
            for (int i = 0; i < capacity && scroll * capacity + i < count; i++) {
                int index = scroll * capacity + i, y = 40 + i * 31;
                if (flow) {
                    var line = production.lines.get(index);
                    group(g, line.senders, 14, y, mx, my);
                    group(g, line.receivers, imageWidth - 14 - panel, y, mx, my);
                    int color = line.active ? GREEN : MUTED;
                    centered(g, label(line.medium).copy().append(" " + (line.channel == 0 ? "→" : line.channel)), 14 + panel, y + 4, 60, color);
                    centered(g, Component.literal(throughput(line,false)), 14 + panel, y + 15, 60,
                            line.rate<0?0xffffae73:color);
                } else {
                    var fault = production.faults.get(index);
                    var row = fault.row();
                    boolean hover = visibleAt(mx, my) && my >= y && my < y + 28;
                    plate(g, 14, y, imageWidth - 28, 28, hover ? 0xff34762a : PANEL);
                    g.renderItem(row.block().asItem().getDefaultInstance(), 20, y + 6);
                    g.drawString(font, shorten(row.label().code() + "  " + displayName(row), panel), 42, y + 4, WHITE, false);
                    g.drawString(font, row.pos().toShortString(), 42, y + 15, MUTED, false);
                    g.drawString(font, label(fault.medium()), imageWidth / 2 + 12, y + 4, MUTED, false);
                    g.drawString(font, shorten(text(fault.key()).getString(), imageWidth / 2 - 32), imageWidth / 2 + 12, y + 15, 0xffffcc86, false);
                }
            }
            centered(g, Component.literal((scroll + 1) + " / " + pagesCount()), 30, footer + 6, 56, BASE);
            centered(g, menu.status() == Status.ONLINE ? text(flow ? "flow_hint" : "fault_hint") : label(menu.status()),
                    110, footer + 6, imageWidth - 120, BASE);
        }

        @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
            if (snapshot != menu.updates()) update();
            g.pose().pushPose();
            g.pose().translate(leftPos, topPos, 0);
            frame(g, 0, 0, imageWidth, imageHeight);
            plate(g, 9, 35, imageWidth - 18, bottom - 34, EDGE);
            plate(g, 10, 36, imageWidth - 20, bottom - 36, BASE);
            if (section == Page.SPACE) drawSpace(g, mx - leftPos, my - topPos);
            else drawList(g, mx - leftPos, my - topPos);
            g.pose().popPose();
        }

        private void pick(List<Row> rows, Medium selectedType, boolean locate) {
            if (rows.isEmpty()) return;
            var positions = new LinkedHashSet<BlockPos>();
            for (var row : rows) if (menu.row(row.pos()) != null) positions.add(row.pos());
            if (positions.isEmpty()) return;
            if (locate) {
                GooNetworkOverlay.show(menu, View.SELECTED, positions, selectedType);
                GooControllerScreen.this.onClose();
                return;
            }
            selected.clear();
            selected.addAll(positions);
            anchor = positions.getFirst();
            switchMedium(selectedType);
            restore();
            search.setValue("");
            movingOnly = false;
            filter();
            page = Math.max(0, visible.indexOf(primary())) / GooControllerScreen.this.rows;
            onClose();
        }


        private void edit(List<GooWire> changes) {
            editing = changes;
            editRevision = menu.revision();
            var first = changes.getFirst();
            type = first.medium();
            existing = changes.stream().anyMatch(w -> menu.wires().stream().anyMatch(w::samePair));
            exit = first.exit();
            entry = first.entry();
            rules = first.filter();
            if (type == Medium.ITEM) openFilter(rules, selectedRules -> {
                rules = selectedRules;
                submitWire(false);
            }, this);
        }

        void cancelWire() { editing = List.of(); }

        Component summary() {
            var first = editing.getFirst();
            return Component.literal(menu.row(first.from()).label().code() + " → " + menu.row(first.to()).label().code()
                    + (editing.size() > 1 ? " ×" + editing.size() : ""));
        }

        private void connect(BlockPos source, BlockPos target) {
            if (source.equals(target)) return;
            var sources = group.contains(source) && !group.contains(target) ? group : Set.of(source);
            var targets = group.contains(target) && !group.contains(source) ? group : Set.of(target);
            if (sources.stream().anyMatch(pos -> !compatible(menu.row(pos),true))
                    || targets.stream().anyMatch(pos -> !compatible(menu.row(pos),false))) {
                minecraft.player.displayClientMessage(text("unsupported"),true);
                return;
            }
            if (activeChannel != 0) {
                applyChannel(sources, targets, activeChannel);
                return;
            }
            var changes = new java.util.ArrayList<GooWire>();
            var connected = new java.util.HashSet<BlockPos>();
            for (var wire : menu.wires()) {
                if (wire.medium() == type && sources.contains(wire.from()) && targets.contains(wire.to())) {
                    if (draggingMaterial!=null) continue;
                    connected.add(sources.size() == 1 ? wire.to() : wire.from());
                    if (hasShiftDown()) {
                        if (sources.size() == 1 && targets.size() == 1) {
                            edit(siblings(wire));
                            return;
                        }
                        changes.add(wire);
                    }
                }
            }
            for (var from : sources) for (var to : targets) {
                if (!connected.contains(sources.size() == 1 ? to : from)) {
                    changes.add(new GooWire(from,to,type,
                            sources.size()==1 ? automatic(menu.row(from),true) : null,
                            targets.size()==1 ? automatic(menu.row(to),false) : null, draggedFilter()));
                }
            }
            if (!hasShiftDown() && sources.size() + targets.size() > 2 && !connected.isEmpty()) {
                var existingLinks = menu.wires().stream().filter(w -> w.medium() == type
                        && sources.contains(w.from()) && targets.contains(w.to())).toList();
                var first = existingLinks.getFirst();
                if (existingLinks.stream().anyMatch(w -> !first.filter().equals(w.filter())
                        || first.exit() != w.exit() || first.entry() != w.entry())) {
                    var all = new java.util.ArrayList<>(existingLinks);
                    all.addAll(changes);
                    edit(all);
                    return;
                }
                changes.replaceAll(w -> new GooWire(w.from(), w.to(), type, first.exit(), first.entry(), first.filter()));
                changes.addAll(existingLinks);
            }
            if (changes.isEmpty()) return;
            if (hasShiftDown()) {
                edit(changes);
            } else {
                waiting = menu.snapshots();
                PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Connect(
                        menu.containerId, menu.revision(), changes, false, changes.size() > 1));
            }
        }

        private int mask(boolean output) {
            int mask = 63;
            for (var wire : editing) {
                var row = menu.row(output ? wire.from() : wire.to());
                if (row == null || type.faces(row.faces()) == 0) return -1;
                mask &= row.profile().allowed(type,row.faces(),output);
            }
            return mask;
        }

        Direction cycle(Direction side, boolean output) {
            int mask = mask(output);
            for (int i = side == null ? 0 : side.ordinal() + 1; i < 6; i++) {
                if ((mask & 1 << i) != 0) return FACES[i];
            }
            return null;
        }

        boolean supported() { return mask(true) >= 0 && mask(false) >= 0 && editRevision == menu.revision(); }

        void submitWire(boolean remove) {
            var changes = editing.stream().map(w -> new GooWire(w.from(), w.to(), type, exit, entry, rules)).toList();
            waiting = menu.snapshots();
            PacketDistributor.sendToServer(new com.jdte.common.network.data.GooNetworkPayload.Connect(
                    menu.containerId, editRevision, changes, remove, changes.size() > 1));
            editing = List.of();
        }

        private void action(GuiGraphics g, int x, int y, int w, Component title, boolean active, boolean hover) {
            tile(g, x, y, w, 19, !active ? Skin.DISABLED : hover ? Skin.HOVER : Skin.NORMAL);
            centered(g, title, x, y + 5, w, active && hover ? WHITE : EDGE);
        }

        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            if (preview != null) {
                if (menu.row(preview) == null) preview = null;
                else { drawPreview(g,menu.row(preview)); return; }
            }
            if (editRevision != menu.revision()) editing = List.of();
            if (waiting != menu.snapshots()) waiting = -1;
            super.render(g, editing.isEmpty() ? mx : -1, editing.isEmpty() ? my : -1, partial);
            if (section != Page.SPACE) {
                int local=my-topPos-40;
                int index=scroll*capacity+local/31;
                if (local>=0 && local/31<capacity && mx>=leftPos+10 && mx<leftPos+imageWidth-10) {
                    if (section==Page.LINES && index<production.lines.size()) {
                        var line=production.lines.get(index);
                        var info=Component.literal(line.senders.codes+" → "+line.receivers.codes+"   "+throughput(line,true));
                        if (line.wire!=null && !line.wire.filter().empty())
                            info.append(" · "+materialName(new Material(line.medium,line.wire.filter().icon(),0)));
                        g.renderTooltip(font,info,mx,my);
                    } else if (section==Page.ISSUES && index<production.faults.size()) {
                        var fault=production.faults.get(index);
                        var help=new java.util.ArrayList<Component>();
                        if (fault.wire()!=null) {
                            var link=fault.wire();
                            var source=menu.row(link.from());
                            var target=menu.row(link.to());
                            help.add(Component.literal(source.label().code()+" → "+target.label().code()).append(" · ").append(label(link.medium())));
                            if (!link.filter().empty()) {
                                var expected=materialName(new Material(link.medium(),link.filter().icon(),0));
                                help.add(text("filter_expected",expected));
                                String found=source.profile().samples().stream().filter(m->m.medium()==link.medium())
                                        .map(GooControllerScreen.this::materialName).collect(java.util.stream.Collectors.joining(", "));
                                if (!found.isEmpty()) help.add(text("filter_observed",found));
                            }
                        }
                        help.add(text("fix_"+fault.key()));
                        g.renderComponentTooltip(font,help,mx,my);
                    }
                }
                return;
            }
            if (editing.isEmpty()) {
                if (hint != null && visibleAt(mx - leftPos, my - topPos) && drag == null
                        && (node(mx - leftPos, my - topPos) != null || hoverWire != null))
                    g.renderTooltip(font, hint, mx, my);
                return;
            }
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            plate(g, leftPos, topPos, imageWidth, imageHeight, 0xb0000000);
            int x = leftPos + imageWidth / 2 - 108, y = topPos + imageHeight / 2 - 108;
            int dx = mx - x, dy = my - y;
            frame(g, x - 7, y - 7, 230, 230);
            var first = editing.getFirst();
            String from = menu.row(first.from()).label().code();
            String to = menu.row(first.to()).label().code();
            if (editing.size() > 1) {
                if (first.from().equals(editing.getLast().from())) to = text("chosen", editing.size()).getString();
                else from = text("chosen", editing.size()).getString();
            }
            centered(g, Component.literal(from + "   →   " + to + "    ·    ").append(label(type)), x, y + 3, 216, EDGE);
            action(g, x, y + 18, 106, text("wire_out", exit == null ? text("auto") : label(exit)), true, dy >= 18 && dy < 37 && dx < 108);
            action(g, x + 110, y + 18, 106, text("wire_in", entry == null ? text("auto") : label(entry)), true, dy >= 18 && dy < 37 && dx >= 108);
            if (type == Medium.ENERGY) centered(g,label(type),x,y+102,216,EDGE);
            else {
                action(g,x,y+42,216,text("any_resource"),true,dy>=42 && dy<61);
                var options=choices();
                for (int i=0;i<options.size();i++) {
                    var sample=options.get(i);
                    int top=y+64+19*i;
                    if (sample.id().equals(rules.icon())) plate(g,x,top,216,18,0xff97cf75);
                    materialIcon(g,sample,x+2,top+1);
                    g.drawString(font,shorten(materialName(sample),190),x+23,top+5,EDGE,false);
                }
                if (options.isEmpty()) centered(g,rules.empty()?text("empty_source")
                        :Component.literal(rules.icon().toString()),x,y+97,216,EDGE);
            }
            if (!supported()) centered(g, text("unsupported"), x, y + 181, 216, 0xff9b2315);
            else if (existing) centered(g, text("replace_wire"), x, y + 181, 216, 0xff7b370c);
            else if (editing.stream().anyMatch(w -> com.jdte.client.GooTopology.connects(menu.row(w.from()), menu.row(w.to()), type)))
                centered(g, text("parallel"), x, y + 181, 216, 0xff7b370c);
            action(g, x, y + 196, 63, text("back"), true, dy >= 196 && dx < 63);
            action(g, x + 66, y + 196, 63, text("cut_wire"), existing, dy >= 196 && dx >= 66 && dx < 129);
            action(g, x + 132, y + 196, 84, text("save_wire", editing.size()), supported(), dy >= 196 && dx >= 132);
            g.pose().popPose();
        }

        private void clickEditor(int x, int y) {
            if (x < 0 || x >= 216) return;
            if (y >= 196 && y < 215) {
                if (x < 63) editing = List.of();
                else if (x >= 66 && x < 129 && existing) submitWire(true);
                else if (x >= 132 && supported()) submitWire(false);
            } else if (y >= 42 && y < 180 && type!=Medium.ENERGY) {
                var options=choices();
                if (y<61) rules=GooFilter.EMPTY;
                else if (y>=64 && (y-64)/19<options.size()) rules=GooFilter.resource(options.get((y-64)/19).id());
            } else if (y >= 18 && y < 37) {
                if (x < 108) exit = cycle(exit, true);
                else entry = cycle(entry, false);
            }
        }

        @Override public boolean mouseClicked(double x, double y, int button) {
            int mx = (int) x - leftPos, my = (int) y - topPos;
            if (!editing.isEmpty()) {
                if (button == 0) clickEditor(mx - imageWidth / 2 + 108, my - imageHeight / 2 + 108);
                return true;
            }
            if (preview != null) { preview = null; return true; }
            if (!visibleAt(mx, my)) return super.mouseClicked(x, y, button);
            if (section == Page.SPACE) {
                if (waiting >= 0) return true;
                var row = node(mx, my);
                hoverWire = row == null ? badgeAt(worldX(mx), worldY(my)) : null;
                if (row!=null && folds.containsKey(row.pos())) {
                    expand(folds.get(row.pos()));
                    return true;
                }
                origin = row == null ? null : row.pos();
                draggingMaterial = null;
                if (button == 0 && row != null && worldY(my) >= nodes.get(origin).y+22) {
                    lastNode=null;
                    draggingMaterial=sampleAt(row,worldX(mx)-nodes.get(origin).x);
                    if (draggingMaterial==null) return true;
                    type=draggingMaterial.medium();
                    activeChannel=0;
                    selectedWires.clear();
                    drag=Drag.SEND;
                    update();
                    return true;
                }
                if (button == 0 && row != null && worldY(my) < nodes.get(origin).y) {
                    long time = net.minecraft.Util.getMillis();
                    if (origin.equals(lastNode) && time-lastClick < 300) {
                        preview=origin;
                        lastNode=null;
                        return true;
                    }
                    lastNode=origin;
                    lastClick=time;
                }
                startX = lastX = mx;
                startY = lastY = my;
                if (button != 0) drag = Drag.PAN;
                else if (row == null && hoverWire != null) edit(siblings(hoverWire));
                else if (row == null) drag = Drag.BOX;
                else {
                    selectedWires.clear();
                    var p = nodes.get(origin);
                    int offset = worldX(mx) - p.x;
                    if (worldY(my) > p.y && type.faces(row.faces()) != 0) {
                        if (Math.abs(offset) >= 40) {
                            if (compatible(row,offset>=0)) drag = offset < 0 ? Drag.RECEIVE : Drag.SEND;
                        }
                        else {
                            if (!group.contains(origin)) group.clear();
                            group.add(origin);
                            boolean output = offset >= 0;
                            if (activeChannel == 0) {
                                var port = output ? row.route().output(type) : row.route().input(type);
                                if (row.route().logistics() && port.channel() > 0) activeChannel = port.channel();
                                else minecraft.player.displayClientMessage(text("drag_port"), true);
                            } else {
                                boolean clear = group.stream().map(menu::row).allMatch(r -> r.route().logistics()
                                        && (output ? r.route().output(type) : r.route().input(type)).channel() == activeChannel);
                                applyChannel(output ? group : List.of(), output ? List.of() : group, clear ? 0 : activeChannel);
                            }
                            update();
                        }
                    } else {
                        if (!group.contains(origin) && !hasControlDown()) group.clear();
                        if (!group.add(origin) && hasControlDown()) group.remove(origin);
                        drag = Drag.MOVE;
                        update();
                    }
                }
                return true;
            }
            if (my < 40 || (my - 40) % 31 >= 28) return true;
            int index = (my - 40) / 31;
            int line = scroll * capacity + index;
            if (section == Page.LINES) {
                if (mx >= panel + 14 && mx < imageWidth - 14 - panel) return true;
                if (index >= capacity || line >= production.lines.size()) return true;
                var route = production.lines.get(line);
                pick((mx > imageWidth / 2 ? route.receivers : route.senders).members, route.medium, button == 1);
            } else if (index < capacity && line < production.faults.size()) {
                var fault = production.faults.get(line);
                pick(List.of(fault.row()), fault.medium(), button == 1);
            }
            return true;
        }

        @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
            if (drag == null) return true;
            int mx = (int) x - leftPos, my = (int) y - topPos;
            if (drag == Drag.PAN) {
                panX += mx - lastX;
                panY += my - lastY;
            } else if (drag == Drag.MOVE) {
                int moveX = worldX(mx) - worldX(lastX);
                int moveY = worldY(my) - worldY(lastY);
                for (var pos : group) {
                    var p = nodes.get(pos);
                    moveX = Math.clamp(moveX, Math.min(0, worldX(CANVAS + 2) + 56 - p.x), Math.max(0, worldX(imageWidth - 12) - 56 - p.x));
                    moveY = Math.clamp(moveY, Math.min(0, worldY(38) + 23 - p.y), Math.max(0, worldY(bottom - 2) - 27 - p.y));
                }
                for (var pos : group) {
                    var p = nodes.get(pos);
                    var moved=new Point(p.x+moveX,p.y+moveY);
                    nodes.put(pos,moved);
                    manual.put(pos,moved);
                    if (pinned.containsKey(pos)) pinned.put(pos,moved);
                }
                obstacles=null;
                paths.entrySet().removeIf(e -> group.contains(e.getKey().from()) || group.contains(e.getKey().to()));
            }
            lastX = mx;
            lastY = my;
            return true;
        }

        @Override public boolean mouseReleased(double x, double y, int button) {
            if (drag == null) return super.mouseReleased(x, y, button);
            int mx = (int) x - leftPos, my = (int) y - topPos;
            var hit = node(mx, my);
            if (hit!=null && folds.containsKey(hit.pos())) hit=null;
            if (drag == Drag.BOX) {
                if (!hasControlDown()) {
                    group.clear();
                    selectedWires.clear();
                }
                for (var e : nodes.entrySet()) {
                    if (folds.containsKey(e.getKey())) continue;
                    var point = e.getValue();
                    if (point.x >= worldX(Math.min(mx, startX)) && point.x <= worldX(Math.max(mx, startX))
                            && point.y >= worldY(Math.min(my, startY)) && point.y <= worldY(Math.max(my, startY))) group.add(e.getKey());
                }
                if (group.isEmpty()) {
                    boolean click = Math.abs(mx - startX) + Math.abs(my - startY) < 4;
                    selectWires(click ? startX : mx, click ? startY : my, click);
                } else selectedWires.clear();
                update();
            } else if (hit != null && drag == Drag.SEND) connect(origin, hit.pos());
            else if (hit != null && drag == Drag.RECEIVE) connect(hit.pos(), origin);
            else if (hit != null && drag == Drag.PAN && Math.abs(mx - startX) + Math.abs(my - startY) < 4)
                pick(List.of(hit), type, true);
            if (drag==Drag.MOVE) paths.clear();
            drag = null;
            draggingMaterial=null;
            return true;
        }

        @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
            if (preview != null) { yaw += vertical * 15; return true; }
            if (!editing.isEmpty() || drag != null) return true;
            int amount = (int) Math.signum(vertical);
            if (section == Page.SPACE) {
                int mx = (int) x - leftPos, my = (int) y - topPos;
                if (!visibleAt(mx, my)) return true;
                int wx = worldX(mx), wy = worldY(my);
                zoom = Math.clamp(zoom + amount * .125f, .375f, 1.75f);
                panX = mx - (imageWidth + CANVAS - 10) / 2 - Math.round(wx * zoom);
                panY = my - (bottom + 36) / 2 - Math.round(wy * zoom);
            } else step(-amount);
            return true;
        }

        @Override public boolean keyPressed(int key, int scan, int mods) {
            if (preview != null) { preview=null; return true; }
            if (!editing.isEmpty()) {
                if (key == GLFW.GLFW_KEY_ESCAPE) editing = List.of();
                return true;
            }
            if (section == Page.SPACE && hasControlDown()) {
                if (key == GLFW.GLFW_KEY_C) { copyNode(); return true; }
                if (key == GLFW.GLFW_KEY_V) { pasteNodes(); return true; }
            }
            if (section==Page.SPACE && drag==null) {
                if (key==GLFW.GLFW_KEY_B) { library(); return true; }
                if (key==GLFW.GLFW_KEY_P) {
                    for (var pos:group) if (pinned.remove(pos)==null) pinned.put(pos,nodes.get(pos));
                    return true;
                }
                if (key==GLFW.GLFW_KEY_F) {
                    focus=(focus+1)%4;
                    refreshFocus();
                    return true;
                }
                if (key==GLFW.GLFW_KEY_R) {
                    spatial=hasShiftDown();
                    manual.clear();
                    arrange();
                    return true;
                }
            }
            if (section == Page.SPACE && (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE)) {
                removeSelection();
                return true;
            }
            return super.keyPressed(key, scan, mods);
        }

        @Override public void onClose() {
            overview = null;
            dirty = true;
        }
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
