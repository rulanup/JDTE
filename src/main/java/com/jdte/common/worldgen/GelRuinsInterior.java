package com.jdte.common.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;

import static net.minecraft.world.level.block.Blocks.*;

/** Static machinery, pipe runs and work bays. No machine tickers or extra inventories. */
final class GelRuinsInterior {
    private final GelRuinsPlan plan;
    private final Block conduit;
    private final Block frame;
    private final Block line;
    private final Block lamp;

    GelRuinsInterior(GelRuinsPlan plan, GelRuinsVariant variant) {
        this.plan = plan;
        conduit = switch (variant) {
            case OVERWORLD -> WAXED_OXIDIZED_CUT_COPPER;
            case NETHER -> RED_NETHER_BRICKS;
            case END -> PURPUR_BLOCK;
        };
        frame = variant == GelRuinsVariant.END ? POLISHED_BASALT : DEEPSLATE_TILES;
        line = variant == GelRuinsVariant.NETHER ? ORANGE_STAINED_GLASS : LIME_STAINED_GLASS;
        lamp = variant == GelRuinsVariant.NETHER ? OCHRE_FROGLIGHT : VERDANT_FROGLIGHT;
    }

    private void box(int x, int y, int z, int u, int v, int w, Block block) {
        plan.box(x, y, z, u, v, w, block.defaultBlockState());
    }

    private void put(int x, int y, int z, Block block) {
        box(x, y, z, x, y, z, block);
    }

