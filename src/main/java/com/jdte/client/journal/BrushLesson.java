package com.jdte.client.journal;

import com.jdte.common.journal.BrushClassroom;

import com.jdte.client.screens.GlowGooScreen;
import com.jdte.common.items.GooBrushItem;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import com.mojang.logging.LogUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

/** Runs only after a successful classroom reset. The world, inventory and screens remain authoritative. */
final class BrushLesson {
    enum Step { READY, SELECT, AIM_AIR, OPEN, ADJUST, SYNC, FIRST, DIAGONAL, CHECK, BACK, FINISH, BAG, PICKUP, STORE, EXIT, DONE }
    final MachineLesson machine;
    final Minecraft mc;
    private final ClientPacketListener connection;
    private final LocalPlayer player;
    private final CameraType camera;
    final BrushLessonInput input = new BrushLessonInput();
    private final boolean hidden;
    private boolean stopped;
    private boolean manual;
    private boolean paused;
    private boolean stepOnce;
    private float playbackSpeed = 1.0f;
    private float playbackBudget;
    private BrushLessonTrace trace;
    String action = "";
    private boolean finished;
    boolean verified;
    private GlowGooScreen panel;
    private InventoryScreen inventory;
    final LessonPointer pointer = new LessonPointer();
    Step step = Step.READY;
    int age;
    KeyMapping key;
    int keyAge;
    boolean held;
    int scroll;

    BrushLesson(Minecraft mc, int mode, String course, boolean record) {
        this.mc = mc;
        var model = com.jdte.common.journal.MachineCourse.find(course);
        machine = model == null ? null : new MachineLesson(this,model);
        manual = mode != 0;
        if (record && !manual) trace = new BrushLessonTrace(course);
        connection = mc.getConnection();
        player = mc.player;
        hidden = mc.options.hideGui;
        mc.options.hideGui = false;
        camera = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
    }

    private boolean connected() {
        return mc.getConnection() == connection && player == mc.player
                && player.level() == mc.level && player.isAlive() && mc.getConnection() != null;
    }

    void stop() {
        stopped = true;
        input.release();
    }

    void finish() { finished = true; stop(); }

    void capture() {
        if (trace != null && !manual && !paused && !stopped && connected() && mc.isWindowActive()
                && mc.getOverlay() == null && (mc.screen == null || mc.screen == pointer.screen)) trace.capture(mc);
    }

    boolean controlKey(int key, int action) {
        if (action != GLFW.GLFW_PRESS) return false;
        if (key == GLFW.GLFW_KEY_F8 || !manual && key == GLFW.GLFW_KEY_ESCAPE) {
            stop();
            return true;
        }
        if (manual) return false;
        if (key == GLFW.GLFW_KEY_F6) {
            paused = !paused;
            input.release();
            return true;
        }
        if (key == GLFW.GLFW_KEY_F7) {
            if (paused && !manual) stepOnce = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT_BRACKET || key == GLFW.GLFW_KEY_RIGHT_BRACKET) {
            playbackSpeed = Math.clamp(playbackSpeed + (key == GLFW.GLFW_KEY_RIGHT_BRACKET ? 0.5f : -0.5f), 0.5f, 3.0f);
            return true;
        }
        if (!manual) takeControl();
        return false;
    }

    void mouseControl(int action) {
        if (action == GLFW.GLFW_PRESS && !manual) takeControl();
    }

    private void takeControl() {
        manual = true;
        paused = false;
        stepOnce = false;
        input.release();
        pointer.screen = null;
        player.displayClientMessage(Component.translatable("jdte.journal.live.takeover"), false);
    }

    boolean manual() { return manual; }
    boolean paused() { return paused; }
    float playbackSpeed() { return playbackSpeed; }

    boolean endTick() {
        input.release();
        if (trace != null) {
            if (stopped || manual) {
                trace.finish(finished && verified);
                trace = null;
            } else if (recordTick && connected()) trace.sample(this);
        }
        if (!stopped) return false;
        if (machine != null) machine.close();
        mc.options.hideGui = hidden;
        mc.options.setCameraType(camera);
        return true;
    }

