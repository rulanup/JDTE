package com.jdte.common.worldgen;

import net.minecraft.world.level.block.Block;

import static net.minecraft.world.level.block.Blocks.*;

/** A stripped blast furnace with a split tapping bell and a partly collapsed hot-blast main. */
final class NetherFoundry extends OuterRuins {
    private static final Block BAND = CHISELED_POLISHED_BLACKSTONE;
    private static final Block BRASS = WAXED_EXPOSED_CUT_COPPER;
    private static final Block HOT = ORANGE_STAINED_GLASS;

    NetherFoundry(GelRuinsPlan plan) {
        super(plan, POLISHED_BLACKSTONE_BRICKS, SMOOTH_BASALT, RED_NETHER_BRICKS,
                SHROOMLIGHT, POLISHED_BLACKSTONE_BRICK_STAIRS);
    }

    @Override void landmark() {
        // Excavate only the cavern, tall furnace and flues. The peak stays under the Nether ceiling.
        fill(11,1,12,134,27,132,AIR);
        fill(27,28,32,117,53,92,AIR);
        fill(53,54,51,91,71,93,AIR);
        for (int x : new int[]{24,124}) for (int z : new int[]{25,124}) {
            fill(x-11,1,z-11,x+11,16,z+11,AIR);
            for (int dx : new int[]{-8,8}) {
                int h=(x+z+dx)%6+5;
                fill(x+dx-1,1,z-1,x+dx+1,h,z+1,stone);
                put(x+dx,h+1,z,lamp);
                put(x+dx,h+2,z,BAND);
            }
        }

        furnace();
        for (int side : new int[]{-1,1}) {
            int x=72+side*34;
            flue(x,38,side<0?68:55,6);
            flue(x+side*17,39,side<0?41:47,4);
            // Riveted fire mains run above the mineral display and join a pair of risers.
            for (int i=0;i<=34;i++) {
                int u=72+side*i;
                int y=48-Math.max(0,i-24);
                fill(u,y-2,36,u,y+2,40,i%7==0 ? BRASS : accent);
                put(u,y,41,i%7==0 ? lamp : BAND);
            }
            for (int i=0;i<=17;i++) {
                int u=x+side*i;
                fill(u,26,37,u,28,41,i%4==0 ? BAND : BRASS);
            }
            shed(side);
            // Hot channels are glass-covered solid scenery. Only the demo sluice carries real lava.
            for (int z=89;z<=128;z++) {
                int u=72+side*(5+(z-89)/4);
                put(u,-1,z,lamp);
                put(u,0,z,HOT);
                put(u+side,0,z,BAND);
            }
        }
        for (int x : new int[]{50,94}) {
            for (int z : new int[]{101,122}) {
                fill(x-2,1,z-2,x+2,3,z+2,stone);
                fill(x-1,4,z-1,x+1,19,z+1,accent);
                for (int y : new int[]{4,10,16,19}) {
                    fill(x-2,y,z-2,x+2,y,z+2,BAND);
                    put(x,y,z+2,lamp);
                }
                for (int i=0;i<8;i++) {
                    int u=x+(x<72 ? i : -i);
                    fill(u,14+i/2,z,u,16+i/2,z,stone);
                }
            }
            fill(x,19,101,x,20,122,BRASS);
        }
        // Pass above the crown of the rear vault, then turn down into the throat.
        for (int z=38;z<=65;z++) {
            fill(70,46,z,74,50,z,z%6==0 ? BRASS : accent);
        }
        // Branch lines into the two small preheaters in front of the workshops.
        for (int side : new int[]{-1,1}) {
            int cx=72+side*37;
            for (int y=1;y<=14;y++) {
                int r=y<4 ? 7 : y<10 ? 6 : 5;
                ring(cx,y,107,r,1,y%4==1 ? BAND : accent);
                if (y>3 && y<9) {
                    fill(cx-2,y,111,cx+2,y,113,HOT);
                    fill(cx-2,y,110,cx+2,y,110,lamp);
                }
            }
            disk(cx,15,107,5,BAND);
            for (int z=95;z<=107;z++) fill(cx-1,15,z,cx+1,17,z,z%4==0 ? BRASS : stone);
            for (int z=50;z<=129;z++) {
                int x=72+side*22;
                for (int dx : new int[]{-2,2}) put(x+dx,0,z,stone);
                put(x,0,z,z%5==0 ? BRASS : BAND);
                if (z%8==0) put(x+1,0,z,lamp);
            }
            // A split hose trails thick, stationary gel over the platform.
            for (int i=0;i<14;i++) {
                int u=cx+side*(int)(Math.sin(i*.6)*2);
                int z=113+i;
                fill(u-1,0,z,u+1,0,z,HOT);
                put(u,-1,z,lamp);
                if (i<3) fill(u,1,z,u,5-i*2,z,HOT);
            }
        }
        for (int z : new int[]{105,115,120}) {
            for (int x : new int[]{77,87}) {
                fill(x,1,z,x,7,z,BAND);
                put(x,5,z,lamp);
            }
            fill(77,8,z,87,8,z,BRASS);
            fill(79,9,z,85,9,z,accent);
        }
        // Broken rail bridge and suspended chain lights frame the tapping floor.
        for (int x=50;x<=94;x++) {
            if (x>65 && x<83) continue;
            int y=19-(x>65 ? (94-x)/5 : 0);
            fill(x,y,121,x,y+1,123,stone);
            if (x%4==0) {
                fill(x,y-5,122,x,y-1,122,CHAIN);
                put(x,y-6,122,lamp);
            }
            put(x,y+2,123,BRASS);
        }
    }

