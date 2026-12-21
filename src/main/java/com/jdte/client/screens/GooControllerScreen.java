package com.jdte.client.screens;

import net.neoforged.neoforge.client.model.data.ModelData;
import com.jdte.JDTE;
import com.jdte.client.GooNetworkOverlay;
import com.jdte.client.screens.GooGraph.Point;
import com.jdte.client.GooNetworkOverlay.View;
import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
import com.jdte.common.blockentities.GooProfile.Material;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooRoute.Stock;
import com.jdte.common.containers.GooControllerContainer;
import com.jdte.common.network.data.GooNetworkPayload.Apply;
import com.jdte.client.screens.GooGraph.Bus;
import com.jdte.common.blockentities.GooTraffic;
import com.jdte.common.blockentities.GooControllerBE.Tune;
import com.jdte.common.network.data.GooNetworkPayload;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Slotless menu: keep inventory sidebars and recipe overlays out of the network editor. */
public final class GooControllerScreen extends Screen implements MenuAccess<GooControllerContainer> {
    private final GooControllerContainer menu;

    private static final ResourceLocation ATLAS = JDTE.id("textures/gui/goo_console.png");
    private static final int WHITE = 0xff353535, MUTED = 0xff5e5e5e, GREEN = 0xff2f6b2e, RED = 0xff9a2430;
    private static final int[] colors = {0xffdea83c, 0xffd43f49, 0xff4ba8e8, 0xffb074de};
    private static final int[] textColors = {0xff9c5e14, RED, 0xff1e6099, 0xff6d3399};
    private static final int TOP = 32, SIDE = 134, PANEL = 146;
    enum Skin { NORMAL, ACTIVE, HOVER, DISABLED, DARK, INSET, WARN }
    private enum Icon { PIN, ALL, EYE, CLOSE, EDIT, SEARCH, DOWN, LEFT, RIGHT, INPUT, OUTPUT, ROUTE, RANK, PLUS,
        ARRANGE, WARN, BOLT, TRASH, COPY, PASTE, FILTER, HUB, CHECK, LOCK }
    private enum Slice { PANEL, NODE, SELECTED, FAULT, HOVER, HUB, FRAME, WELL }
    private enum Drawer { CLOSED, SEARCH, FAULTS }
    private enum Field { NAME, ORDER, PRIORITY, SETS, COUNT }

    private record Link(GooWire wire, BlockPos pos, Bus bus, boolean out) {
        static Link direct(GooWire wire) { return new Link(wire, null, null, false); }
        Medium medium() { return wire == null ? bus.medium() : wire.medium(); }
        boolean touches(BlockPos p) { return wire == null ? pos.equals(p) : wire.from().equals(p) || wire.to().equals(p); }
    }
    private record Hit(Rect2i rect, Runnable click) {}
    private record Drag(BlockPos source, Bus hub, GooPorts.Port port, boolean out, Point start) {}
    private final List<Hit> hits = new ArrayList<>();
    private final Map<BlockPos, Point> nodes = new LinkedHashMap<>(), manual = new HashMap<>();
    private final Set<BlockPos> pinned = new HashSet<>();
    private final Map<Bus, Point> hubs = new LinkedHashMap<>(), movedHubs = new HashMap<>();
    private final Map<Link, GooGraph.Path> paths = new LinkedHashMap<>();
    private final Map<GooWire, Integer> indices = new HashMap<>();
    private GooGraph graph;
    private GooFaults faults;
    private Link link;
    private GooWire pendingWire;
    private Bus hub;
    private Drag drag;
    private Point box, press;
    private BlockPos moving, peek, preview, lastClick;
    private Bus movingHub;
    private long clickTime;
    private float yaw = 45, zoom = 1;
    private int panX, panY, mx, my, scroll, maxScroll, offset, contextX, contextY, focus;
    private int generation = -1, snapshots = -1, waiting = -1, noticeTicks;
    private boolean spatial, panning, context, moved, stockOpen;
    private Set<BlockPos> focused = Set.of();
    private Drawer drawer = Drawer.CLOSED;
    private Component tip, notice;
    private EditBox search, input;
    private Field field;
    private Rect2i filterButton;
    private int editRevision;
    private Runnable commit;
    private final List<Row> results = new ArrayList<>();
    private static final Direction[] FACES = Direction.values();
    private final Map<BlockPos, Component> deviceNames = new HashMap<>();
    private final Set<BlockPos> selected = new LinkedHashSet<>();
    private final Map<Material,String> materialNames = new HashMap<>();

    private String materialName(Material sample) {
        return materialNames.computeIfAbsent(sample, key -> switch (key.medium()) {
            case ITEM -> BuiltInRegistries.ITEM.get(key.id()).getDescription().getString();
            case FLUID -> BuiltInRegistries.FLUID.get(key.id()).getFluidType().getDescription().getString();
            case CHEMICAL -> Component.translatableWithFallback(key.id().toLanguageKey("chemical"),key.id().getPath()).getString();
            case ENERGY -> "FE";
        });
    }
    private BlockPos copiedNode;
    private GooRoute copiedRoute;
    private List<GooWire> copiedLinks = List.of();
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

    static Component text(String key, Object... args) {
        return Component.translatable("jdte.screen.goo." + key, args);
    }

    static Component label(Enum<?> value) { return text(value.name().toLowerCase(Locale.ROOT)); }

    private static void plate(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    public BlockPos peek() { return hasAltDown() ? peek : null; }

    private static void slice(GuiGraphics g, int x, int y, int w, int h, Slice skin) {
        int u = skin.ordinal() * 24;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            int dx = i == 0 ? 0 : i == 1 ? 6 : w - 6, dy = j == 0 ? 0 : j == 1 ? 6 : h - 6;
            g.blit(ATLAS, x + dx, y + dy, i == 1 ? w - 12 : 6, j == 1 ? h - 12 : 6,
                    u + (i == 2 ? 18 : i * 6), 192 + (j == 2 ? 18 : j * 6), i == 1 ? 12 : 6, j == 1 ? 12 : 6, 256, 256);
        }
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h) {
        slice(g, x, y, w, h, Slice.FRAME);
    }

    // Crop the middle of the strip so even narrow buttons keep a one-pixel bevel.
    static void tile(GuiGraphics g, int x, int y, int w, int h, Skin skin) {
        int v = skin.ordinal() * 20;
        g.blit(ATLAS, x, y, w - 2, h, 0, v, w - 2, 20, 256, 256);
        g.blit(ATLAS, x + w - 2, y, 2, h, 254, v, 2, 20, 256, 256);
    }


    private static void icon(GuiGraphics g, Icon icon, int x, int y) {
        g.blit(ATLAS, x, y, icon.ordinal() % 16 * 16, 144 + icon.ordinal() / 16 * 16, 16, 16, 256, 256);
    }

    private void centered(GuiGraphics g, Component message, int x, int y, int width, int color) {
        var fit = font.substrByWidth(message, width - 2);
        g.drawString(font, fit.getString(), x + (width - font.width(fit)) / 2, y, color, false);
    }

    private Component deviceName(Row row) {
        return deviceNames.computeIfAbsent(row.pos(), pos -> {
            var level = minecraft.level;
            if (level != null && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Nameable named
                    && level.getBlockState(pos).is(row.block())) {
                return named.getDisplayName();
            }
            // Some block translations need variant arguments supplied by the block item.
            var icon = row.block().asItem().getDefaultInstance();
            return icon.isEmpty() ? row.block().getName() : icon.getHoverName();
        });
    }


    private String displayName(Row row) {
        return row.label().alias().isEmpty() ? deviceName(row).getString() : row.label().alias();
    }