    private void next(Step value) {
        LogUtils.getLogger().info("Brush lesson {} -> {} ({} ticks)",step,value,age);
        step = value;
        age = 0;
    }

    void press(KeyMapping mapping, boolean hold) {
        action = (hold ? "hold " : "tap ") + mapping.getName();
        key = mapping;
        held = hold;
        keyAge = 0;
        if (hold) input.hold(mapping);
        else input.click(mapping);
    }

    private boolean hit(BlockPos pos) {
        return mc.hitResult instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK
                && b.getBlockPos().equals(pos) && b.getDirection() == Direction.NORTH;
    }

    void verified() {
        verified = true;
        player.displayClientMessage(Component.translatable(machine == null ? "jdte.journal.live.success" : "jdte.journal.live.checked"), true);
    }

    private boolean recordTick;
    void tick() {
        action = held && keyAge == 0 && key != null ? "release "+key.getName() : "";
        recordTick = false;
        if (!connected()) stop();
        if (stopped || manual) return;
        if (!mc.isWindowActive()) { takeControl(); return; }
        if (paused && !stepOnce) return;
        recordTick = true;
        int count;
        if (stepOnce) {
            count = 1;
            stepOnce = false;
        } else {
            playbackBudget += playbackSpeed;
            count = (int) playbackBudget;
            playbackBudget -= count;
        }
        if (machine != null) {
            if (count > 0) machine.tick(count);
            return;
        }
        for (int i = 0; i < count && !stopped && !manual; i++) {
            Step before = step;
            tickFrame();
            if (step != before || pointer.clickAge == 0 && step == Step.ADJUST || held && keyAge == 0) break;
        }
    }

