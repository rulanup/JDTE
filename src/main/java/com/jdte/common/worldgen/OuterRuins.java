package com.jdte.common.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;

import static net.minecraft.world.level.block.Blocks.*;

/** Common circulation and service levels. Keep the lab, stair and vault footprints free of decoration. */
abstract class OuterRuins {
    final GelRuinsPlan plan;
    final Block stone, trim, accent, lamp, steps;

    OuterRuins(GelRuinsPlan plan, Block stone, Block trim, Block accent, Block lamp, Block steps) {
        this.plan = plan;
        this.stone = stone;
        this.trim = trim;
        this.accent = accent;
        this.lamp = lamp;
        this.steps = steps;
    }

    final void fill(int x, int y, int z, int u, int v, int w, Block block) {
        plan.box(x, y, z, u, v, w, block.defaultBlockState());
    }

    final void put(int x, int y, int z, Block block) {
        fill(x, y, z, x, y, z, block);
    }

    final void disk(int x, int y, int z, int radius, Block block) {
        for (int j = -radius; j <= radius; j++) {
            int half = (int)Math.sqrt(radius * radius - j * j);
            fill(x-half, y, z+j, x+half, y, z+j, block);
        }
    }

    final void ring(int x, int y, int z, int r, int width, Block block) {
        int inner = r - width;
        for (int j = -r; j <= r; j++) {
            int half = (int)Math.sqrt(r*r - j*j);
            int gap = (int)Math.sqrt(Math.max(0, inner*inner - j*j));
            fill(x-half, y, z+j, x-gap, y, z+j, block);
            fill(x+gap, y, z+j, x+half, y, z+j, block);
        }
    }

    final void drop(int x, int y, int z, int radius, Block glass) {
        for (int dy = -radius; dy <= radius; dy++) {
            int r = (int)Math.sqrt(radius*radius + 1 - dy*dy);
            disk(x,y+dy,z,r,glass);
            if (r>0) disk(x,y+dy,z,r-1,dy%3 == 0 ? lamp : SLIME_BLOCK);
        }
        for (int i=1; i<=radius; i++) put(x,y+radius+i,z,glass);
    }

    private void stairs(int x, int y, int z, int endX, Direction facing) {
        plan.box(x,y,z,endX,y,z,steps.defaultBlockState().setValue(StairBlock.FACING,facing));
    }

    final void draw() {
        // Intersecting round decks leave notches between the wings. Outlying caches have their own piers.
        for (int z=9;z<=135;z++) {
            int half = Math.min(62, (int)Math.sqrt(68*68-(z-72)*(z-72)));
            fill(72-half,-2,z,72+half,-1,z,stone);
            fill(72-half,0,z,72+half,0,z,trim);
            fill(72-half,1,z,72+half,6,z,AIR);
            for (int x : new int[]{72-half,72+half}) {
                put(x,0,z,accent);
                if (z%8==0) fill(x-1,-21,z,x+1,-1,z+1,stone);
            }
        }
        for (int x : new int[]{24,124}) for (int z : new int[]{25,124}) {
            for (int h=0;h<=6;h++) disk(x,-h,z,12-h,h==0 ? trim : h==2 ? accent : stone);
            for (int h=7;h<=22;h++) disk(x,-h,z,Math.max(1,7-h/3),h==10 ? accent : stone);
            ring(x,0,z,10,1,accent);
            // Two spokes connect each satellite to the central disc.
            int towardX=x<72 ? 1 : -1, towardZ=z<72 ? 1 : -1;
            for (int d=8;d<=27;d++) {
                int u=x+towardX*d, w=z+towardZ*d;
                fill(u,-1,z-3,u,0,z+3,stone);
                fill(x-3,-1,w,x+3,0,w,stone);
                if (d%6==0) {
                    plan.light(u,0,z,15);
                    plan.light(x,0,w,15);
                }
            }
        }
        ring(72,0,72,28,2,accent);
        ring(72,0,72,30,1,stone);
        for (int x : new int[]{19,64,80,126}) fill(x,0,46,x,0,100,accent);
        for (int z : new int[]{45,98,128}) fill(51,0,z,93,0,z,accent);
        // An enclosed service basement with a four-wide stair opening.
        fill(48,-13,48,95,-1,95,stone);
        fill(49,-11,49,94,-1,94,AIR);
        for (int i=1;i<=12;i++) {
            fill(53,1-i,77+i,56,3,77+i,AIR);
            stairs(53,-i,77+i,56,Direction.NORTH);
        }
        fill(65,0,125,79,0,127,trim);
        for (int i=0;i<16;i++) {
            fill(65,-26,128+i,79,-i,128+i,stone);
            fill(65,1-i,128+i,79,6,128+i,AIR);
            stairs(66,-i,128+i,78,Direction.NORTH);
            for (int x : new int[]{65,79}) put(x,1-i,128+i,i%4==0 ? lamp : accent);
        }
        landmark();
        // Vault thresholds and hydraulic test doors are recessed in small gatehouses.
        for (int z : new int[]{112,118}) {
            for (int x : new int[]{57,65}) {
                fill(x,1,z,x,6,z,stone);
                put(x,4,z,lamp);
            }
            fill(57,7,z,65,7,z,accent);
            fill(59,8,z,63,8,z,stone);
            put(61,8,z,lamp);
        }
        for (int x : new int[]{57,65}) fill(x,6,112,x,6,118,trim);
        for (int z=98;z<=126;z++) {
            fill(69,0,z,75,0,z,stone);
            for (int x : new int[]{68,76}) put(x,0,z,z%5==0 ? lamp : accent);
        }
        // The west stair climbs north to the rear vault. No supports are placed inside either flight.
        for (int i=1;i<=32;i++) {
            int z=89-i-(i>16 ? 1 : 0);
            fill(42,i-1,z,45,i-1,z,stone);
            stairs(42,i,z,45,Direction.NORTH);
            for (int x : new int[]{41,46}) {
                put(x,i,z,accent);
                if (i%4==0) put(x,i+1,z,lamp);
            }
        }
        fill(42,1,72,45,16,72,stone);
        fill(41,31,52,79,31,55,stone);
        fill(41,32,52,79,32,55,trim);
        fill(66,32,41,78,32,52,trim);
        for (int x : new int[]{42,54,65,78}) {
            fill(x,1,53,x+1,31,54,stone);
            for (int y=5;y<31;y+=7) fill(x-1,y,52,x+2,y,55,accent);
            plan.light(x,32,54,15);
        }
        for (int x : new int[]{67,77}) fill(x,1,42,x,31,42,stone);
        for (int[] post : new int[][]{{65,127},{100,58},{100,60},{43,58},{50,43},{95,110}}) {
            fill(post[0],1,post[1],post[0],3,post[1],stone);
            put(post[0],4,post[1],lamp);
        }
    }

    abstract void landmark();
}