    private String shorten(String name, int width) {
        return font.width(name) <= width ? name : font.plainSubstrByWidth(name, width - font.width("…")) + "…";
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

    private final Map<BlockPos,GooPorts> ports = new HashMap<>();
    private final Map<Material,Integer> inks = new HashMap<>();

    private GooPorts ports(BlockPos pos) { return ports.getOrDefault(pos,GooPorts.EMPTY); }

    /** Rebuild the material ports. Returns true when a node changed height. */
    private boolean refreshPorts() {
        var outgoing = new HashMap<BlockPos,List<GooWire>>();
        var incoming = new HashMap<BlockPos,List<GooWire>>();
        for (var wire : menu.wires()) {
            outgoing.computeIfAbsent(wire.from(),k->new java.util.ArrayList<>()).add(wire);
            incoming.computeIfAbsent(wire.to(),k->new java.util.ArrayList<>()).add(wire);
        }
        boolean resized = false;
        ports.keySet().removeIf(pos -> menu.row(pos)==null);
        for (var row : menu.rows()) {
            var next = new GooPorts(row,outgoing.getOrDefault(row.pos(),List.of()),incoming.getOrDefault(row.pos(),List.of()));
            var old = ports.put(row.pos(),next);
            resized |= old==null || old.low()!=next.low();
        }
        return resized;
    }

    /** The colour of the material itself; a link without a single material keeps its medium colour. */
    private int ink(Material material, Medium medium) {
        if (material==null) return colors[medium.ordinal()];
        if (material.medium()==Medium.ENERGY) return colors[Medium.ENERGY.ordinal()];
        return inks.computeIfAbsent(new Material(material.medium(),material.id(),0), key -> {
            try {
                net.minecraft.client.renderer.texture.TextureAtlasSprite sprite;
                int tint = -1;
                if (key.medium()==Medium.ITEM) {
                    sprite = minecraft.getItemRenderer().getModel(BuiltInRegistries.ITEM.get(key.id()).getDefaultInstance(),
                            null,null,0).getParticleIcon(ModelData.EMPTY);
                } else {
                    ResourceLocation texture;
                    if (key.medium()==Medium.FLUID) {
                        var ext = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(BuiltInRegistries.FLUID.get(key.id()));
                        texture = ext.getStillTexture();
                        tint = ext.getTintColor();
                    } else {
                        var chemical = com.jdte.common.integrations.MekanismGooIntegration.icon(key.id());
                        texture = chemical.texture();
                        tint = chemical.tint();
                    }
                    if ((tint & 0xffffff)!=0xffffff) return GooPorts.legible(tint);
                    sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(texture);
                }
                var art = sprite;
                return GooPorts.legible(GooPorts.average(art.contents().width(),art.contents().height(),(x,y)->art.getPixelRGBA(0,x,y)));
            } catch (RuntimeException | LinkageError missing) {
                return colors[key.medium().ordinal()];
            }
        });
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
        int x=width/2, y=height/2;
        plate(g,0,0,width,height,0x90000000);
        frame(g,x-155,y-85,310,170);
        g.drawString(font,shorten(row.label().code()+" "+displayName(row),288),x-145,y-75,WHITE,false);
        g.drawString(font,row.pos().toShortString(),x-145,y-60,WHITE,false);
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
            var state=level.isLoaded(pos) ? level.getBlockState(pos) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            if (center && !state.is(row.block())) state=row.block().defaultBlockState();
            if (state.getRenderShape()!=net.minecraft.world.level.block.RenderShape.MODEL) continue;
            pose.pushPose();
            pose.translate(dx,center?.5:0,dz);
            minecraft.getBlockRenderer().renderSingleBlock(state,pose,g.bufferSource(),
                    net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        g.flush();
        pose.popPose();
        for (var m : Medium.values()) {
            int yy=y-52+m.ordinal()*27;
            g.drawString(font,label(m),x-28,yy,WHITE,false);
            g.drawString(font,shorten("→ "+sides(row,m,false),145),x+4,yy,textColors[2],false);
            g.drawString(font,shorten("← "+sides(row,m,true),145),x+4,yy+11,textColors[0],false);
        }
        centered(g,text("preview_keys"),x-150,y+64,300,WHITE);
    }


    @Override protected void init() {
        String query = search == null ? "" : search.getValue();
        search = new EditBox(font, 12, TOP + 9, SIDE - 24, 16, text("find"));
        search.setHint(text("find"));
        search.setResponder(s -> { offset = 0; filter(); });
        search.setValue(query);
        input = new EditBox(font, 0, 0, PANEL - 42, 17, Component.empty());
        field = null;
        context = false;
    }

    private void filter() {
        results.clear();
        var query = search.getValue().strip().toLowerCase(Locale.ROOT);
        for (var row : menu.rows()) {
            if (query.isEmpty() || (row.label().code() + " " + displayName(row) + " " + deviceName(row).getString()
                    + " " + BuiltInRegistries.BLOCK.getKey(row.block()) + " " + row.pos().toShortString()).toLowerCase(Locale.ROOT).contains(query)
                    || row.profile().samples().stream().anyMatch(m -> materialName(m).toLowerCase(Locale.ROOT).contains(query))) results.add(row);
        }
    }

    private void refresh() {
        if (generation == menu.updates()) return;
        hits.clear();
        generation = menu.updates();
        if (waiting != menu.snapshots()) waiting = -1;
        boolean full = snapshots != menu.snapshots();
        snapshots = menu.snapshots();
        if (full) {
            deviceNames.clear();
            selected.removeIf(p -> menu.row(p) == null);
            manual.keySet().removeIf(p -> menu.row(p) == null);
            pinned.retainAll(manual.keySet());
            if (preview != null && menu.row(preview) == null) preview = null;
            if (field != null && editRevision != menu.revision()) stopEdit();
            if (drag != null && (drag.source != null && menu.row(drag.source)==null
                    || drag.hub != null && !hubs.containsKey(drag.hub))) drag=null;
            graph = new GooGraph(menu.rows(), menu.wires());
            indices.clear();
            for (int i = 0; i < menu.wires().size(); i++) indices.put(menu.wires().get(i), i);
            if (pendingWire != null) {
                resetSelection();
                link = Link.direct(pendingWire);
                pendingWire = null;
            }
            if (link != null && link.wire != null) {
                var old = link.wire;
                link = menu.wires().stream().filter(old::samePair).findFirst().map(Link::direct).orElse(null);
            }

            GooNetworkOverlay.refresh(menu);
        }
        faults = new GooFaults(menu.rows(), menu.wires(), menu::rate);
        filter();
        boolean first = nodes.isEmpty();
        if (refreshPorts() || full) place();
        if (full && focus != 0) updateFocus();
        if (first && !nodes.isEmpty()) {
            fit();
            if (menu.inspect() != null && nodes.containsKey(menu.inspect())) select(menu.inspect(), true);
        }
    }

    private void place() {
        var layout = graph.layout(spatial, p -> ports(p).low());
        nodes.clear();
        nodes.putAll(layout.devices());
        nodes.putAll(manual);
        hubs.clear();
        hubs.putAll(layout.hubs());
        movedHubs.keySet().retainAll(hubs.keySet());
        hubs.putAll(movedHubs);
        if (!hubs.containsKey(hub)) hub = null;
        paths.clear();
        var obstacles = new GooGraph.Obstacles(nodes, p -> ports(p).low(), hubs.values());
        record Pair(BlockPos from, BlockPos to) {}
        var lanes = new HashMap<Pair, Integer>();
        for (var wire : menu.wires()) {
            if (!nodes.containsKey(wire.from()) || !nodes.containsKey(wire.to())) continue;
            int lane = lanes.merge(new Pair(wire.from(), wire.to()), 1, Integer::sum) - 1;
            paths.put(Link.direct(wire), GooGraph.route(anchor(wire.from(), ports(wire.from()).exit(wire)),
                    anchor(wire.to(), ports(wire.to()).entry(wire)), obstacles, lane == 0 ? 1 : lane == 1 ? 4 : lane + 4));
        }
        for (var row : menu.rows()) if (row.route().logistics()) {
            for (var medium : Medium.values()) {
                addBranch(row, medium, true, obstacles);
                addBranch(row, medium, false, obstacles);
            }
        }
        if (link != null && !paths.containsKey(link)) link = null;
    }

    private GooGraph.Anchor anchor(BlockPos pos, int row) {
        return new GooGraph.Anchor(nodes.get(pos), GooPorts.dy(row), ports(pos).low());
    }

    private void addBranch(Row row, Medium medium, boolean out, GooGraph.Obstacles obstacles) {
        int number = (out ? row.route().output(medium) : row.route().input(medium)).channel();
        if (number == 0) return;
        var bus = new Bus(medium, number);
        var a = anchor(row.pos(), ports(row.pos()).medium(medium));
        var b = new GooGraph.Anchor(hubs.get(bus), 0, 23, 50);
        paths.put(new Link(null, row.pos(), bus, out), GooGraph.route(out ? a : b, out ? b : a, obstacles, medium.ordinal()));
    }

    private int left() { return drawer == Drawer.CLOSED ? 5 : SIDE; }
    private int right() { return width - (selected.isEmpty() && hub == null && link == null ? 5 : PANEL); }
    private int bottom() { return height - 20; }
    private int cx() { return (left() + right()) / 2 + panX; }
    private int cy() { return (TOP + bottom()) / 2 + panY; }
    private int wx(int x) { return Math.round((x - cx()) / zoom); }
    private int wy(int y) { return Math.round((y - cy()) / zoom); }
    private boolean canvas(int x, int y) { return x >= left() && x < right() && y >= TOP && y < bottom(); }

    private void fit() {
        int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y0 = x0, y1 = x1;
        for (var e : nodes.entrySet()) {
            Point p = e.getValue();
            x0 = Math.min(x0, p.x); x1 = Math.max(x1, p.x);
            y0 = Math.min(y0, p.y - 24); y1 = Math.max(y1, p.y + ports(e.getKey()).low());
        }
        for (var p : hubs.values()) {
            x0 = Math.min(x0, p.x); x1 = Math.max(x1, p.x);
            y0 = Math.min(y0, p.y - 24); y1 = Math.max(y1, p.y + 24);
        }
        if (nodes.isEmpty()) return;
        zoom = Math.clamp(Math.min((right() - left() - 12f) / (x1 - x0 + 116),
                (bottom() - TOP - 12f) / (y1 - y0 + 48)), .35f, 1f);
        panX = -Math.round((x0 + x1) * zoom / 2);
        panY = -Math.round((y0 + y1) * zoom / 2);
    }

    private void arrange() {
        spatial = hasShiftDown();
        manual.keySet().retainAll(pinned);
        movedHubs.clear();
        place();
        fit();
    }

    private void center(Point p) {
        zoom = 1;
        panX = -p.x;
        panY = -p.y;
    }

    private void resetSelection() {
        link = null;
        hub = null;
        selected.clear();
        scroll = 0;
        stockOpen = false;
        stopEdit();
    }

    private void select(BlockPos pos, boolean locate) {
        resetSelection();
        selected.add(pos);
        if (locate) {
            if (width < 490) { drawer = Drawer.CLOSED; search.setFocused(false); }
            center(nodes.get(pos));
        }
    }

    private void updateFocus() {
        focused = switch (focus) {
            case 1, 2 -> graph.walk(selected, focus == 2);
            case 3 -> {
                var near = new HashSet<>(selected);
                var buses = new HashSet<Bus>();
                for (var edge : paths.keySet()) if (related(edge, selected)) {
                    if (edge.bus != null) buses.add(edge.bus);
                    else { near.add(edge.wire.from()); near.add(edge.wire.to()); }
                }
                for (var edge : paths.keySet()) if (buses.contains(edge.bus)) near.add(edge.pos);
                yield near;
            }
            default -> Set.of();
        };
    }

    private boolean related(Link edge, Set<BlockPos> group) {
        return edge.wire == null ? group.contains(edge.pos) : group.contains(edge.wire.from()) || group.contains(edge.wire.to());
    }

    private BlockPos node(int x, int y) {
        for (var e : nodes.entrySet()) {
            Point p = e.getValue();
            if (Math.abs(p.x - x) <= 56 && y >= p.y - 23 && y <= p.y + ports(e.getKey()).low() + 2) return e.getKey();
        }
        return null;
    }

    private Bus busAt(int x, int y) {
        for (var e : hubs.entrySet()) if (Math.abs(e.getValue().x - x) <= 56 && Math.abs(e.getValue().y - y) < 22) return e.getKey();
        return null;
    }

    private Link linkAt(int x, int y) {
        Link closest = null;
        int distance = Math.max(4, Math.round(4 / zoom));
        for (var e : paths.entrySet()) {
            var points = e.getValue().points();
            for (int i = 1; i < points.size(); i++) {
                Point a = points.get(i - 1), b = points.get(i);
                int d = Math.max(0, Math.max(Math.min(a.x,b.x) - x, x - Math.max(a.x,b.x)))
                        + Math.max(0, Math.max(Math.min(a.y,b.y) - y, y - Math.max(a.y,b.y)));
                if (d < distance) { distance = d; closest = e.getKey(); }
            }
        }
        return closest;
    }

    private GooFaults.Fault fault(Link edge) {
        return edge.wire == null ? faults.on(edge.pos, edge.medium(), edge.bus.channel()) : faults.on(edge.wire);
    }

    private String reason(GooFaults.Fault issue) { return text("fault_" + issue.key()).getString(); }
    private String busName(Bus bus) { return text("hub", label(bus.medium()), bus.channel()).getString(); }
    private String code(BlockPos p) { return menu.row(p).label().code(); }
    private String endpoints(Link edge) {
        if (edge.wire != null) return code(edge.wire.from()) + " → " + code(edge.wire.to());
        return edge.out ? code(edge.pos) + " → " + busName(edge.bus) : busName(edge.bus) + " → " + code(edge.pos);
    }

    private static int blend(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xff000000 | Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
    }

    private void line(GuiGraphics g, Point a, Point b, int color, int size) {
        g.fill(Math.min(a.x,b.x) - size, Math.min(a.y,b.y) - size, Math.max(a.x,b.x) + size + 1, Math.max(a.y,b.y) + size + 1, color);
    }

    private void drawPipe(GuiGraphics g, List<Point> pts, int casing, int body, int sheen, int size, boolean active, boolean pulse, boolean fault) {
        int outer = size + 1;
        // Rounded casing: omit outer diagonal corner pixels naturally so every bend is beveled cleanly.
        for (int i = 1; i < pts.size(); i++) {
            Point a = pts.get(i - 1), b = pts.get(i);
            int minX = Math.min(a.x, b.x), maxX = Math.max(a.x, b.x);
            int minY = Math.min(a.y, b.y), maxY = Math.max(a.y, b.y);
            if (a.y == b.y) {
                g.fill(minX - size, a.y - outer, maxX + size + 1, a.y + outer + 1, casing);
                g.fill(minX - outer, a.y - size, maxX + outer + 1, a.y + size + 1, casing);
            } else {
                g.fill(a.x - outer, minY - size, a.x + outer + 1, maxY + size + 1, casing);
                g.fill(a.x - size, minY - outer, a.x + size + 1, maxY + outer + 1, casing);
            }
        }
        for (int i = 1; i < pts.size(); i++) line(g, pts.get(i - 1), pts.get(i), body, size);
        // Crisp 1px top/left metallic sheen along each segment for an insulated JDT conduit look.
        if (sheen != 0) for (int i = 1; i < pts.size(); i++) {
            Point a = pts.get(i - 1), b = pts.get(i);
            if (a.y == b.y) g.fill(Math.min(a.x, b.x), a.y - size, Math.max(a.x, b.x) + 1, a.y - size + 1, sheen);
            else g.fill(a.x - size, Math.min(a.y, b.y), a.x - size + 1, Math.max(a.y, b.y) + 1, sheen);
        }
        if (!pulse) return;
        double total = 0;
        for (int i = 1; i < pts.size(); i++) total += Math.abs(pts.get(i).x - pts.get(i - 1).x) + Math.abs(pts.get(i).y - pts.get(i - 1).y);
        if (total < 12) return;
        int spacing = active ? 28 : 42;
        double phase = (net.minecraft.Util.getMillis() * (fault ? 0.025 : 0.045)) % spacing;
        int bead = fault ? 0xffffd2c8 : blend(body, 0xffffff, 0.78f);
        double walked = 0;
        for (int i = 1; i < pts.size(); i++) {
            Point a = pts.get(i - 1), b = pts.get(i);
            int len = Math.abs(b.x - a.x) + Math.abs(b.y - a.y);
            if (len == 0) continue;
            int sx = Integer.signum(b.x - a.x), sy = Integer.signum(b.y - a.y);
            for (double d = phase; d < walked + len; d += spacing) {
                if (d < walked) continue;
                int dist = (int) Math.round(d - walked);
                int px = a.x + sx * dist, py = a.y + sy * dist;
                int r = active ? 1 : 0;
                g.fill(px - r, py - r, px + r + 1, py + r + 1, bead);
            }
            walked += len;
        }
    }

    private void drawBadge(GuiGraphics g, List<Point> pts, Point p, int color, boolean selected, GooFaults.Fault fault) {
        int rim = selected ? 0xffffffff : 0xff2e2b2b;
        // Rounded 11x11 diamond-corner badge so it reads as a sleek valve/marker instead of a blocky square.
        plate(g, p.x - 4, p.y - 5, 9, 11, rim);
        plate(g, p.x - 5, p.y - 4, 11, 9, rim);
        plate(g, p.x - 3, p.y - 4, 7, 9, color);
        plate(g, p.x - 4, p.y - 3, 9, 7, color);
        if (fault != null) {
            g.drawString(font, "!", p.x - 1, p.y - 4, 0xffffffff, false);
            return;
        }
        int dx = 1, dy = 0;
        int best = Integer.MAX_VALUE;
        for (int i = 1; i < pts.size(); i++) {
            Point a = pts.get(i - 1), b = pts.get(i);
            int dist = Math.max(0, Math.max(Math.min(a.x, b.x) - p.x, p.x - Math.max(a.x, b.x)))
                    + Math.max(0, Math.max(Math.min(a.y, b.y) - p.y, p.y - Math.max(a.y, b.y)));
            if (dist < best && (a.x != b.x || a.y != b.y)) {
                best = dist;
                dx = Integer.signum(b.x - a.x);
                dy = Integer.signum(b.y - a.y);
            }
        }
        int ink = 0xff232526;
        if (dx > 0) for (int i = 0; i < 4; i++) plate(g, p.x - 1 + i, p.y - 3 + i, 1, 7 - i * 2, ink);
        else if (dx < 0) for (int i = 0; i < 4; i++) plate(g, p.x + 2 - i, p.y - 3 + i, 1, 7 - i * 2, ink);
        else if (dy > 0) for (int i = 0; i < 4; i++) plate(g, p.x - 3 + i, p.y - 1 + i, 7 - i * 2, 1, ink);
        else for (int i = 0; i < 4; i++) plate(g, p.x - 3 + i, p.y + 2 - i, 7 - i * 2, 1, ink);
    }

    private void connector(GuiGraphics g, int x, int y, int color) {
        g.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1);
        g.blit(ATLAS, x - 4, y - 4, 64, 176, 8, 8, 256, 256);
        g.setColor(1, 1, 1, 1);
    }

    private void drawLinks(GuiGraphics g, Link hover) {
        boolean focusing = drag != null || !selected.isEmpty() || link != null || hub != null || hover != null || peek != null;
        // Three strict Z-passes so dimmed wires never cut across normal or active/hovered conduits.
        var dimList = new ArrayList<Map.Entry<Link, GooGraph.Path>>();
        var normalList = new ArrayList<Map.Entry<Link, GooGraph.Path>>();
        var activeList = new ArrayList<Map.Entry<Link, GooGraph.Path>>();
        for (var e : paths.entrySet()) {
            Link edge = e.getKey();
            boolean active = edge.equals(hover) || edge.equals(link) || hub != null && hub.equals(edge.bus)
                    || peek != null && edge.touches(peek) || related(edge, selected);
            if (active) activeList.add(e);
            else if (focusing) dimList.add(e);
            else normalList.add(e);
        }
        for (var e : dimList) {
            Link edge = e.getKey();
            int base = fault(edge) != null ? colors[Medium.ENERGY.ordinal()] : ink(edge.wire == null ? null : GooPorts.material(edge.wire), edge.medium());
            int muted = blend(base, 0x5d5f60, 0.72f);
            drawPipe(g, e.getValue().points(), 0x55363839, muted, 0, zoom < .7f ? 1 : 0, false, false, false);
        }
        for (var e : normalList) {
            Link edge = e.getKey();
            var fault = fault(edge);
            int color = fault != null ? colors[Medium.ENERGY.ordinal()] : ink(edge.wire == null ? null : GooPorts.material(edge.wire), edge.medium());
            int sheen = blend(color, 0xffffff, 0.42f);
            int casing = blend(color, 0x1e2022, 0.72f);
            drawPipe(g, e.getValue().points(), casing, color, sheen, zoom < .75f ? 1 : 0, false, fault != null, fault != null);
        }
        for (var e : normalList) {
            Link edge = e.getKey();
            var fault = fault(edge);
            int color = fault != null ? colors[Medium.ENERGY.ordinal()] : ink(edge.wire == null ? null : GooPorts.material(edge.wire), edge.medium());
            drawBadge(g, e.getValue().points(), e.getValue().badge(), color, false, fault);
        }
        for (var e : activeList) {
            Link edge = e.getKey();
            var fault = fault(edge);
            int color = fault != null ? colors[Medium.ENERGY.ordinal()] : ink(edge.wire == null ? null : GooPorts.material(edge.wire), edge.medium());
            int sheen = blend(color, 0xffffff, 0.58f);
            int casing = 0xff222526;
            drawPipe(g, e.getValue().points(), casing, color, sheen, 1, true, true, fault != null);
            if (edge.equals(hover)) tip = Component.literal(endpoints(edge) + " · " + (fault == null ? rate(edge) : reason(fault)));
        }
        for (var e : activeList) {
            Link edge = e.getKey();
            var fault = fault(edge);
            int color = fault != null ? colors[Medium.ENERGY.ordinal()] : ink(edge.wire == null ? null : GooPorts.material(edge.wire), edge.medium());
            drawBadge(g, e.getValue().points(), e.getValue().badge(), color, edge.equals(link), fault);
        }
    }

    private boolean accepts(BlockPos pos, Medium type, boolean out) {
        var row = menu.row(pos);
        return row != null && row.profile().allowed(type, row.faces(), out) != 0;
    }

    private void drawNode(GuiGraphics g, Row row, Point p) {
        var pos = row.pos();
        var list = ports(pos);
        int x = p.x - 50, y = p.y - 22;
        if (p.x + 56 < wx(left()) || x - 6 > wx(right()) || y > wy(bottom()) || p.y + list.low() < wy(TOP)) return;
        boolean bad = !faults.at(pos).isEmpty(), over = pos.equals(peek);
        boolean active = selected.contains(pos) || link != null && link.touches(pos);
        boolean dim = drag != null && !pos.equals(drag.source) && !accepts(pos, drag.port.medium(), !drag.out)
                || !focused.isEmpty() && !focused.contains(pos) && !active;
        slice(g,x,y,100,list.low()+22,active ? Slice.SELECTED : over ? Slice.HOVER : bad ? Slice.FAULT : Slice.NODE);
        int accent = row.label().color() > 0 ? 0xff000000 | GooNetworkOverlay.dye(row.label().color()) : row.moving() ? GREEN : MUTED;
        plate(g,x+3,y+4,2,14,accent);
        g.renderItem(row.block().asItem().getDefaultInstance(),x+6,y+3);
        int end = bad || pinned.contains(pos) ? 80 : 96;
        int numberX = end - font.width(code(pos));
        g.drawString(font,shorten(displayName(row),numberX-27),x+24,y+7,WHITE,false);
        g.drawString(font,code(pos),x+numberX,y+7,active ? GREEN : MUTED,false);
        if (bad || pinned.contains(pos)) icon(g,bad ? Icon.WARN : Icon.LOCK,x+81,y+3);
        if (over) tip = Component.literal(code(pos)+" "+displayName(row)+" · "+pos.toShortString()
                + (bad ? " · "+reason(faults.at(pos).getFirst()) : text("node_help").getString()));
        for (int i=0;i<list.rows.size();i++) {
            var port = list.rows.get(i);
            int py = p.y + GooPorts.dy(i);
            boolean compatible = drag == null || port.medium() == drag.port.medium() && (drag.out ? port.in() : port.out());
            int color = compatible ? ink(port.material(),port.medium()) : 0xff7a7a7a;
            boolean hot = over && Math.abs(wy(my)-py) < 7;
            plate(g,x+3,py-7,94,14,hot && compatible ? 0xffb8dfa8 : i%2==0 ? 0xffc6c6c6 : 0xffbababa);
            if (port.material()==null) g.blit(ATLAS,x+8,py-5,12*port.medium().ordinal(),176,10,10,256,256);
            else {
                g.pose().pushPose();
                g.pose().translate(x+7,py-6,0);
                g.pose().scale(.75f,.75f,1);
                materialIcon(g,port.material(),0,0);
                g.pose().popPose();
            }
            String name = port.material()==null ? label(port.medium()).getString() : materialName(port.material());
            g.drawString(font,shorten(name,69),x+22,py-4,compatible ? WHITE : MUTED,false);
            if (port.in()) connector(g,x,py,drag == null || drag.out ? color : 0xff7a7a7a);
            if (port.out()) connector(g,x+100,py,drag == null || !drag.out ? color : 0xff7a7a7a);
            if (!compatible) plate(g,x+3,py-7,94,14,0x998b8b8b);
            if (hot) tip = text("directions",name,sides(row,port.medium(),false),sides(row,port.medium(),true));
        }
        if (dim) plate(g,x,y,100,list.low()+22,0x996a6a6a);
    }

    private void drawCanvas(GuiGraphics g) {
        int x = wx(mx), y = wy(my);
        peek = canvas(mx,my) && !context ? node(x,y) : null;
        Link hover = peek == null && canvas(mx,my) && !context && busAt(x,y)==null ? linkAt(x,y) : null;
        g.enableScissor(left(),TOP,right(),bottom());
        g.pose().pushPose();
        g.pose().translate(cx(),cy(),0);
        g.pose().scale(zoom,zoom,1);
        int pitch = zoom < .7 ? 64 : 32;
        for (int i = wx(left())/pitch*pitch;i < wx(right());i+=pitch)
            for (int j = wy(TOP)/pitch*pitch;j < wy(bottom());j+=pitch) plate(g,i,j,2,2,0xff595959);
        drawLinks(g,hover);
        for (var e : nodes.entrySet()) drawNode(g,menu.row(e.getKey()),e.getValue());
        for (var e : hubs.entrySet()) {
            var bus = e.getKey();
            var p = e.getValue();
            int color = colors[bus.medium().ordinal()];
            slice(g,p.x-50,p.y-19,100,38,bus.equals(hub) ? Slice.SELECTED : Slice.PANEL);
            icon(g,Icon.HUB,p.x-42,p.y-8);
            centered(g,Component.literal(busName(bus)),p.x-25,p.y-4,68,textColors[bus.medium().ordinal()]);
            plate(g,p.x-42,p.y+12,84,1,color);
            connector(g,p.x-50,p.y,color);
            connector(g,p.x+50,p.y,color);
            if (drag!=null && drag.port.medium()!=bus.medium()) plate(g,p.x-50,p.y-19,100,38,0x996a6a6a);
        }
        if (drag != null) {
            Point mid = new Point((drag.start.x+x)/2,drag.start.y), end = new Point(mid.x,y);
            int color = ink(drag.port.material(),drag.port.medium());
            drawPipe(g, List.of(drag.start, mid, end, new Point(x, y)), 0xff222526, color, blend(color, 0xffffff, 0.55f), 1, true, true, false);
            tip = null;
        }
        if (box != null) g.fill(box.x,box.y,x,y,0x444e8f46);
        g.pose().popPose();
        g.disableScissor();
        if (nodes.isEmpty()) centered(g,text("empty"),left(),cy(),right()-left(),0xffe6e6e6);
    }

    private void button(GuiGraphics g, int x, int y, int w, Icon glyph, Component name, boolean active, Runnable action) {
        var rect = new Rect2i(x,y,w,18);
        boolean hover = rect.contains(mx,my);
        if (action != null) hits.add(new Hit(rect, action));
        tile(g,x,y,w,18,action == null ? Skin.DISABLED : hover ? Skin.HOVER : active ? Skin.ACTIVE : Skin.NORMAL);
        if (glyph != null) icon(g,glyph,x+2,y+1);
        int pad = glyph == null ? 0 : 18;
        if (w-pad>6) centered(g,name,x+pad,y+5,w-pad,action==null ? MUTED : WHITE);
        if (hover) tip = name;
    }

    private void open(Drawer next) {
        drawer = drawer == next ? Drawer.CLOSED : next;
        if (drawer != Drawer.CLOSED && width < 490) resetSelection();
        offset = 0;
        search.setFocused(drawer == Drawer.SEARCH);
    }

    private void drawBar(GuiGraphics g) {
        g.blit(ATLAS,6,4,0,224,24,24,256,256);
        int end = width - 6;
        button(g,end-20,7,20,Icon.CLOSE,Component.translatable("gui.close"),false,this::onClose);
        button(g,end-96,7,74,Icon.WARN,text("faults",faults.list.size()),drawer==Drawer.FAULTS,()->open(Drawer.FAULTS));
        button(g,end-159,7,61,Icon.ARRANGE,text(spatial?"spatial":"arrange"),false,this::arrange);
        button(g,end-181,7,20,Icon.SEARCH,text("find"),drawer==Drawer.SEARCH,()->open(Drawer.SEARCH));
        int available = end-220;
        g.drawString(font,shorten(title.getString(),available),35,7,WHITE,false);
        g.drawString(font,shorten(label(menu.status()).getString()+" · "+menu.rows().size(),available),35,18,
                menu.status()==GooControllerBE.Status.ONLINE ? GREEN : RED,false);
        String hint = noticeTicks>0 ? notice.getString() : drag!=null ? text("drag_hint").getString()
                : focus>0 ? text("focus_"+focus).getString() : text("pan").getString();
        g.drawString(font,shorten(hint,width-126),9,bottom()+6,noticeTicks>0 ? GREEN : MUTED,false);
        button(g,width-115,bottom(),90,Icon.BOLT,label(menu.signal()),false,()->minecraft.gameMode.handleInventoryButtonClick(
                menu.containerId,(menu.signal().ordinal()+1)%GooControllerBE.Signal.values().length));
        button(g,width-24,bottom(),20,Icon.PIN,text("center"),false,this::fit);
    }

    private void drawDrawer(GuiGraphics g, float partial) {
        if (drawer == Drawer.CLOSED) return;
        slice(g,4,TOP,SIDE-7,bottom()-TOP,Slice.PANEL);
        boolean issues = drawer == Drawer.FAULTS;
        if (issues) centered(g,text("faults",faults.list.size()),8,TOP+12,SIDE-16,RED);
        else search.render(g,mx,my,partial);
        int count = issues ? faults.list.size() : results.size();
        int room = (bottom()-TOP-58)/26;
        offset = Math.clamp(offset,0,Math.max(0,count-room));
        if (count==0) centered(g,text(issues?"healthy":"none"),8,TOP+40,SIDE-16,MUTED);
        for (int i=offset;i<Math.min(count,offset+room);i++) {
            var fault = issues ? faults.list.get(i) : null;
            var row = issues ? fault.row() : results.get(i);
            int y = TOP+30+(i-offset)*26;
            var rect = new Rect2i(9,y,SIDE-20,25);
            boolean hot = rect.contains(mx,my);
            tile(g,9,y,SIDE-20,25,hot ? Skin.HOVER : selected.contains(row.pos()) ? Skin.ACTIVE : Skin.DARK);
            g.drawString(font,shorten(row.label().code()+" "+displayName(row),SIDE-28),13,y+3,WHITE,false);
            String info = issues ? label(fault.medium()).getString()+" · "+reason(fault) : row.pos().toShortString();
            g.drawString(font,shorten(info,SIDE-28),13,y+14,issues ? RED : MUTED,false);
            if (hot) tip = Component.literal(info);
            hits.add(new Hit(rect,()->{
                select(row.pos(),true);
                if (issues) for (var edge : paths.keySet()) {
                    if (fault.wire()!=null ? fault.wire().equals(edge.wire)
                            : edge.bus!=null && edge.pos.equals(row.pos()) && edge.medium()==fault.medium() && edge.bus.channel()==fault.channel()) {
                        selected.clear();
                        link=edge;
                        break;
                    }
                }
            }));
        }
        if (issues) button(g,9,bottom()-24,SIDE-20,Icon.CLOSE,text("back_canvas"),false,()->open(drawer));
        else {
            button(g,9,bottom()-24,36,Icon.ALL,text("select"),false,this::selectAll);
            button(g,47,bottom()-24,SIDE-58,Icon.PLUS,text("recover_nodes",menu.removedNodes().size()),false,
                    menu.removedNodes().isEmpty()?null:()->nodes(true,null));
        }
    }

    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        refresh();
        mx=x; my=y;
        hits.clear();
        tip=null;
        filterButton=null;
        frame(g,0,0,width,height);
        slice(g,4,TOP,width-8,bottom()-TOP,Slice.WELL);
        drawCanvas(g);
        drawBar(g);
        drawDrawer(g,partial);
        if (right()<width-5) drawPanel(g,partial);
        if (context || preview!=null) {
            tip=null;
            hits.clear();
            g.pose().pushPose();
            g.pose().translate(0,0,250);
            if (preview!=null) drawPreview(g,menu.row(preview));
            else drawContext(g);
            g.pose().popPose();
        }
        if (tip!=null && !panning && moving==null && movingHub==null && box==null)
            g.renderTooltip(font,tip,mx,my);
    }

