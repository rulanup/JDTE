package com.jdte.client.journal;

import com.jdte.common.blocks.GlowCoating;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BrushClassroom {
    static final String SAVE = "JDTE-Glow-Workshop";
    static final long SEED = 0x4a445445474c4f57L;
    static final BlockPos WALL = new BlockPos(8, -59, 8);
    static final BlockPos FIRST = WALL.east(2);
    static final BlockPos LAST = WALL.west(2).above(2);
    static final Vec3 START = new Vec3(WALL.getX()+.5, WALL.getY(), WALL.getZ()-3);

    private BrushClassroom() {}

    static boolean target(int x, int y) {
        return Math.abs(x) <= 2 && y >= 0 && y < 3;
    }

    static boolean matches(ServerLevel level) {
        for (int x=-3; x<=3; x++) for (int y=-1; y<=3; y++) {
            var pos = WALL.offset(x,y,0);
            var chunk = level.getChunkAt(pos);
            if (target(x,y) != GlowCoating.isPainted(chunk,pos)
                    || GlowCoating.at(chunk,pos) != (target(x,y) ? 13 : 0)) return false;
        }
        return true;
    }

    /** Only called on the owning integrated server thread, before the first demonstration input. */
    static void reset(ServerPlayer player) {
        var level = player.serverLevel();
        level.setDayTime(12600);
        level.setWeatherParameters(60000, 0, false, false);
        for (int x=-6; x<=6; x++) for (int z=-8; z<=3; z++) {
            for (int y=-1; y<=5; y++) {
                var p = WALL.offset(x,y,z);
                GlowCoating.clear(level.getChunkAt(p), p);
                BlockState block = block(x,y,z).defaultBlockState();
                if (!level.getBlockState(p).equals(block)) level.setBlock(p, block, Block.UPDATE_CLIENTS);
            }
        }
        // Older workshops could drop unsupported azaleas onto the demonstration floor.
        level.getEntitiesOfClass(ItemEntity.class, new AABB(WALL).inflate(10, 4, 9),
                drop -> drop.getItem().is(Blocks.FLOWERING_AZALEA.asItem())).forEach(ItemEntity::discard);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getInventory().selected = 0;
        player.getInventory().setItem(1, new ItemStack(JDTEItems.GLOW_GOO_BRUSH.get()));
        player.inventoryMenu.broadcastFullState();
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(START.x, START.y, START.z, 0, 2);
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
