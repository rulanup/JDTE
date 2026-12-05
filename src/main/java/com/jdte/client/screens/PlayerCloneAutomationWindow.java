package com.jdte.client.screens;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.player.PlayerCloneRecording;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.IntConsumer;

import static com.jdte.common.manager.PlayerCloneAutomationManager.*;
import static com.jdte.common.player.PlayerCloneRecording.*;

final class PlayerCloneAutomationWindow {
    static final String TEXT = "jdte.screen.player_clone.";
    private static final int WIDTH = 226;
    private static final int INK = 0xFF333A39;
    private static final int DIM = 0xFF545D5C;
    private static final int WELL = 0xFFACB3B0;
    private static final int CHANGE_MODE = -2;
    private static final int CHANGE_INTERVAL = -3;
    private static final int CHANGE_CONTROLS = -4;
    private static final EnumMap<Panel, Point> POSITIONS = new EnumMap<>(Panel.class);

    enum Panel { RECORDINGS, ACTIONS }

    private final PlayerCloneContainer menu;
    private final IntConsumer send;
    private final List<Control> controls = new ArrayList<>();
    private Panel panel;
    private int x;
    private int y;
    private int mode = 1;
    private int interval = 4;
    private boolean extra;
    private boolean dragging;
    private int dragX;
    private int dragY;
    private int confirm = -1;

    PlayerCloneAutomationWindow(PlayerCloneContainer menu, IntConsumer send) {
        this.menu = menu;
        this.send = send;
    }

    void toggle(Panel next, int centerX, int centerY, int width, int height) {
        if (panel == next) {
            close();
            return;
        }
        panel = next;
        confirm = -1;
        dragging = false;
        Point last = POSITIONS.getOrDefault(panel, new Point(centerX - WIDTH / 2, centerY - height() / 2));
        position(last.x(), last.y(), width, height);
    }

    boolean close() {
        if (panel == null) {
            return false;
        }
        panel = null;
        dragging = false;
        return true;
    }

    void resize(int width, int height) {
        if (panel != null) {
            position(x, y, width, height);
        }
    }

    private void position(int nextX, int nextY, int width, int height) {
        x = Mth.clamp(nextX, 0, Math.max(0, width - WIDTH));
        y = Mth.clamp(nextY, 0, Math.max(0, height - height()));
        POSITIONS.put(panel, new Point(x, y));
    }

    private int height() {
        return panel == Panel.RECORDINGS ? 156 : 179;
    }

    boolean covers(double mouseX, double mouseY) {
        return panel != null && mouseX >= x && mouseY >= y && mouseX < x + WIDTH && mouseY < y + height();
    }

    boolean click(double mouseX, double mouseY, int button) {
        if (!covers(mouseX, mouseY)) {
            return false;
        }
        if (button != 0) {
            return true;
        }
        int localX = (int) mouseX - x;
        int localY = (int) mouseY - y;
        if (localY < 22) {
            if (localX >= WIDTH - 21) {
                close();
            } else {
                dragging = true;
                dragX = localX;
                dragY = localY;
            }
            return true;
        }
        for (Control control : controls) {
            if (control.contains(localX, localY) && control.enabled()) {
                activate(control.id());
                break;
            }
        }
        return true;
    }

    private void activate(int id) {
        boolean destructive = id >= DELETE && id < STANCE || id == DROP_INVENTORY;
        if (destructive && id != confirm) {
            confirm = id;
            return;
        }
        confirm = -1;
        switch (id) {
            case CHANGE_MODE -> mode = (mode + 1) % 3;
            case CHANGE_INTERVAL -> interval = (interval + 1) % INTERVALS.length;
            case CHANGE_CONTROLS -> extra = !extra;
            default -> send.accept(id);
        }
    }

    boolean drag(double mouseX, double mouseY, int button, int width, int height) {
        if (dragging && button == 0) {
            position((int) mouseX - dragX, (int) mouseY - dragY, width, height);
            return true;
        }
        return false;
    }