    @Override public void tick() {
        if (noticeTicks>0) noticeTicks--;
    }

    private void message(String key) {
        notice=text(key);
        noticeTicks=55;
    }

    private void send(CustomPacketPayload packet) {
        if (waiting>=0 || menu.revision()<0) { message("pending"); return; }
        waiting=menu.snapshots();
        PacketDistributor.sendToServer(packet);
    }

    private void tune(Tune setting, int value) {
        send(new GooNetworkPayload.Tune(menu.containerId,menu.revision(),List.copyOf(selected),setting,value));
    }

    private void apply(Row row, GooRoute route, boolean inherit) {
        send(new Apply(menu.containerId,menu.revision(),List.of(row.pos()),route,inherit));
    }

    private void nodes(boolean restore, BlockPos source) {
        var positions = restore ? menu.removedNodes() : List.copyOf(selected);
        if (!positions.isEmpty()) send(new GooNetworkPayload.Nodes(menu.containerId,menu.revision(),positions,restore,source));
    }

    private void copy() {
        if (selected.size()!=1) return;
        copiedNode=selected.iterator().next();
        copiedRoute=menu.row(copiedNode).route();
        copiedLinks=menu.wires().stream().filter(w->w.from().equals(copiedNode)||w.to().equals(copiedNode)).toList();
        message("copied");
    }