    private void stair(int x, int y, int z, Direction facing) {
        plan.box(x, y, z, x, y, z, STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing));
    }

    void furnish() {
        pumpHall();
        laboratories();
        // The four ordinary corner caches have broken surrounds and a visible reading light.
        for (int x : new int[]{24,124}) for (int z : new int[]{25,124}) {
            box(x-2,1,z-1,x+2,1,z-1,frame);
            for (int sign : new int[]{-1,1}) {
                put(x+sign*2,2,z-1,conduit);
                stair(x+sign*2,1,z,Direction.NORTH);
            }
            put(x,2,z-1,OCHRE_FROGLIGHT);
            put(x,3,z-1,CHISELED_TUFF_BRICKS);
        }
    }

    private void pumpHall() {
        // The shaft sits directly under the suspended drop. Concentric rings lead to four return lines.
        for (int dx=-9;dx<=9;dx++) for (int dz=-9;dz<=9;dz++) {
            int r=dx*dx+dz*dz;
            int x=72+dx, z=72+dz;
            if (r>=62 && r<=80) put(x,-12,z,conduit);
            if (r<=37) {
                box(x,-12,z,x,-11,z,frame);
                put(x,-10,z,r<24 ? conduit : POLISHED_TUFF);
                if (r>=26 && (dx==0 || dz==0)) put(x,-10,z,lamp);
                box(x,-2,z,x,-1,z,r<25 ? frame : conduit);
            }
            if (r>20) continue;
            boolean strut = dx==0 || dz==0;
            box(x,-9,z,x,-3,z,r<=6 ? SLIME_BLOCK : r<=11 ? lamp : strut ? frame : line);
            if (r>11) for (int y : new int[]{-9,-4}) put(x,y,z,WAXED_EXPOSED_CUT_COPPER);
        }
        for (int i=49;i<=94;i++) {
            if (Math.abs(i-72)<=6) continue;
            for (int offset : new int[]{-1,1}) {
                put(i,-12,72+offset,frame);
                put(72+offset,-12,i,frame);
                put(i,-2,72+offset,i%5==0 ? WAXED_EXPOSED_CUT_COPPER : conduit);
                put(72+offset,-2,i,i%5==0 ? WAXED_EXPOSED_CUT_COPPER : conduit);
            }
            put(i,-13,72,i%4==0 ? lamp : SLIME_BLOCK);
            put(72,-13,i,i%4==0 ? lamp : SLIME_BLOCK);
            put(i,-12,72,line);
            put(72,-12,i,line);
            if (i%6==0) {
                put(i,-3,72,OCHRE_FROGLIGHT);
                put(72,-3,i,OCHRE_FROGLIGHT);
            }
        }

        // Tall arch bays, pilasters and hanging work lights leave the lower four blocks clear.
        for (int x : new int[]{60,84}) for (int z : new int[]{60,72,84}) {
            box(x-1,-11,z-1,x+1,-10,z+1,frame);
            box(x,-9,z,x,-3,z,CHISELED_TUFF_BRICKS);
            for (int side : new int[]{-1,1}) {
                put(x+side,-9,z,conduit);
                put(x+side,-8,z,OCHRE_FROGLIGHT);
                put(x+side,-7,z,frame);
                for (int j=1;j<=3;j++) {
                    box(x+side*j,-7+j,z,x+side*j,-2,z,POLISHED_TUFF);
                    box(x,-7+j,z+side*j,x,-2,z+side*j,POLISHED_TUFF);
                }
            }
            box(x,-3,z-6,x,-1,z+6,frame);
            box(x-6,-3,z,x+6,-1,z,frame);
            for (int sx : new int[]{-5,5}) {
                if (x+sx==55 && z==84) continue;
                put(x+sx,-4,z,CHAIN);
                put(x+sx,-5,z,OCHRE_FROGLIGHT);
                put(x+sx,-6,z,conduit);
            }
        }
        // Lined inspection shaft, with light on every third stair.
        for (int i=1;i<=12;i++) for (int x : new int[]{52,57}) {
            box(x,-i,77+i,x,Math.min(0,3-i),77+i,frame);
            put(x,1-i,77+i,i%3==0 ? OCHRE_FROGLIGHT : conduit);
        }
        for (int x=50;x<=93;x+=6) {
            for (int z : new int[]{49,94}) {
                box(x,-11,z,x,-1,z,frame);
                box(x,-8,z,x,-6,z,conduit);
                put(x,-7,z,OCHRE_FROGLIGHT);
            }
        }
        // Recessed wall panels with a leaking seam on the intake side.
        for (int x : new int[]{49,94}) {
            for (int z=50;z<94;z++) {
                put(x,-11,z,frame);
                put(x,-3,z,conduit);
                if (z%6==0) {
                    box(x,-10,z,x,-4,z,CHISELED_TUFF_BRICKS);
                    put(x,-8,z,lamp);
                } else if (z%6==3) {
                    box(x,-9,z,x,-5,z,frame);
                    put(x,-7,z,WAXED_EXPOSED_CUT_COPPER);
                }
            }
        }
        for (int x : new int[]{52,91}) {
            box(x,-2,53,x,-2,90,conduit);
            for (int z=54;z<=90;z+=6) put(x,-2,z,WAXED_EXPOSED_CUT_COPPER);
        }
        for (int x=62;x<=70;x++) {
            put(x,-12,82+(x%3),MOSSY_STONE_BRICKS);
            if (x%3==0) put(x,-11,82,MOSSY_COBBLESTONE);
        }
        // Filter banks, a ruptured specimen tube and a cataloguing desk.
        for (int z : new int[]{55,65,78,88}) {
            tube(91,-12,z,z==78);
            if (z<78) tube(52,-12,z,false);
        }
        for (int x : new int[]{55,64,77,86}) shelves(x,-12,x<70 ? 50 : 92);
        desk(64,-12,55);
        desk(80,-12,88);
        for (int z=77;z<=81;z++) {
            put(89,-12,z,SLIME_BLOCK);
            if (z%2==1) put(88,-12,z,line);
        }
    }

    private void tube(int x,int floor,int z,boolean broken) {
        for (int y=1;y<=8;y++) {
            int h=floor+y;
            boolean rim=y<=2 || y>=7;
            box(x-1,h,z-1,x+1,h,z+1,rim ? frame : CYAN_STAINED_GLASS);
            put(x,h,z,y%3==0 ? SLIME_BLOCK : lamp);
            for (int i : new int[]{-1,1}) {
                put(x+i,h,z-1,conduit);
                put(x+i,h,z+1,conduit);
            }
            if (broken && y>=3 && y<=5) put(x-1,h,z,AIR);
        }
        box(x,floor+9,z,x,floor+11,z,conduit);
    }

    private void shelves(int x,int y,int z) {
        box(x-3,y+1,z,x+3,y+4,z,BOOKSHELF);
        for (int dx : new int[]{-3,0,3}) box(x+dx,y+1,z,x+dx,y+5,z,frame);
        box(x-3,y+5,z,x+3,y+5,z,conduit);
        put(x,y+3,z,OCHRE_FROGLIGHT);
    }

    private void desk(int x,int y,int z) {
        box(x-3,y+1,z,x+3,y+1,z,DARK_OAK_PLANKS);
        for (int dx : new int[]{-3,3}) put(x+dx,y+2,z,BOOKSHELF);
        put(x-1,y+2,z,CARTOGRAPHY_TABLE);
        put(x+2,y+2,z,OCHRE_FROGLIGHT);
        stair(x,y+1,z+2,Direction.SOUTH);
    }

    private void laboratories() {
        // Side aisles stay clear of the planting beds, phase panels and the working glow demonstration.
        shelves(32,0,50);
        desk(34,0,73);
        shelves(113,0,50);
        desk(117,0,61);
        desk(110,0,84);
        for (int z : new int[]{54,66,78,90}) {
            tube(20,0,z,z==78);
            if (z!=78) tube(124,0,z,z==66);
        }
        for (int x : new int[]{55,67,79}) {
            for (int z : new int[]{29,37}) {
                box(x-3,0,z-2,x+3,0,z+2,frame);
                for (int dx : new int[]{-2,2}) {
                    put(x+dx,1,z,conduit);
                    put(x+dx,2,z,OCHRE_FROGLIGHT);
                    put(x+dx,3,z,frame);
                }
            }
        }
        for (int x : new int[]{29,114}) {
            int supply = x==29 ? 20 : 124;
            box(supply,11,54,supply,11,90,conduit);
            for (int z : new int[]{56,72,88}) {
                box(x-9,12,z,x+9,12,z,conduit);
                for (int dx : new int[]{-9,9}) {
                    box(x+dx,0,z,x+dx,12,z,frame);
                    put(x+dx,3,z,conduit);
                    put(x+dx,4,z,OCHRE_FROGLIGHT);
                }
                for (int dx : new int[]{-8,0,8}) {
                    box(x+dx,7,z,x+dx,11,z,CHAIN);
                    put(x+dx,6,z,OCHRE_FROGLIGHT);
                    put(x+dx,5,z,frame);
                }
            }
        }
    }
}