    boolean release(double mouseX, double mouseY, int button) {
        boolean wasDragging = dragging;
        if (button == 0) {
            dragging = false;
        }
        return wasDragging || covers(mouseX, mouseY);
    }

    void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        if (panel == null) {
            return;
        }
        controls.clear();
        int height = height();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 420);
        graphics.fill(3, 4, WIDTH + 3, height + 4, 0x60000000);
        graphics.fill(0, 0, WIDTH, height, 0xFF393F3D);
        graphics.fill(1, 1, WIDTH - 1, height - 1, 0xFFC7CCC8);
        graphics.fill(2, 2, WIDTH - 2, 21, 0xFF344747);
        graphics.fill(2, 2, WIDTH - 2, 3, 0xFF83938E);
        graphics.fill(2, height - 3, WIDTH - 2, height - 1, 0xFF88938D);
        graphics.drawString(font, text(panel == Panel.RECORDINGS ? "clips" : "actions"), 9, 8, 0xFFE4EAE5, false);
        graphics.drawString(font, "×", WIDTH - 15, 8, 0xFFE4EAE5, false);
        if (panel == Panel.RECORDINGS) {
            recordings(graphics, font);
        } else {
            actions(graphics, font);
        }
        int localX = mouseX - x;
        int localY = mouseY - y;
        for (Control control : controls) {
            boolean hovered = control.contains(localX, localY);
            int color = !control.enabled() ? 0xFFB5BBB7 : hovered ? 0xFFE9ECE7
                    : control.selected() ? 0xFFA7C6B9 : 0xFFD1D6D1;
            int right = control.x() + control.width();
            graphics.fill(control.x(), control.y(), right, control.y() + 15, 0xFF69726E);
            graphics.fill(control.x() + 1, control.y() + 1, right - 1, control.y() + 14, color);
            graphics.fill(control.x() + 1, control.y() + 1, right - 1, control.y() + 2, 0xFFE9EBE7);
            int left = control.x() + (control.width() - font.width(control.label())) / 2;
            graphics.drawString(font, control.label(), left, control.y() + 4, control.enabled() ? INK : DIM, false);
        }
        graphics.pose().popPose();
    }

    private void recordings(GuiGraphics graphics, Font font) {
        label(graphics, font, text("clip_hint"), 9, 27);
        for (int i = 0; i < PlayerCloneRecording.CLIPS; i++) {
            int row = 41 + i * 21;
            int ticks = menu.clipLength(i);
            graphics.fill(8, row - 1, WIDTH - 8, row + 16, WELL);
            Component clip = ticks == 0 ? text("clip_empty", i + 1) : text("clip_time", i + 1, duration(ticks));
            label(graphics, font, clip, 12, row + 4);
            button(77, row, 45, RECORD + i, ticks == 0 ? "record" : "replace", true, false);
            button(124, row, 30, PLAY + i, "play", ticks > 0 && canRun(), false);
            button(156, row, 30, LOOP + i, "loop", ticks > 0 && canRun(), false);
            button(188, row, 29, DELETE + i, confirm == DELETE + i ? "confirm" : "delete", ticks > 0, false);
        }
        status(graphics, font, 130);
    }

    private void actions(GuiGraphics graphics, Font font) {
        boolean available = canRun();
        button(152, 27, 65, CHANGE_CONTROLS, extra ? "basic_controls" : "extra_controls", true, false);
        if (extra) {
            extraActions(graphics, font, available);
        } else {
            button(9, 27, 67, CHANGE_MODE, switch (mode) {
                case 0 -> "once";
                case 1 -> "continuous";
                default -> "interval";
            }, true, true);
            if (mode == 2) {
                controls.add(new Control(79, 27, 69, CHANGE_INTERVAL, text("ticks", INTERVALS[interval]), true, false));
            }
            String[] actions = {"use", "attack", "jump", "drop_one", "drop_stack", "swap"};
            int[] flags = {USE, ATTACK, JUMP, DROP, DROP_STACK, SWAP};
            for (int i = 0; i < actions.length; i++) {
                button(9 + i % 3 * 70, 50 + i / 3 * 20, 67, actionButton(i, mode == 2 ? 2 + interval : mode), actions[i],
                        available, (menu.actionFlags() & flags[i]) != 0);
            }
            label(graphics, font, text("move"), 9, 95);
            String[] movement = {"forward", "back", "left", "right", "sneak", "sprint"};
            int[] direction = {FORWARD, BACK, LEFT, RIGHT, SNEAK, SPRINT};
            for (int i = 0; i < movement.length; i++) {
                button(9 + i % 3 * 70, 108 + i / 3 * 19, 67, STANCE + i, movement[i], available,
                        (menu.actionFlags() & direction[i]) != 0);
            }
        }
        status(graphics, font, 153);
    }

    private void extraActions(GuiGraphics graphics, Font font, boolean available) {
        button(9, 27, 92, LOOK + 9, "copy_view", available, false);
        String[] look = {"north", "south", "east", "west", "look_up", "look_down", "turn_left", "turn_right", "turn_back"};
        for (int i = 0; i < look.length; i++) {
            button(9 + i % 3 * 70, 49 + i / 3 * 17, 67, LOOK + i, look[i], available, false);
        }
        for (int i = 0; i < 9; i++) {
            controls.add(new Control(9 + i * 23, 101, 22, HOTBAR + i, Component.literal(Integer.toString(i + 1)), available, false));
        }
        button(9, 118, 67, MOUNT, "mount", available, false);
        button(79, 118, 67, MOUNT + 1, "mount_any", available, false);
        button(149, 118, 68, MOUNT + 2, "dismount", available, false);
        button(9, 135, 67, DROP_INVENTORY + 1, "drop_main", available, false);
        button(79, 135, 67, DROP_INVENTORY + 2, "drop_off", available, false);
        button(149, 135, 68, DROP_INVENTORY, confirm == DROP_INVENTORY ? "confirm" : "drop_all", available, false);
    }

    private void status(GuiGraphics graphics, Font font, int row) {
        int state = menu.automation();
        int length = menu.playbackTotal();
        graphics.fill(8, row, 163, row + 17, 0xFF788681);
        graphics.fill(9, row + 1, 162, row + 16, 0xFFEBEEE9);
        if (length != 0) {
            graphics.fill(9, row + 1, 9 + 153 * menu.playbackProgress() / length, row + 16, 0xFFAACBBE);
        }
        Component label = state == 0 ? text(canRun() ? "idle" : "action_unavailable_short")
                : length == 0 ? text("action_running")
                : text(state == LOOPING_STATUS ? "loop_progress" : "play_progress",
                        duration(menu.playbackProgress()), duration(length));
        label(graphics, font, label, 13, row + 5);
        button(167, row + 1, 50, STOP, "stop", state != 0, false);
    }

    private boolean canRun() {
        return menu.view().state() == PlayerCloneContainer.State.DEPLOYED && menu.hasModule();
    }

    private void button(int x, int y, int width, int id, String label, boolean enabled, boolean selected) {
        controls.add(new Control(x, y, width, id, text(label), enabled, selected));
    }

    private static String duration(int ticks) {
        return String.format(java.util.Locale.ROOT, "%d:%02d", ticks / 1200, ticks / 20 % 60);
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable(TEXT + key, arguments);
    }

    private static void label(GuiGraphics graphics, Font font, Component label, int x, int y) {
        graphics.drawString(font, label, x, y, INK, false);
    }

    private record Point(int x, int y) {}

    private record Control(int x, int y, int width, int id, Component label, boolean enabled, boolean selected) {
        boolean contains(int localX, int localY) {
            return localX >= x && localX < x + width && localY >= y && localY < y + 15;
        }
    }
}