    private void paste() {
        if (copiedNode==null || selected.isEmpty() || selected.contains(copiedNode)) return;
        if (menu.row(copiedNode)==null || !menu.row(copiedNode).route().equals(copiedRoute)
                || !copiedLinks.equals(menu.wires().stream().filter(w->w.from().equals(copiedNode)||w.to().equals(copiedNode)).toList())) {
            message("copy_changed");
            return;
        }
        nodes(false,copiedNode);
    }

    private void channel(List<BlockPos> targets, Medium medium, boolean out, int number) {
        send(new GooNetworkPayload.Channel(menu.containerId,menu.revision(),targets,medium,out ? targets.size() : 0,number));
    }

    private void connect(List<GooWire> wires, boolean remove) {
        if (!wires.isEmpty()) send(new GooNetworkPayload.Connect(menu.containerId,menu.revision(),wires,remove,wires.size()>1));
    }

    private void delete() {
        if (link==null) nodes(false,null);
        else if (link.wire!=null) connect(List.of(link.wire),true);
        else channel(List.of(link.pos),link.medium(),link.out,0);
    }

    private void drawContext(GuiGraphics g) {
        int x=contextX, y=contextY;
        slice(g,x-3,y-3,116,link==null?86:25,Slice.PANEL);
        if (link!=null) {
            button(g,x,y,110,Icon.TRASH,text("cut_wire"),false,this::delete);
        } else if (!selected.isEmpty()) {
            button(g,x,y,110,Icon.COPY,text("copy"),false,selected.size()==1?this::copy:null);
            button(g,x,y+20,110,Icon.PASTE,text("paste"),false,copiedNode!=null&&!selected.contains(copiedNode)?this::paste:null);
            button(g,x,y+40,110,Icon.LOCK,text("pin"),false,this::pin);
            button(g,x,y+60,110,Icon.TRASH,text("remove_nodes"),false,this::delete);
        } else {
            button(g,x,y,110,Icon.ALL,text("highlight"),false,()->overlay(View.ALL));
            button(g,x,y+20,110,Icon.EYE,text("network"),false,()->overlay(View.NETWORK));
            button(g,x,y+40,110,Icon.CLOSE,text("hide"),false,()->overlay(View.OFF));
            button(g,x,y+60,110,Icon.PLUS,text("recover_nodes",menu.removedNodes().size()),false,
                    menu.removedNodes().isEmpty()?null:()->nodes(true,null));
        }
    }

