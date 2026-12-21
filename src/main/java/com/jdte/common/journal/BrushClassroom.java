package com.jdte.common.journal;

import com.jdte.common.blocks.GlowCoating;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class BrushClassroom {
    public static final BlockPos WALL = new BlockPos(8, -59, 8);
    public static final BlockPos FIRST = WALL.east(2);
    public static final BlockPos LAST = WALL.west(2).above(2);
    public static final Vec3 START = new Vec3(WALL.getX()+.5, WALL.getY(), WALL.getZ()-3);

    private BrushClassroom() {}

    public static boolean target(int x, int y) {
        return Math.abs(x) <= 2 && y >= 0 && y < 3;
    }

    public static boolean matches(ServerLevel level) { return mistakes(level) == 0; }

    public static int mistakes(ServerLevel level) {
        int errors = 0;
        var chunk = level.getChunkAt(WALL);
        for (int x=-3; x<=3; x++) for (int y=-1; y<=3; y++) {
            var pos = WALL.offset(x,y,0);
            if (!chunk.getBlockState(pos).is(target(x,y) ? Blocks.STONE_BRICKS : Blocks.WAXED_CUT_COPPER)) return -1;
            if (target(x,y) != GlowCoating.isPainted(chunk,pos)
                    || GlowCoating.at(chunk,pos) != (target(x,y) ? 13 : 0)) errors++;
        }
        return errors;
    }

    public static void build(ServerLevel level) {
        // A fresh flat dimension only needs the floor and the set in the centre chunk.
        for (int x=-6; x<=6; x++) for (int z=-8; z<=3; z++) {
            for (int y=-1; y<=3; y++) {
                BlockState state = block(x,y,z).defaultBlockState();
                if (!state.isAir()) level.setBlock(WALL.offset(x,y,z), state, Block.UPDATE_CLIENTS);
            }
        }
    }

    public static void equip(ServerPlayer player, int mode) {
        player.getInventory().clearContent();
        var brush = new ItemStack(JDTEItems.GLOW_GOO_BRUSH.get());
        if (mode == 3) brush.set(com.jdte.setup.JDTEDataComponents.BRUSH_LIGHT.get(), 13);
        player.getInventory().selected = mode >= 2 ? 1 : 0;
        player.getInventory().setItem(1, brush);
        player.inventoryMenu.broadcastFullState();
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(player.getInventory().selected));
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    private static Block block(int x, int y, int z) {
        if (z == 0 && target(x,y)) return Blocks.STONE_BRICKS;
        if (z == 0 && Math.abs(x) <= 3 && y <= 3) return Blocks.WAXED_CUT_COPPER;
        if (y == -1) {
            if (Math.abs(x) == 5 && z == 0) return Blocks.MOSS_BLOCK;
            if (Math.abs(x) == 3) return Blocks.WAXED_OXIDIZED_CUT_COPPER;
            return Math.abs(x) <= 2 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_DEEPSLATE;
        }
        if (Math.abs(x) == 4 && z == 0 && y <= 3) return Blocks.POLISHED_DEEPSLATE;
        if (Math.abs(x) == 5 && z == 0 && y == 0) return Blocks.FLOWERING_AZALEA;
        return Blocks.AIR;
    }
}
