package com.jdte.client.journal;

import com.jdte.client.screens.CreativeEnergyCellScreen;
import com.jdte.client.screens.GlowGooScreen;
import com.jdte.common.blocks.MineralCrystalClusterBlock;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import com.mojang.authlib.GameProfile;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import static com.jdte.client.journal.JournalScreen.tr;

final class JournalLessonScreen extends Screen {
    private static final int LENGTH = 52;
    private final JournalLesson lesson;
    private final Map<BlockPos, BlockState> stage = new LinkedHashMap<>();
    private RemotePlayer actor;
    private Screen panel;
    private AbstractWidget cursor;
    private Button play, rate;
    private int index, time, light = 15;
    private int speed = 1;
    private boolean paused;
    private String result = "";

    JournalLessonScreen(String title, JournalLesson lesson) {
        super(Component.literal(title));
        this.lesson = lesson;
    }

    @Override protected void init() {
        int x = width/2 - 146;
        control(x, tr("previous_step"), () -> seek(index-1));
        play = control(x+59, "", this::toggle);
        control(x+118, tr("next_step"), () -> seek(index+1));
        rate = control(x+177, speed+"×", () -> {
            speed = speed == 4 ? 1 : speed*2;
            rate.setMessage(Component.literal(speed+"×"));
        });
        control(x+236, tr("replay"), this::restart);
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose()).bounds(width-25, 4, 20, 20).build());
        if (actor == null) {
            actor = new RemotePlayer(minecraft.level, new GameProfile(
                    UUID.fromString("ffa1349b-ef78-4612-b922-d962c0578019"), "JDTE"));
            restart();
        } else {
            boolean stopped = paused;
            seek(index);
            pause(stopped);
        }
    }

    private Button control(int x, String text, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(x, height-26, 56, 20).build());
    }

    private void pause(boolean value) {
        play.active = true;
        paused = value;
        play.setMessage(Component.literal(tr(value ? "resume" : "pause")));
    }

    private void toggle() {
        if (time == LENGTH && index+1 == lesson.steps().size()) restart();
        else pause(!paused);
    }

    private void restart() {
        stage.clear();
        result = "";
        panel = null;
        cursor = null;
        light = 15;
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        index = time = 0;
        pause(false);
        begin();
    }

    private void seek(int target) {
        restart();
        int last = Math.clamp(target, 0, lesson.steps().size()-1);
        while (true) {
            apply();
            if (index == last) break;
            index++;
            begin();
        }
        time = 34;
        pause(true);
    }

    @Override public void tick() {
        if (paused) return;
        for (int i = 0; i < speed; i++) {
            if (++time == 20) apply();
            if (time == LENGTH) {
                if (index+1 == lesson.steps().size()) {
                    pause(true);
                    play.active = false;
                    break;
                }
                index++;
                time = 0;
                begin();
            }
        }
    }

    private JournalLesson.Action action() { return lesson.steps().get(index).action(); }

    private void begin() {
        cursor = switch (action()) {
            case DIM, SAVE -> ((GlowGooScreen) panel).previewTarget(action() == JournalLesson.Action.SAVE);
            case LIMIT, INSTANT -> ((CreativeEnergyCellScreen) panel).previewTarget(action() == JournalLesson.Action.LIMIT);
            default -> null;
        };
        ItemLike held = switch (action()) {
            case GOO -> JDTEBlocks.ROCKMARROW_GOO.get();
            case FEED -> Items.SUGAR;
            case ORE -> Blocks.IRON_ORE;
            case HARVEST -> Items.IRON_PICKAXE;
            case WALL -> Blocks.STONE_BRICKS;
            case BRUSH, PAINT -> JDTEItems.GLOW_GOO_BRUSH.get();
            case CELL -> JDTEBlocks.CREATIVE_ENERGY_CELL.get();
            case LOAD -> JDTEBlocks.MINERAL_EXTRACTOR.get();
            default -> Items.AIR;
        };
        actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
    }

    private void apply() {
        if (cursor != null) {
            cursor.onClick(cursor.getX()+4, cursor.getY()+4);
        }
        switch (action()) {
            case WALL -> {
                for (int x=-1; x<=1; x++) for (int y=0; y<=1; y++)
                    stage.put(new BlockPos(x, y, 0), Blocks.STONE_BRICKS.defaultBlockState());
            }
            case BRUSH -> {
                panel = GlowGooScreen.preview(value -> light = value);
                panel.init(minecraft, width, height);
            }
            case SAVE -> { panel = null; cursor = null; }
            case PAINT -> result = tr("light") + "   " + light + " / 15";
            case CELL -> stage.put(BlockPos.ZERO, JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
            case LOAD -> stage.put(BlockPos.ZERO.east(), JDTEBlocks.MINERAL_EXTRACTOR.get().defaultBlockState());
            case OPEN -> {
                panel = CreativeEnergyCellScreen.preview(actor.getInventory());
                panel.init(minecraft, width, height);
            }
            case CLOSE -> {
                var menu = ((CreativeEnergyCellScreen)panel).getMenu();
                result = tr("per_second") + (menu.isInstantTransfer() ? " ✓" : " ×") + "     "
                        + tr("uncapped") + (menu.isIgnoreTransferLimit() ? " ✓" : " ×");
                panel = null;
            }
            case GOO -> stage.put(BlockPos.ZERO.west(), JDTEBlocks.ROCKMARROW_GOO.get().defaultBlockState());
            case FEED -> stage.put(BlockPos.ZERO.west(), JDTEBlocks.ROCKMARROW_GOO.get().defaultBlockState()
                    .setValue(com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base.ALIVE, true));
            case ORE -> stage.put(BlockPos.ZERO, Blocks.IRON_ORE.defaultBlockState());
            case ROCK -> stage.put(BlockPos.ZERO, JDTEBlocks.MINERAL_MOTHER_ROCK.get().defaultBlockState());
            case GROW -> stage.put(BlockPos.ZERO.above(), JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get().defaultBlockState()
                    .setValue(MineralCrystalClusterBlock.AGE, 2));
            case HARVEST -> stage.remove(BlockPos.ZERO.above());
            default -> {}
        }
    }

    @Override public void onClose() { minecraft.popGuiLayer(); }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE -> toggle();
            case GLFW.GLFW_KEY_RIGHT -> seek(index+1);
            case GLFW.GLFW_KEY_LEFT -> seek(index-1);
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }

    private void drawStage(GuiGraphics g) {
        int size = Math.min(49, Math.min((height-90)/4, width/9));
        int mid = height/2-12;
        var pose = g.pose();
        g.flush();
        pose.pushPose();
        pose.translate(width/2+size, mid+size, 80);
        pose.scale(size,-size,size);
        pose.mulPose(Axis.XP.rotationDegrees(26));
        pose.mulPose(Axis.YP.rotationDegrees(150));
        pose.translate(-.5,0,-.5);
        for (int x=-2; x<=3; x++) for (int z=-1; z<=1; z++) {
            pose.pushPose();
            pose.translate(x,-.25,z);
            pose.scale(1,.25f,1);
            JournalScene.renderBlock(g, Blocks.SMOOTH_STONE.defaultBlockState());
            pose.popPose();
        }
        for (var entry : stage.entrySet()) {
            var p = entry.getKey();
            pose.pushPose();
            pose.translate(p.getX(), p.getY(), p.getZ());
            JournalScene.renderBlock(g, entry.getValue());
            pose.popPose();
        }
        g.flush();
        if (action() == JournalLesson.Action.PAINT && time >= 20) {
            for (var p : stage.keySet()) {
                int frame = time-20 - (p.getX()+1)*5;
                if (frame >= 0) com.jdte.client.GooSpreadRenderer.drawSample(g, p, Math.min(15, frame));
            }
            g.flush();
        }
        pose.popPose();
        float swing = Math.clamp((time - 11)/16f, 0, 1);
        actor.attackAnim = actor.oAttackAnim = swing;
        actor.yBodyRot = 126;
        actor.yHeadRot = actor.yHeadRotO = 130;
        InventoryScreen.renderEntityInInventory(g, width/2f - 1.85f*size + 12*(float)Math.sin(swing*Math.PI),
                mid+size*1.12f, size*1.25f, new Vector3f(), new Quaternionf().rotateZ((float)Math.PI), null, actor);
        if (!result.isEmpty()) g.drawCenteredString(font, result, width/2, 31, 0xffffda78);
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fillGradient(0,0,width,height,0xff183144,0xff27535a);
        if (panel == null) drawStage(g);
        else {
            float scale = Math.min(1, Math.min((width-20)/260f, (height-86)/205f));
            var pose = g.pose();
            pose.pushPose();
            pose.translate(width*(1-scale)/2, height*(1-scale)/2-12, 0);
            pose.scale(scale, scale, 1);
            if (panel instanceof CreativeEnergyCellScreen cell) cell.renderPreview(g, partial);
            else panel.render(g, -999, -999, partial);
            if (cursor != null) {
                int x = cursor.getX(), y = cursor.getY();
                pose.pushPose();
                pose.translate(0,0,375);
                g.renderOutline(x-2,y-2,cursor.getWidth()+4,cursor.getHeight()+4,0xffffce57);
                g.drawString(font, "◀", x+cursor.getWidth()+4+Math.max(0,20-time)*2, y+5, 0xffffcf6b);
                pose.popPose();
            }
            pose.popPose();
        }
        g.drawCenteredString(font, tr(time == LENGTH ? "complete" : "demo") + "   /   " + title.getString(), width/2, 10, 0xffffeabf);
        int left = width/2 - 145;
        int count = lesson.steps().size();
        g.fill(left, height-35, left+290, height-33, 0xff52787b);
        g.fill(left, height-35, left+290*(index*LENGTH+time)/(count*LENGTH), height-33, 0xffedc474);
        var caption = (index+1) + "/" + count + "   " + lesson.steps().get(index).caption();
        var lines = font.split(Component.literal(caption), width-20);
        for (int i=0;i<lines.size();i++) g.drawCenteredString(font, lines.get(i), width/2,
                height-38-(lines.size()-i)*11, 0xfff8f6dd);
    }
}