    private void overlay(View view) {
        GooNetworkOverlay.show(menu,view,Set.copyOf(selected),Medium.ITEM);
    }

    private int py;
    private void caption(GuiGraphics g, String name, int color) {
        if (py>=TOP && py+14<=bottom()) {
            g.drawString(font,shorten(name,PANEL-22),right()+10,py+3,color,false);
            if (mx>=right() && my>=py && my<py+14 && font.width(name)>PANEL-22) tip=Component.literal(name);
        }
        py+=15;
    }

    private void action(GuiGraphics g, Icon icon, Component name, boolean active, Runnable click) {
        if (py>=TOP && py+18<=bottom()) button(g,right()+8,py,PANEL-20,icon,name,active,click);
        py+=20;
    }

    private String rate(Link edge) {
        int index = edge.wire==null ? GooTraffic.channel(edge.medium(),edge.bus.channel()) : GooTraffic.direct(indices.get(edge.wire));
        return rate(edge.medium(),menu.rate(index));
    }

    private String rate(Medium medium, long count) {
        return text("rate_"+medium.name().toLowerCase(Locale.ROOT),Math.max(0,count)).getString();
    }

    private void drawPanel(GuiGraphics g, float partial) {
        slice(g,right()+1,TOP,PANEL-5,bottom()-TOP,Slice.PANEL);
        py=TOP+7-scroll;
        if (link!=null) drawLinkPanel(g,link);
        else if (hub!=null) drawBusPanel(g,hub);
        else drawDevicePanel(g,menu.row(selected.iterator().next()));
        maxScroll=Math.max(0,py+scroll-bottom()+7);
        scroll=Math.min(scroll,maxScroll);
        if (maxScroll>0) {
            int h=bottom()-TOP-16;
            int handle=Math.max(10,h*h/(h+maxScroll));
            plate(g,width-9,TOP+8+scroll*(h-handle)/maxScroll,2,handle,GREEN);
        }
        if (field!=null) {
            hits.clear();
            int y=bottom()-47;
            slice(g,right()+2,y-4,PANEL-6,51,Slice.FRAME);
            g.drawString(font,text(switch(field) {
                case NAME -> "name"; case PRIORITY -> "priority_value"; case ORDER -> "order_value";
                case SETS -> "sets"; case COUNT -> "quantity";
            }),right()+10,y+3,GREEN,false);
            input.setPosition(right()+9,y+17);
            input.render(g,mx,my,partial);
            button(g,width-29,y+17,20,Icon.CHECK,Component.translatable("gui.done"),true,this::confirm);
        }
    }

