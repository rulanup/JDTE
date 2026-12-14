package com.jdte.client.journal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Virtual GUI cursor. Re-resolve controls in GUI units every tick without moving the OS pointer. */
final class LessonPointer {
    Screen screen;
    int x, y, clickAge = 100;
    int left, top, width, height;
    private int fromX, fromY;

    void enter(Screen value) {
        screen = value;
        width = height = 0;
        x = value.width/2;
        y = value.height/2;
        clickAge = 100;
    }

    void move(int l, int t, int w, int h, int frame, int duration) {
        if (frame <= 1) {
            fromX = x;
            fromY = y;
        }
        left = l;
        top = t;
        width = w;
        height = h;
        float u = BrushLessonInput.ease((float)frame/duration);
        x = Math.round(fromX+(l+w/2-fromX)*u);
        y = Math.round(fromY+(t+h/2-fromY)*u);
        screen.mouseMoved(x,y);
        clickAge++;
    }

    void move(InventoryScreen inventory, Slot slot, int frame) {
        move(inventory.getGuiLeft()+slot.x,inventory.getGuiTop()+slot.y,16,16,frame,18);
    }

    boolean settled() {
        return width > 0 && x == left + width/2 && y == top + height/2;
    }

    void click() {
        if (Minecraft.getInstance().screen != screen) return;
        clickAge = 0;
        var current = ClassroomEvents.current();
        if (current != null) current.action = "click 0 @"+x+","+y;
        screen.afterMouseAction();
        if (!ClientHooks.onScreenMouseClickedPre(screen,x,y,0)) {
            boolean handled = screen.mouseClicked(x,y,0);
            ClientHooks.onScreenMouseClickedPost(screen,x,y,0,handled);
        }
        if (Minecraft.getInstance().screen == screen && !ClientHooks.onScreenMouseReleasedPre(screen,x,y,0)) {
            boolean handled = screen.mouseReleased(x,y,0);
            ClientHooks.onScreenMouseReleasedPost(screen,x,y,0,handled);
        }
    }

    static void render(ScreenEvent.Render.Pre event) {
        var lesson = ClassroomEvents.current();
        if (lesson == null || lesson.manual() || lesson.pointer.screen != event.getScreen() || Minecraft.getInstance().screen != event.getScreen()) return;
        var pointer = lesson.pointer;
        event.setCanceled(true);
        pointer.screen.renderWithTooltip(event.getGuiGraphics(),pointer.x,pointer.y,event.getPartialTick());
    }
}