    private void tickFrame() {
        if (stopped || !connected()) { stop(); return; }
        var options = mc.options;
        boolean brush = (step == Step.OPEN || step == Step.ADJUST)
                && mc.screen instanceof GlowGooScreen && (panel == null || panel == mc.screen);
        boolean bag = (step == Step.BAG || step == Step.PICKUP || step == Step.STORE || step == Step.EXIT)
                && mc.screen instanceof InventoryScreen && (inventory == null || inventory == mc.screen);
        if (!mc.isWindowActive() || mc.getOverlay() != null || mc.isPaused() && !bag
                || !options.getCameraType().isFirstPerson()
                || mc.screen != null && !brush && !bag) {
            player.displayClientMessage(Component.translatable("jdte.journal.live.stopped"), true);
            stop();
            return;
        }
        if (++age > 240) {
            LogUtils.getLogger().warn("Brush lesson timed out during {}", step);
            player.displayClientMessage(Component.translatable("jdte.journal.live.timeout", step.name()), false);
            stop();
            return;
        }

        keyAge++;
        var stack = player.getMainHandItem();
        var start = stack.get(JDTEDataComponents.COATING_START.get());
        switch (step) {
            case READY -> {
                if (age > 35 && player.position().distanceTo(BrushClassroom.START) < .1
                        && player.getInventory().selected == 0 && mc.level.isLoaded(BrushClassroom.FIRST)
                        && player.getInventory().getItem(1).is(JDTEItems.GLOW_GOO_BRUSH.get())) {
                    press(options.keyHotbarSlots[1],false);
                    next(Step.SELECT);
                }
            }
            case SELECT -> {
                if (age >= 32 && player.getInventory().selected == 1 && stack.is(JDTEItems.GLOW_GOO_BRUSH.get())
                        && GooBrushItem.isArea(stack) && start == null) next(Step.AIM_AIR);
            }
            case AIM_AIR -> {
                input.look(player,BrushClassroom.WALL.above(5),age,27);
                if (age >= 46 && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS) {
                    press(options.keyAttack,false);
                    next(Step.OPEN);
                }
            }
            case OPEN -> {
                if (mc.screen instanceof GlowGooScreen glow) {
                    panel = glow;
                    pointer.enter(glow);
                    next(Step.ADJUST);
                }
            }
            case ADJUST -> {
                if (!brush) { stop(); return; }
                var button = age <= 63 ? panel.lightDecreaseButton() : panel.confirmButton();
                pointer.move(button.getX(),button.getY(),button.getWidth(),button.getHeight(),
                        age <= 63 ? age : age-63,22);
                if (age == 30 || age == 52 || age == 94) {
                    int expected = age == 30 ? 15 : age == 52 ? 14 : 13;
                    if (panel.selectedLight() != expected || !button.isMouseOver(pointer.x,pointer.y)) { stop(); return; }
                    pointer.click();
                    if (age == 94) {
                        pointer.screen = null;
                        next(Step.SYNC);
                    }
                }
            }
            case SYNC -> {
                if (age >= 14 && stack.is(JDTEItems.GLOW_GOO_BRUSH.get()) && GooBrushItem.light(stack) == 13) next(Step.FIRST);
            }
            case FIRST, DIAGONAL -> {
                boolean first = step == Step.FIRST;
                if (!stack.is(JDTEItems.GLOW_GOO_BRUSH.get()) || !GooBrushItem.isArea(stack)
                        || GooBrushItem.light(stack) != 13 || player.isShiftKeyDown()) { stop(); return; }
                var pos = first ? BrushClassroom.FIRST : BrushClassroom.LAST;
                if (!first && (start == null || !start.pos().equals(BrushClassroom.FIRST))) {
                    if (age > 35) stop();
                    return;
                }
                input.look(player,pos,first ? age : age-10,first ? 37 : 48);
                if (age >= (first ? 58 : 83) && hit(pos)) {
                    press(options.keyUse,false);
                    next(first ? Step.DIAGONAL : Step.CHECK);
                }
            }
            case CHECK -> {
                if (start == null && verified && age >= 27) next(Step.BACK);
            }
            case BACK -> {
                input.look(player,BrushClassroom.WALL.above(),age,23);
                if (age > 23 && age <= 35) press(options.keyDown,true);
                if (age >= 60 && player.getZ() < BrushClassroom.START.z()-1) {
                    action = "wheel +1";
                    scroll = 1;
                    if (net.neoforged.neoforge.client.ClientHooks.onMouseScroll(mc.mouseHandler,0,scroll)) {
                        stop();
                        return;
                    }
                    player.getInventory().swapPaint(scroll);
                    next(Step.FINISH);
                }
            }
            case FINISH -> {
                if (age >= 43 && player.getInventory().selected == 0 && stack.isEmpty()) {
                    press(options.keyInventory,false);
                    next(Step.BAG);
                }
            }
            case BAG -> {
                if (mc.screen instanceof InventoryScreen inv) {
                    inventory = inv;
                    pointer.enter(inv);
                    next(Step.PICKUP);
                }
            }
            case PICKUP, STORE -> {
                if (!bag) { stop(); return; }
                boolean pickup = step == Step.PICKUP;
                var menu = inventory.getMenu();
                var slot = menu.slots.stream().filter(s -> s.container == player.getInventory()
                        && s.getContainerSlot() == (pickup ? 1 : 9)).findFirst().orElse(null);
                if (slot == null) { stop(); return; }
                pointer.move(inventory,slot,age);
                if (age == (pickup ? 45 : 28)) {
                    if (pickup ? !slot.getItem().is(JDTEItems.GLOW_GOO_BRUSH.get()) || !menu.getCarried().isEmpty()
                            : slot.hasItem() || !menu.getCarried().is(JDTEItems.GLOW_GOO_BRUSH.get())) { stop(); return; }
                    pointer.click();
                    next(pickup ? Step.STORE : Step.EXIT);
                }
            }
            case EXIT -> {
                if (!bag) { stop(); return; }
                pointer.clickAge++;
                if (age >= 23 && inventory.getMenu().getCarried().isEmpty()
                        && player.getInventory().getItem(9).is(JDTEItems.GLOW_GOO_BRUSH.get())) {
                    action = "escape";
                    inventory.keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);
                    pointer.screen = null;
                    player.displayClientMessage(Component.translatable("jdte.journal.live.success"), true);
                    next(Step.DONE);
                }
            }
            case DONE -> { if (age >= 56) finish(); }
        }
    }
}