    private void drawBusPanel(GuiGraphics g, Bus bus) {
        caption(g,busName(bus),textColors[bus.medium().ordinal()]);
        caption(g,rate(bus.medium(),menu.rate(GooTraffic.channel(bus.medium(),bus.channel()))),GREEN);
        var senders=paths.keySet().stream().filter(e->bus.equals(e.bus)&&e.out).map(Link::pos).toList();
        if (!senders.isEmpty()) {
            var policy=menu.row(senders.getFirst()).route().distribution();
            var current=senders.stream().allMatch(p->menu.row(p).route().distribution()==policy)?label(policy):text("mixed");
            action(g,Icon.ROUTE,text("distribution",current),false,()->send(new GooNetworkPayload.Tune(menu.containerId,
                    menu.revision(),senders,Tune.DISTRIBUTION,(policy.ordinal()+1)%Distribution.values().length)));
        }
        for (var e:paths.keySet()) if (bus.equals(e.bus))
            action(g,e.out?Icon.OUTPUT:Icon.INPUT,Component.literal(code(e.pos)+" "+displayName(menu.row(e.pos))),false,()->{
                resetSelection(); link=e; center(nodes.get(e.pos));
            });
    }

    private void drawLinkPanel(GuiGraphics g, Link edge) {
        caption(g,endpoints(edge),WHITE);
        var type=edge.medium();
        caption(g,label(type).getString()+" · "+rate(edge),textColors[type.ordinal()]);
        if (edge.bus!=null) caption(g,text("bus_total").getString(),MUTED);
        var fault=fault(edge);
        if (fault!=null) caption(g,reason(fault),RED);
        var wire=edge.wire;
        var from=menu.row(wire!=null?wire.from():edge.pos);
        var to=menu.row(wire!=null?wire.to():edge.pos);
        var port=edge.out ? from.route().output(type) : to.route().input(type);
        GooFilter filter=wire==null ? port.rules() : wire.filter();
        if (type==Medium.ITEM) {
            if (filter.empty()) caption(g,text("any").getString(),MUTED);
            else caption(g,text(filter.deny()?"deny":"allow").getString()+" · "+filter.rules().size()+" · "+
                    BuiltInRegistries.ITEM.get(filter.icon()).getDescription().getString(),MUTED);
            filterButton=new Rect2i(right()+8,py,PANEL-20,18);
            long count = wire == null || wire.group() == 0 ? 1 :
                    menu.wires().stream().filter(w -> w.group()==wire.group() && w.medium()==type).count();
            action(g,Icon.FILTER,count>1 ? text("shared_filter",count) : text("filters"),false,()->minecraft.setScreen(new GooFilterScreen(this,filter,
                    next->change(edge,port.side(),next))));
        } else if (wire!=null && type!=Medium.ENERGY) {
            var choices=from.profile().samples().stream().filter(m->m.medium()==type).map(Material::id).distinct().toList();
            int next=filter.empty()?0:choices.indexOf(filter.icon())+1;
            Component name=filter.empty()?text("any_resource"):Component.literal(materialName(new Material(type,filter.icon(),0)));
            action(g,Icon.FILTER,name,!filter.empty(),()->change(edge,null,next>=choices.size()?GooFilter.EMPTY:GooFilter.resource(choices.get(next))));
        }
        if (wire!=null || edge.out) side(g,edge,from,true,wire==null?port.side():wire.exit(),filter);
        if (wire!=null || !edge.out) side(g,edge,to,false,wire==null?port.side():wire.entry(),filter);
        action(g,Icon.TRASH,text("cut_wire"),false,this::delete);
        if (edge.bus!=null) action(g,Icon.HUB,Component.literal(busName(edge.bus)),false,()->{
            resetSelection(); hub=edge.bus; center(hubs.get(hub));
        });
    }

    private void side(GuiGraphics g, Link edge, Row row, boolean out, Direction old, GooFilter filter) {
        action(g,out?Icon.OUTPUT:Icon.INPUT,text(out?"wire_out":"wire_in",old==null?text("auto"):label(old)),false,()->{
            int mask=row.profile().allowed(edge.medium(),row.faces(),out);
            int i=old==null?0:old.ordinal()+1;
            while (i<FACES.length && (mask & 1<<i)==0) i++;
            Direction next=i==FACES.length?null:FACES[i];
            var w=edge.wire;
            if (w==null) change(edge,next,filter);
            else connect(List.of(new GooWire(w.from(),w.to(),w.medium(),out?next:w.exit(),out?w.entry():next,filter)),false);
        });
    }

