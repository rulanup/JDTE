package com.jdte.client.journal;

import net.neoforged.neoforge.client.model.data.ModelData;
import com.jdte.common.blocks.*;
import com.jdte.setup.JDTEBlocks;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Small baked-model dioramas. No block entity creation, chunk access or world ticking. */
final class JournalScene {
    private record Cell(BlockPos pos, BlockState state, int start, int end) {}
    private final List<Cell> cells = new ArrayList<>();
    private float yaw = -34, pitch = 24;
    private long epoch = Util.getMillis();
    private long paused = -1;
    private boolean cutaway;
    private int duration = 5200;

    static JournalScene forPage(String id, String icon) {
        var scene = new JournalScene();
        switch (id) {
            case "large-greenhouse" -> scene.structure(JDTEBlocks.LARGE_GREENHOUSE_PART.get());
            case "mineral-extractor" -> scene.structure(JDTEBlocks.LARGE_MINERAL_EXTRACTOR_PART.get());
            case "life-synthesis-vat" -> scene.structure(JDTEBlocks.LIFE_SYNTHESIS_PART.get());
            case "rockmarrow-goo", "getting-started", "crystal-incubator" -> scene.growth();
            case "parasitic-goo" -> {
                for (int x = -1; x <= 1; x++) scene.put(x, 0, 0, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                scene.put(-1, 1, 0, Blocks.BARREL.defaultBlockState(), 350);
                scene.put(1, 1, 0, Blocks.BARREL.defaultBlockState(), 700);
                scene.put(0, 1, 0, JDTEBlocks.GOO_CONTROLLER.get().defaultBlockState(), 1200);
            }
            case "glow-goo" -> {
                for (int x = -1; x <= 1; x++) for (int y = 0; y < 2; y++)
                    scene.put(x, y, 0, Blocks.STONE_BRICKS.defaultBlockState(), 150 * (x + 1 + y * 3));
                scene.put(0, 0, 1, JDTEBlocks.GLOW_GOO.get().defaultBlockState(), 1100);
            }
            default -> {
                var item = JournalLayout.item(icon).getItem();
                if (!(item instanceof net.minecraft.world.item.BlockItem blockItem)
                        || !(blockItem.getBlock() instanceof com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock machine))
                    return null;
                var state = machine.defaultBlockState();
                if (state.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) return null;
                if (state.hasProperty(BlockStateProperties.FACING))
                    state = state.setValue(BlockStateProperties.FACING,Direction.SOUTH);
                scene.put(0,0,0,state,0);
            }
        }
        return scene;
    }

    private void growth() {
        cells.add(new Cell(BlockPos.ZERO, Blocks.IRON_ORE.defaultBlockState(), 0, 1200));
        put(-1, 0, 0, JDTEBlocks.ROCKMARROW_GOO.get().defaultBlockState(), 300);
        put(0, 0, 0, JDTEBlocks.MINERAL_MOTHER_ROCK.get().defaultBlockState(), 1200);
        for (int i = 0; i < 4; i++) {
            var state = JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.UP)
                    .setValue(MineralCrystalClusterBlock.TINY, i == 0)
                    .setValue(MineralCrystalClusterBlock.AGE, Math.max(0, i-1));
            cells.add(new Cell(BlockPos.ZERO.above(), state, 1700 + 600*i, i == 3 ? 5000 : 2300 + 600*i));
        }
    }

    private void structure(MultiblockPartBlock part) {
        var shape = part.structure();
        var front = Direction.SOUTH;
        var base = new BlockPos(0, 0, 1);
        var template = part.defaultBlockState().setValue(MultiblockPartBlock.FACING, front);
        for (int y = 0; y < shape.height(); y++) {
            for (int d = 0; d < 3; d++) for (int x = -1; x <= 1; x++) {
                var p = MultiblockStructure.position(base, front, x, d, y);
                var state = p.equals(base) ? shape.controllerBlock().defaultBlockState().setValue(BlockStateProperties.FACING, front)
                        : part.withLayer(template.setValue(MultiblockPartBlock.X, MultiblockPartBlock.HorizontalPart.fromOffset(x))
                                .setValue(MultiblockPartBlock.DEPTH, MultiblockPartBlock.DepthPart.fromOffset(d)), y);
                cells.add(new Cell(p, state, p.equals(base) ? 0 : 350 + y * 820 + (2-d)*150 + (1+x)*48, duration));
            }
        }
    }

    private void put(int x, int y, int z, BlockState state, int start) {
        cells.add(new Cell(new BlockPos(x,y,z), state, start, duration));
    }

    void rotate(double dx, double dy) {
        yaw += (float) dx;
        pitch = Math.clamp(pitch + (float) dy, -12, 68);
    }

    boolean singleMachine() { return cells.size() == 1; }
    boolean paused() { return paused >= 0; }
    boolean cutaway() { return cutaway; }
    void layer() { cutaway = !cutaway; }
    void reset() { epoch = Util.getMillis(); paused = -1; yaw = -34; pitch = 24; cutaway = false; }
    void toggle() {
        if (paused()) {
            epoch += Util.getMillis() - paused;
            paused = -1;
        } else paused = Util.getMillis();
    }

    void draw(GuiGraphics g, int x, int y) {
        long t = ((paused() ? paused : Util.getMillis()) - epoch) % duration;
        g.fill(x, y, x+190, y+94, 0x367bb7bd);
        for (int i = 5; i < 190; i += 10) g.fill(x+i, y, x+i+1, y+94, 0x14529396);
        for (int i = 5; i < 94; i += 10) g.fill(x, y+i, x+190, y+i+1, 0x14529396);
        if (!singleMachine()) g.fill(x, y+93, x+(int)(190*t/duration), y+94, 0xff438f8b);
        g.flush();
        var pose = g.pose();
        pose.pushPose();
        int unit = singleMachine() ? 48 : cells.size() >= 18 ? 19 : 24;
        pose.translate(x+95, y+46, 110);
        pose.scale(unit, -unit, unit);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-.5, singleMachine() ? -.5 : -1, -.5);
        for (var cell : cells) {
            var p = cell.pos;
            if (t < cell.start || t >= cell.end || cutaway && p.getY() > 0) continue;
            float drop = singleMachine() ? 0 : Math.max(0, 1 - (t - cell.start) / 280f);
            pose.pushPose();
            pose.translate(p.getX(), p.getY() + .45 * drop * drop, p.getZ());
            renderBlock(g, cell.state);
            pose.popPose();
        }
        g.flush();
        pose.popPose();
    }

    static void renderBlock(GuiGraphics g, BlockState state) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, g.pose(), g.bufferSource(),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
    }
}
