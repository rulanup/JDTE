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


import com.jdte.client.journal.JournalLesson.Action;

import static com.jdte.client.journal.JournalScreen.tr;

abstract class JournalStageScreen extends Screen {
    final Map<BlockPos, BlockState> stage = new LinkedHashMap<>();
    private RemotePlayer actor;
    Screen panel;
    AbstractWidget cursor;
    LessonState state;
    int time, yaw = 150;
    private int light;
    private Action current;
    private String result = "";

    JournalStageScreen(String title) {
        super(Component.literal(title));
    }

    void resetStage() {
        if (actor == null) {
            actor = new RemotePlayer(minecraft.level, new GameProfile(
                    UUID.fromString("ffa1349b-ef78-4612-b922-d962c0578019"), "JDTE"));
        }
        stage.clear();
        state = new LessonState();
        result = "";
        panel = null;
        current = null;
        cursor = null;
        time = 0;
        light = 15;
        actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private AbstractWidget target(Action action) {
        return switch (action) {
            case DIM, SAVE -> panel instanceof GlowGooScreen glow ? glow.previewTarget(action == Action.SAVE) : null;
            case BRIGHTEN -> panel instanceof GlowGooScreen glow ? glow.previewIncrease() : null;
            case LIMIT, INSTANT -> panel instanceof CreativeEnergyCellScreen cell ? cell.previewTarget(action == Action.LIMIT) : null;
            default -> null;
        };
    }

    private float panelScale() {
        return Math.max(.1f, Math.min(1, Math.min((width-20)/260f, (height-104)/205f)));
    }

    Action clicked(double x, double y) {
        float scale = panelScale();
        double localX = (x-width*(1-scale)/2)/scale, localY = (y-height*(1-scale)/2+12)/scale;
        for (var action : Action.values()) {
            var widget = target(action);
            if (widget != null && widget.isMouseOver(localX, localY)) return action;
        }
        return null;
    }

    void prepare(Action action, int angle) {
        yaw = angle;
        current = action;
        cursor = target(action);
        ItemLike held = switch (action) {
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

    boolean perform(Action action) {
        if (action != current || !state.accept(action)) return false;
        if (cursor != null) {
            cursor.onClick(cursor.getX()+4, cursor.getY()+4, 0);
        }
        switch (action) {
            case WALL -> {
                for (int x=-1; x<=1; x++) for (int y=0; y<=1; y++)
                    stage.put(new BlockPos(x, y, 0), Blocks.STONE_BRICKS.defaultBlockState());
            }
            case BRUSH -> {
                panel = GlowGooScreen.preview(light, value -> light = value);
                panel.init(minecraft, width, height);
            }
            case SAVE -> { panel = null; cursor = null; }
            case PAINT -> result = tr("light") + "   " + light + " / 15";
            case CELL -> stage.put(BlockPos.ZERO, JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
            case LOAD -> stage.put(BlockPos.ZERO.east(), JDTEBlocks.MINERAL_EXTRACTOR.get().defaultBlockState());
            case OPEN -> {
                panel = CreativeEnergyCellScreen.preview(actor.getInventory(), state.instant, state.uncapped);
                panel.init(minecraft, width, height);
            }
            case CLOSE -> {
                var menu = ((CreativeEnergyCellScreen)panel).getMenu();
                if (menu.isInstantTransfer() != state.instant || menu.isIgnoreTransferLimit() != state.uncapped) return false;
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
        cursor = null;
        return switch (action) {
            case DIM, BRIGHTEN -> ((GlowGooScreen) panel).previewLight() == state.light;
            case SAVE -> light == state.light;
            case INSTANT, LIMIT -> {
                var menu = ((CreativeEnergyCellScreen)panel).getMenu();
                yield menu.isInstantTransfer() == state.instant && menu.isIgnoreTransferLimit() == state.uncapped;
            }
            case ROCK -> stage.get(BlockPos.ZERO).is(JDTEBlocks.MINERAL_MOTHER_ROCK.get());
            case HARVEST -> !stage.containsKey(BlockPos.ZERO.above()) && stage.get(BlockPos.ZERO).is(JDTEBlocks.MINERAL_MOTHER_ROCK.get());
            default -> true;
        };
    }


    @Override public void onClose() { minecraft.popGuiLayer(); }

    private void drawStage(GuiGraphics g) {
        int size = Math.min(49, Math.min((height-90)/4, width/9));
        int mid = height/2-12;
        var pose = g.pose();
        g.flush();
        pose.pushPose();
        pose.translate(width/2+size, mid+size, 80);
        pose.scale(size,-size,size);
        pose.mulPose(Axis.XP.rotationDegrees(26));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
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
        if (current == Action.PAINT && time >= 20) {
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
            float scale = panelScale();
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
    }
}