    private void change(Link edge, Direction side, GooFilter filter) {
        var w=edge.wire;
        if (w!=null) {
            var group=menu.wires().stream().filter(other->other.equals(w)||w.group()>0&&other.group()==w.group()&&other.medium()==w.medium())
                    .map(other->new GooWire(other.from(),other.to(),w.medium(),other.exit(),other.entry(),filter)).toList();
            connect(group,false);
        } else {
            var row=menu.row(edge.pos);
            var next=row.route().withPort(edge.medium(),edge.out,new Port(edge.bus.channel(),side,null).withRules(filter));
            if (next.valid()) apply(row,next,row.inherit());
            else message("stock_conflict");
        }
    }

    private void drawDevicePanel(GuiGraphics g, Row row) {
        var route=row.route();
        boolean single=selected.size()==1;
        caption(g,single ? code(row.pos())+" "+displayName(row) : text("chosen",selected.size()).getString(),WHITE);
        if (single) {
            caption(g,row.pos().toShortString(),MUTED);
            if (!faults.at(row.pos()).isEmpty()) caption(g,reason(faults.at(row.pos()).getFirst()),RED);
        }
        boolean boost=route.accelerates();
        action(g,Icon.BOLT,text("accelerate"),boost,selected.stream().allMatch(p->menu.row(p).canAccelerate())
                ? ()->tune(Tune.BOOST,boost?0:1):null);
        var policy=route.distribution();
        action(g,Icon.ROUTE,text("distribution",label(policy)),false,()->tune(Tune.DISTRIBUTION,(policy.ordinal()+1)%Distribution.values().length));
        action(g,Icon.RANK,Component.literal(text("priority_value").getString()+"  "+route.priority()),false,
                ()->edit(Field.PRIORITY,""+route.priority(),()->tune(Tune.PRIORITY,value())));
        action(g,Icon.RANK,Component.literal(text("order_value").getString()+"  "+route.order()),false,
                ()->edit(Field.ORDER,""+route.order(),()->tune(Tune.ORDER,value())));
        if (single && Medium.ITEM.faces(row.faces())!=0) {
            action(g,Icon.INPUT,text("ingredients"),stockOpen,()->stockOpen=!stockOpen);
            if (stockOpen) drawStock(g,row);
        }
        if (single) {
            action(g,Icon.EDIT,text("name"),false,()->edit(Field.NAME,row.label().alias(),()->labelNodes(input.getValue(),row.label().color())));
            action(g,Icon.CHECK,text("inherit"),row.inherit(),()->apply(row,route,!row.inherit()));
        }
        action(g,Icon.EDIT,text("color"),false,()->labelNodes(null,(row.label().color()+1)%17));
        action(g,Icon.PIN,text("locate"),false,()->overlay(View.SELECTED));
        if (single) {
            caption(g,text("ports").getString(),GREEN);
            for (var e:paths.keySet()) if (e.touches(row.pos())) action(g,e.bus==null?Icon.ROUTE:Icon.HUB,Component.literal(endpoints(e)),false,()->{
                resetSelection(); link=e;
            });
            for (var port:ports(row.pos()).rows) if (port.material()==null) caption(g,label(port.medium()).getString()
                    +"  → "+sides(row,port.medium(),false)+"  ← "+sides(row,port.medium(),true),MUTED);
        }
    }

    private void labelNodes(String alias, int color) {
        send(new Apply(menu.containerId,menu.revision(),List.copyOf(selected),null,false,alias,color));
    }

    private void drawStock(GuiGraphics g, Row row) {
        Stock stock=row.route().stock();
        action(g,null,Component.literal(text("sets").getString()+" ×"+stock.sets()),false,
                ()->edit(Field.SETS,""+stock.sets(),()->stock(row,new Stock(stock.ingredients(),value()))));
        for (var entry:stock.ingredients().entrySet()) {
            var id=entry.getKey();
            action(g,null,Component.literal(entry.getValue()+" × "+BuiltInRegistries.ITEM.get(id).getDescription().getString()),false,
                    ()->count(row,id,entry.getValue()));
        }
        caption(g,text("zero_remove").getString(),MUTED);
        if (stock.ingredients().size()>=Stock.LIMIT) return;
        var seen=new HashSet<ResourceLocation>();
        for (int i=0;i<36;i++) {
            var stack=minecraft.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (seen.add(id) && !stock.ingredients().containsKey(id))
                action(g,Icon.PLUS,stack.getHoverName(),false,()->count(row,id,1));
        }
    }

    private void count(Row row, ResourceLocation id, int count) {
        edit(Field.COUNT,""+count,()->{
            var items=new LinkedHashMap<>(row.route().stock().ingredients());
            if (value()==0) items.remove(id);
            else items.put(id,value());
            stock(row,new Stock(items,row.route().stock().sets()));
        });
    }

    private void stock(Row row, Stock next) {
        var route=row.route().withStock(next);
        if (route.valid()) apply(row,route,row.inherit());
        else message(next.valid()?"stock_conflict":"invalid_plan");
    }

    private void edit(Field next, String initial, Runnable save) {
        field=next;
        editRevision=menu.revision();
        commit=save;
        input.setFilter(s->true);
        input.setMaxLength(next==Field.NAME?GooControllerBE.NAME_LENGTH:10);
        input.setValue(initial);
        if (next!=Field.NAME) input.setFilter(s->s.matches(next==Field.PRIORITY?"-?[0-9]{0,4}":"[0-9]{0,10}"));
        input.setFocused(true);
        input.setHighlightPos(0);
    }

    private int value() { return Integer.parseInt(input.getValue()); }

    private void confirm() {
        try {
            if (editRevision==menu.revision()) commit.run();
            stopEdit();
        } catch (NumberFormatException invalid) { message("invalid_plan"); }
    }

    private void stopEdit() {
        field=null;
        commit=null;
        input.setFocused(false);
    }

    private void selectAll() {
        resetSelection();
        if (drawer==Drawer.SEARCH) results.forEach(row->selected.add(row.pos()));
        else selected.addAll(nodes.keySet());
        if (width<490) { drawer=Drawer.CLOSED; search.setFocused(false); }
    }

    private void pin() {
        if (pinned.containsAll(selected)) pinned.removeAll(selected);
        else for (var pos:selected) {
            pinned.add(pos);
            manual.put(pos,nodes.get(pos));
        }
    }

    private void startDrag(BlockPos pos, int x, int y) {
        Point p=nodes.get(pos);
        int index=GooPorts.row(y-p.y);
        if (index<0 || index>=ports(pos).rows.size()) return;
        var port=ports(pos).rows.get(index);
        boolean out=port.out() && (!port.in() || x>=p.x);
        if (!out && !port.in()) return;
        drag=new Drag(pos,null,port,out,new Point(p.x+(out?50:-50),p.y+GooPorts.dy(index)));
    }

    private Direction automatic(BlockPos pos, Medium type, boolean out, Material material) {
        Row row=menu.row(pos);
        int mask=row.profile().allowed(type,row.faces(),out);
        if (out && material!=null && material.sides()!=0) mask &= material.sides();
        return Integer.bitCount(mask)==1 ? FACES[Integer.numberOfTrailingZeros(mask)] : null;
    }

    private void finishDrag(Drag d, int x, int y) {
        BlockPos pos=node(x,y);
        Bus bus=busAt(x,y);
        Medium type=d.port.medium();
        if (d.hub!=null) {
            if (pos!=null && accepts(pos,type,!d.out)) join(pos,d.hub,!d.out);
            else message("unsupported");
            return;
        }
        if (menu.row(d.source)==null || d.source.equals(pos)) return;
        if (pos!=null && Math.abs(x-nodes.get(pos).x)>=43) {
            int index=GooPorts.row(y-nodes.get(pos).y);
            var rows=ports(pos).rows;
            if (index>=0 && index<rows.size()) {
                var target=rows.get(index);
                if (target.medium()!=type || !(d.out ? target.in() : target.out())) {
                    message("unsupported");
                    return;
                }
            }
        }
        if (pos==null) {
            if (d.port.material()!=null) { message("hub_general"); return; }
            if (bus==null) {
                int n=1;
                while (n<=GooRoute.CHANNELS && hubs.containsKey(new Bus(type,n))) n++;
                if (n>GooRoute.CHANNELS) { message("hub_full"); return; }
                bus=new Bus(type,n);
                movedHubs.put(bus,new Point(x,y));
            }
            if (bus.medium()==type) join(d.source,bus,d.out);
            else message("unsupported");
            return;
        }
        var from=d.out?d.source:pos;
        var to=d.out?pos:d.source;
        var sources=selected.contains(from)&&!selected.contains(to)?selected:Set.of(from);
        var targets=selected.contains(to)&&!selected.contains(from)?selected:Set.of(to);
        if (sources.stream().anyMatch(p->!accepts(p,type,true)) || targets.stream().anyMatch(p->!accepts(p,type,false))) {
            message("unsupported");
            return;
        }
        Material m=d.port.material();
        GooFilter filter=m==null || type==Medium.ENERGY ? GooFilter.EMPTY :
                type==Medium.ITEM ? GooFilter.exact(List.of(m.id())) : GooFilter.resource(m.id());
        var changes=new ArrayList<GooWire>();
        for (var a:sources) for (var b:targets) {
            var w=new GooWire(a,b,type,sources.size()==1?automatic(a,type,true,a.equals(d.source)?m:null):null,
                    targets.size()==1?automatic(b,type,false,null):null,filter);
            var existing=menu.wires().stream().filter(w::samePair).findFirst().orElse(null);
            if (existing!=null && m==null) {
                if (sources.size()+targets.size()==2) { resetSelection(); link=Link.direct(existing); }
                continue;
            }
            changes.add(w);
        }
        connect(changes,false);
        if (changes.size()==1) pendingWire=changes.getFirst();
    }