    private void flue(int cx,int cz,int height,int r) {
        fill(cx-r-2,1,cz-r-2,cx+r+2,height+2,cz+r+2,AIR);
        for (int y=1;y<=height;y++) {
            int width = y<8 ? r+1 : y<height/2 ? r : r-1;
            boolean collar=y%10==0 || y==height-3 || y==height;
            ring(cx,y,cz,width+(collar?1:0),collar?2:1,collar ? BAND : y%10==1 ? BRASS : stone);
            for (int d : new int[]{-1,1}) {
                put(cx+d*width,y,cz,y%10==5 ? lamp : accent);
                put(cx,y,cz+d*width,y%10==5 ? lamp : accent);
            }
        }
        disk(cx,height-2,cz,r-2,lamp);
        for (int i=-2;i<=2;i++) {
            fill(cx+i,height-4,cz+r-1,cx+i,height+1,cz+r,AIR);
            fill(cx+i,height-5,cz+r-2,cx+i,height-3,cz+r-2,HOT);
        }
    }

    private void furnace() {
        disk(72,1,72,17,stone);
        disk(72,2,72,15,BAND);
        disk(72,3,72,13,lamp);
        disk(72,4,72,13,HOT);
        ring(72,4,72,16,2,BRASS);
        // Open belly, stepped shoulder, narrow throat and fractured crown.
        for (int y=18;y<=63;y++) {
            int r=y<26 ? 12+(y-18)/2 : y<36 ? 16 : Math.max(8,16-(y-36)/2);
            boolean belt=y==19 || y==27 || y==35 || y==46 || y==56 || y==63;
            ring(72,y,72,r+(belt?1:0),belt?3:2,belt ? BRASS : y%8==0 ? BAND : stone);
            if (y==18 || y==61) disk(72,y,72,r-2,lamp);
            if (y<33) {
                int aperture= Math.min(10, 34-y);
                fill(72-aperture,y,74,72+aperture,y,90,AIR);
            }
            for (int i=0;i<12;i++) {
                double a=Math.PI*i/6;
                int x=72+(int)Math.round(r*Math.cos(a)),z=72+(int)Math.round(r*Math.sin(a));
                if (y<33 && z>79 && Math.abs(x-72)<11) continue;
                fill(x-1,y,z-1,x+1,y,z+1,belt ? BAND : accent);
                put(x,y,z+1,y%6==0 ? lamp : BRASS);
            }
        }
        for (int i=0;i<12;i++) {
            double a=Math.PI*i/6;
            int x=72+(int)Math.round(8*Math.cos(a)),z=72+(int)Math.round(8*Math.sin(a));
            fill(x-1,64,z-1,x+1,64+(i*7)%6,z+1,stone);
        }
        for (int x : new int[]{59,85}) for (int z : new int[]{63,81}) {
            fill(x-2,1,z-2,x+2,30,z+2,stone);
            for (int y=3;y<29;y+=6) {
                fill(x-3,y,z-3,x+3,y+1,z+3,BAND);
                fill(x-1,y,z+3,x+1,y,z+3,lamp);
            }
            fill(x,2,z+2,x,27,z+2,BRASS);
        }
        // The luminous gel has frozen halfway through the rupture.
        drop(72,17,78,8,HOT);
        for (int i=-5;i<=5;i++) {
            int bottom=5+Math.abs(i)*2;
            fill(72+i,bottom,82,72+i,21,83,i%3==0 ? lamp : RED_STAINED_GLASS);
            fill(72+i,bottom,84,72+i,20,84,HOT);
        }
        drop(65,10,81,2,HOT);
        drop(78,8,83,1,HOT);
        // Broken feed line leaks over the outer ledge.
        for (int dx=-2;dx<=2;dx++) {
            int y=18+Math.abs(dx)*3;
            fill(63+dx,y,87,63+dx,31,87,HOT);
            fill(63+dx,y+2,86,63+dx,30,86,lamp);
        }
        drop(63,15,87,2,HOT);
        ring(72,29,72,19,2,BAND);
        for (int i=0;i<20;i++) {
            double a=i*Math.PI/10;
            int x=72+(int)Math.round(18*Math.cos(a)),z=72+(int)Math.round(18*Math.sin(a));
            put(x,30,z,BRASS);
            if (i%2==0) {
                fill(x,25,z,x,28,z,CHAIN);
                put(x,24,z,lamp);
            }
        }
    }

    private void shed(int side) {
        int cx=side<0 ? 27 : 114;
        for (int z=47;z<=96;z++) {
            boolean beam=(z-47)%8==0;
            for (int i=-12;i<=12;i++) {
                if (Math.abs(z-(side<0?81:65))+Math.abs(i-4)<(beam?6:11)) continue;
                int y=22-Math.abs(i)/2;
                put(cx+i,y,z,beam ? BRASS : i%4==0 ? HOT : accent);
                if (beam) put(cx+i,y-1,z,stone);
            }
            if (beam) for (int x : new int[]{cx-12,cx+12}) {
                fill(x,1,z,x,16,z,stone);
                for (int y : new int[]{5,11,15}) put(x,y,z,lamp);
            }
        }
    }
}
