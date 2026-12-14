package com.jdte.client.screens;

import static com.jdte.client.screens.GooControllerScreen.*;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooFilter.Kind;
import com.jdte.common.blockentities.GooFilter.Rule;
import com.jdte.common.containers.GooControllerContainer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class GooFilterScreen extends AbstractContainerScreen<GooControllerContainer> {
    private final GooControllerScreen parent;
    private final GooControllerScreen.Overview wire;
    private final Consumer<GooFilter> save;
    private final List<Rule> entries;
    private boolean deny;
    private Kind kind = Kind.ITEM;
    private List<ResourceLocation> tags = List.of();
    private ResourceLocation sample;
    private int scroll, slot, pitch, grid, inventory;
    private final int revision;
    private Component message;

    GooFilterScreen(GooControllerScreen parent, GooFilter filter, Consumer<GooFilter> save, GooControllerScreen.Overview wire) {
        super(parent.getMenu(), Minecraft.getInstance().player.getInventory(), text("filters"));
        this.parent = parent;
        this.wire = wire;
        this.save = save;
        revision = menu.revision();
        entries = new ArrayList<>(filter.rules());
        deny = filter.deny();
    }

    @Override protected void init() {
        pitch = Math.clamp((height - (wire == null ? 112 : 132)) / 8, 14, 23);
        imageWidth = Math.max(162, pitch * 9) + 18;
        grid = wire == null ? 48 : 68;
        inventory = grid + 4 * pitch + 10;
        imageHeight = inventory + 4 * pitch + 27;
        super.init();
        topPos = Math.max(2, topPos - 10);
    }

    private int gridLeft() { return (imageWidth - pitch * 9) / 2; }

    public Rect2i lessonTarget(boolean save) {
        return save ? new Rect2i(leftPos+imageWidth-46,topPos+imageHeight-24,36,18)
                : new Rect2i(leftPos+gridLeft()+2*pitch,topPos+inventory+3*pitch,pitch,pitch);
    }

    public Rect2i area(int i) {
        return new Rect2i(leftPos + gridLeft() + i % 9 * pitch, topPos + grid + i / 9 * pitch, pitch, pitch);
    }

    public boolean canDrop() { return tags.isEmpty() && menu.revision() == revision; }

    public void drop(int index, ItemStack stack) {
        if (!canDrop() || stack.isEmpty()) return;
        message = null;
        slot = index;
        sample = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (kind == Kind.TAG) {
            scroll = 0;
            tags = stack.getTags().map(t -> t.location()).filter(id -> id.toString().length() <= 128).sorted().toList();
            if (tags.isEmpty()) message = text("no_tags");
        } else put(new Rule(kind, sample, null));
    }

    private void put(Rule rule) {
        tags = List.of();
        if (entries.stream().anyMatch(r -> r.key().equals(rule.key()))) message = text("duplicate");
        else if (slot < entries.size()) entries.set(slot, rule);
        else if (entries.size() < GooFilter.SIZE) entries.add(rule);
        else message = text("full_filter");
    }

    private void button(GuiGraphics g, int x, int y, int w, Component title, boolean selected, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 18;
        tile(g, x, y, w, 18, hover ? Skin.HOVER : selected ? Skin.ACTIVE : Skin.NORMAL);
        String s = font.plainSubstrByWidth(title.getString(), w - 4);
        g.drawString(font, s, x + (w - font.width(s)) / 2, y + 4, selected || hover ? -1 : 0xff18191a, false);
    }

    @Override protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        int x = mouseX - leftPos, y = mouseY - topPos;
        int w = imageWidth - 18;
        frame(g, 0, 0, imageWidth, imageHeight);
        int ink = 0xff212526;
        if (wire != null && revision == menu.revision()) {
            g.drawString(font, font.plainSubstrByWidth(wire.summary().getString(), w), 9, inventory - 9, ink, false);
        }
        if (wire != null) {
            button(g, 9, 5, w / 2 - 1, text("wire_out", wire.exit == null ? text("auto") : label(wire.exit)), false, x, y);
            button(g, 10 + w / 2, 5, w / 2 - 1, text("wire_in", wire.entry == null ? text("auto") : label(wire.entry)), false, x, y);
        }
        int top = grid - 42;
        button(g, 9, top, w / 2, text(deny ? "deny" : "allow"), !deny, x, y);
        g.drawString(font, entries.size() + "/36", 13 + w / 2, top + 5, ink, false);
        button(g, imageWidth - 48, top, 39, text("wipe"), false, x, y);
        for (var mode : java.util.List.of(Kind.ITEM, Kind.MOD, Kind.TAG)) {
            int k = mode.ordinal();
            button(g, 9 + k * w / 3, grid - 21, w / 3 - 1, text("kind_" + k), mode == kind, x, y);
        }
        for (int i = 0; i < 72; i++) {
            int sx = gridLeft() + i % 9 * pitch, sy = (i < 36 ? grid : inventory) + (i % 36) / 9 * pitch;
            boolean over = x >= sx && x < sx + pitch && y >= sy && y < sy + pitch;
            g.fill(sx, sy, sx + pitch - 1, sy + pitch - 1, over ? -1 : i < 36 ? 0xff343a3c : 0xff737678);
            if (i < 36 && i >= entries.size()) continue;
            var stack = i < 36 ? BuiltInRegistries.ITEM.get(entries.get(i).sample()).getDefaultInstance()
                    : minecraft.player.getInventory().getItem((i + 9) % 36);
            float scale = Math.min(1f, (pitch - 1) / 16f);
            g.pose().pushPose();
            g.pose().translate(sx + (pitch - 16 * scale) / 2, sy + (pitch - 16 * scale) / 2, 0);
            g.pose().scale(scale, scale, 1);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            if (i < 36 && entries.get(i).kind() != Kind.ITEM) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, entries.get(i).kind() == Kind.TAG ? "#" : "@", sx, sy, 0xffffda78);
                g.pose().popPose();
            }
        }
        int footer = imageHeight - 24;
        button(g, 9, footer, w / 3, Component.translatable("gui.cancel"), false, x, y);
        if (wire != null && wire.existing) button(g, 10 + w / 3, footer, w / 3 - 2, text("cut_wire"), false, x, y);
        button(g, 9 + w * 2 / 3, footer, w / 3, Component.translatable("gui.done"), true, x, y);
        g.pose().popPose();
    }

    private int index(int x, int y, int top) {
        return x >= gridLeft() && x < gridLeft() + 9 * pitch && y >= top && y < top + 4 * pitch
                ? (x - gridLeft()) / pitch + (y - top) / pitch * 9 : -1;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int x = mx - leftPos, y = my - topPos;
        int i = index(x, y, grid);
        int bag = index(x, y, inventory);
        if (!tags.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(leftPos, topPos, 410);
            g.fill(5, 4, imageWidth - 5, imageHeight - 6, 0xff292d30);
            g.drawString(font, text("kind_2").copy().append("  " + (scroll + 1) + "/" + tags.size()), 10, 10, -1);
            g.drawString(font, "×", imageWidth - 21, 10, -1);
            for (int j = 0; j < visibleTags() && j + scroll < tags.size(); j++) {
                int top = 25 + 16 * j;
                boolean over = y >= top && y < top + 16;
                var id = tags.get(scroll + j).toString();
                if (over) g.fill(7, top, imageWidth - 7, top + 16, 0xff397632);
                g.drawString(font, font.plainSubstrByWidth(id, imageWidth - 20), 10, top + 4, -1, false);
                if (over && font.width(id) > imageWidth - 20) g.renderTooltip(font, Component.literal(id), x, y);
            }
            g.pose().popPose();
        } else if (message != null) g.renderTooltip(font, message, mx, my);
        else if (i >= 0 && i < entries.size()) {
            var rule = entries.get(i);
            g.renderComponentTooltip(font, List.of(Component.literal(rule.key()), text("remove_rule")), mx, my);
        } else if (i >= 0 && entries.isEmpty()) g.renderTooltip(font, text("drop_rule"), mx, my);
        else if (bag >= 0) {
            var stack = minecraft.player.getInventory().getItem((bag + 9) % 36);
            if (!stack.isEmpty()) g.renderTooltip(font, stack, mx, my);
        } else if (y >= grid - 42 && y < grid - 24) g.renderTooltip(font, text(deny ? "deny_hint" : "allow_hint"), mx, my);
    }

    private int visibleTags() { return (imageHeight - 33) / 16; }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (tags.isEmpty()) return false;
        scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, tags.size() - visibleTags()));
        return true;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x < 0 || x >= imageWidth || y < 0 || y >= imageHeight) return false;
        message = null;
        int w = imageWidth - 18;
        if (!tags.isEmpty()) {
            int i = (y - 25) / 16;
            if (button == 0 && y >= 25 && i < visibleTags() && scroll + i < tags.size())
                put(new Rule(Kind.TAG, sample, tags.get(scroll + i)));
            else tags = List.of();
            return true;
        }
        int i = index(x, y, grid);
        int bag = index(x, y, inventory);
        if (i >= 0 && i < entries.size()) {
            var rule = entries.get(i);
            if (button == 1) entries.remove(i);
            else drop(i, BuiltInRegistries.ITEM.get(rule.sample()).getDefaultInstance());
        } else if (bag >= 0) drop(entries.size(), minecraft.player.getInventory().getItem((bag + 9) % 36));
        else if (y >= grid - 21 && y < grid - 3 && x >= 9 && x < imageWidth - 9) kind = Kind.values()[(x - 9) * 3 / w];
        else if (y >= grid - 42 && y < grid - 24) {
            if (x < 9 + w / 2) deny = !deny;
            else if (x >= imageWidth - 48) entries.clear();
        } else if (wire != null && y >= 5 && y < 23) {
            if (x < imageWidth / 2) wire.exit = wire.cycle(wire.exit, true);
            else wire.entry = wire.cycle(wire.entry, false);
        } else if (y >= imageHeight - 24 && y < imageHeight - 6) {
            if (x < 9 + w / 3) onClose();
            else if (menu.revision() != revision || wire != null && !wire.supported()) message = text("unsupported");
            else if (x >= 9 + w * 2 / 3) {
                save.accept(entries.isEmpty() ? GooFilter.EMPTY : new GooFilter(deny, entries));
                minecraft.setScreen(parent);
            } else if (wire != null && wire.existing) {
                wire.submitWire(true);
                minecraft.setScreen(parent);
            }
        }
        return true;
    }

    @Override public void onClose() {
        if (!tags.isEmpty()) tags = List.of();
        else {
            if (wire != null) wire.cancelWire();
            minecraft.setScreen(parent);
        }
    }
}