    private void join(BlockPos pos, Bus bus, boolean out) {
        var group=selected.contains(pos)?List.copyOf(selected):List.of(pos);
        if (group.stream().anyMatch(p->!accepts(p,bus.medium(),out))) { message("unsupported"); return; }
        channel(group,bus.medium(),out,bus.channel());
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x=(int)mouseX, y=(int)mouseY;
        if (preview!=null) { preview=null; return true; }
        // Discard callbacks built for a previous snapshot before applying any edits.
        if (snapshots!=menu.snapshots()) { refresh(); return true; }
        if (field!=null && input.mouseClicked(mouseX,mouseY,button)) return true;
        if (!context && field==null && drawer==Drawer.SEARCH && search.mouseClicked(mouseX,mouseY,button)) return true;
        search.setFocused(false);
        boolean popup=context;
        context=false;
        if (button==0) for (var hit:hits) if (hit.rect.contains(x,y)) {
            hit.click.run();
            hits.clear();
            return true;
        }
        if (field!=null) { stopEdit(); return true; }
        if (popup || !canvas(x,y) || waiting>=0) return true;
        moved=false;
        press=new Point(x,y);
        if (button!=0) { panning=true; return true; }
        int a=wx(x), b=wy(y);
        var pos=node(a,b);
        var bus=busAt(a,b);
        if (pos!=null) {
            if (hasControlDown()) {
                link=null; hub=null;
                if (!selected.add(pos)) selected.remove(pos);
                return true;
            }
            if (hasShiftDown()) {
                link=null; hub=null;
                for (var row:menu.rows()) if (row.block()==menu.row(pos).block()) selected.add(row.pos());
                return true;
            }
            startDrag(pos,a,b);
            if (drag!=null) return true;
            long now=net.minecraft.Util.getMillis();
            if (pos.equals(lastClick) && now-clickTime<300) { preview=pos; lastClick=null; return true; }
            lastClick=pos;
            clickTime=now;
            if (!selected.contains(pos)) {
                int oldCenter = cx();
                select(pos,false);
                // Keep the title under the cursor when opening the inspector.
                panX += oldCenter - cx();
            }
            moving=pos;
        } else if (bus!=null) {
            var p=hubs.get(bus);
            if (Math.abs(a-p.x)>38) {
                boolean out=a>p.x;
                drag=new Drag(null,bus,new GooPorts.Port(GooPorts.Kind.MEDIUM,bus.medium(),null,true,true),out,
                        new Point(p.x+(out?50:-50),p.y));
            } else {
                resetSelection(); hub=bus; movingHub=bus;
            }
        } else {
            var hit=linkAt(a,b);
            int oldCenter = cx();
            if (!hasControlDown() || hit!=null) resetSelection();
            link=hit;
            panX += oldCenter - cx();
            if (link==null) box=new Point(wx(x),wy(y));
        }
        return true;
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (press==null) return false;
        int sx=(int)x-press.x, sy=(int)y-press.y;
        if (!moved && Math.abs(sx)+Math.abs(sy)<3) return true;
        moved=true;
        if (panning) {
            panX+=sx; panY+=sy;
        } else if (moving!=null || movingHub!=null) {
            int ax=wx((int)x)-wx(press.x), ay=wy((int)y)-wy(press.y);
            if (moving!=null) for (var pos:selected) {
                Point p=nodes.get(pos);
                manual.put(pos,new Point(p.x+ax,p.y+ay));
            }
            if (movingHub!=null && hubs.containsKey(movingHub)) {
                Point p=hubs.get(movingHub);
                movedHubs.put(movingHub,new Point(p.x+ax,p.y+ay));
            }
            place();
        }
        press=new Point((int)x,(int)y);
        return true;
    }

    @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
        int x=(int)mouseX,y=(int)mouseY,a=wx(x),b=wy(y);
        if (panning && !moved && button==1) {
            var pos=node(a,b);
            if (pos!=null) { if (!selected.contains(pos)) select(pos,false); }
            else { var hit=linkAt(a,b); resetSelection(); link=hit; }
            context=true;
            contextX=Math.clamp(x,5,width-118);
            contextY=Math.clamp(y,5,height-88);
        } else if (drag!=null && canvas(x,y) && moved) finishDrag(drag,a,b);
        else if (drag!=null && !moved && drag.source!=null) select(drag.source,false);
        else if (box!=null && moved) {
            for (var e:nodes.entrySet()) {
                var p=e.getValue();
                if (p.x>=Math.min(box.x,a) && p.x<=Math.max(box.x,a) && p.y>=Math.min(box.y,b) && p.y<=Math.max(box.y,b))
                    selected.add(e.getKey());
            }
        }
        if (moving!=null && nodes.containsKey(moving) && !moved) {
            int edge = cx()+Math.round((nodes.get(moving).x+55)*zoom);
            if (edge>right()) panX-=edge-right();
        }
        box=null; press=null; drag=null; moving=null; movingHub=null; panning=false;
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int delta=(int)Math.signum(dy);
        if (preview!=null) yaw+=delta*15;
        else if (x<left()) offset=Math.max(0,offset-delta*2);
        else if (x>=right()) scroll=Math.clamp(scroll-delta*20,0,maxScroll);
        else if (canvas((int)x,(int)y)) {
            float next=Math.clamp(zoom*(delta>0?1.15f:1/1.15f),.25f,2f);
            panX+=Math.round((x-cx())*(1-next/zoom));
            panY+=Math.round((y-cy())*(1-next/zoom));
            zoom=next;
        }
        return true;
    }

    @Override public boolean charTyped(char c, int mods) {
        return field!=null ? input.charTyped(c,mods) : search.isFocused() && search.charTyped(c,mods);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        refresh();
        if (key==GLFW.GLFW_KEY_ESCAPE) {
            if (preview!=null) preview=null;
            else if (context) context=false;
            else if (field!=null) stopEdit();
            else if (drawer!=Drawer.CLOSED) open(drawer);
            else onClose();
        } else if (field!=null) {
            if (key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) confirm();
            else input.keyPressed(key,scan,mods);
        } else if (search.isFocused() && isSelectAll(key) && search.getValue().isEmpty()) {
            search.setFocused(false);
            selectAll();
        } else if (search.isFocused()) {
            if (key==GLFW.GLFW_KEY_ENTER && !results.isEmpty()) { select(results.getFirst().pos(),true); search.setFocused(false); }
            else search.keyPressed(key,scan,mods);
        } else if (hasControlDown() && key==GLFW.GLFW_KEY_F) open(Drawer.SEARCH);
        else if (isSelectAll(key)) selectAll();
        else if (isCopy(key)) copy();
        else if (isPaste(key)) paste();
        else if (key==GLFW.GLFW_KEY_DELETE || key==GLFW.GLFW_KEY_BACKSPACE) delete();
        else if (key==GLFW.GLFW_KEY_R) arrange();
        else if (key==GLFW.GLFW_KEY_P) pin();
        else if (key==GLFW.GLFW_KEY_F) { focus=(focus+1)%4; updateFocus(); }
        else if (minecraft.options.keyInventory.matches(key,scan)) onClose();
        else return super.keyPressed(key,scan,mods);
        return true;
    }

    public Rect2i lessonTarget(int step, BlockPos source, BlockPos destination) {
        if (waiting>=0 || !nodes.containsKey(source) || !nodes.containsKey(destination)) return null;
        if (step==5) return filterButton;
        var p=nodes.get(step==3?source:destination);
        int x=p.x+(step==3?50:0);
        int y=p.y+GooPorts.dy(ports(step==3?source:destination).medium(Medium.ITEM));
        return new Rect2i(cx()+Math.round(x*zoom)-3,cy()+Math.round(y*zoom)-3,6,6);
    }
}
