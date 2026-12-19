package com.jdte.common.worldgen;

import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;

/** An armillary observatory. Its fractured meridian and orbital tracks enclose a hanging gel sample. */
final class EndOrrery extends OuterRuins {
    private static final Block INK = POLISHED_BLACKSTONE_BRICKS;
    private static final Block METAL = GILDED_BLACKSTONE;
    private static final Block VIOLET = PURPLE_STAINED_GLASS;

    EndOrrery(GelRuinsPlan plan) {
        super(plan, END_STONE_BRICKS, SMOOTH_QUARTZ, PURPUR_BLOCK, PEARLESCENT_FROGLIGHT, PURPUR_STAIRS);
    }

    @Override void landmark() {
        // Compass pavement. All four axes lead to open laboratory arcades.
        for (int r : new int[]{12,17,23,31,45,56}) ring(72,0,72,r,1,r%2==0 ? accent : INK);
        for (int i=0;i<32;i++) {
            double a=i*Math.PI/16;
            for (int j=0;j<=(i%4==0?7:3);j++) {
                int x=72+(int)Math.round((30+j)*Math.cos(a)),z=72+(int)Math.round((30+j)*Math.sin(a));
                put(x,0,z,j==0 ? lamp : METAL);
            }
        }
        for (int side : new int[]{-1,1}) {
            // Broken inlaid rays and crystal fragments where the outer scale landed.
            for (int i=0; i<26; i++) {
                int x=72+side*(20+i),z=92+i;
                put(x,0,z,INK);
                put(x,0,z+1,i%5==0 ? lamp : accent);
            }
            for (int z : new int[]{20,108}) {
                int cx=72+side*31;
                disk(cx,1,z,6,INK);
                ring(cx,2,z,5,1,accent);
                for (int k=-1;k<=1;k++) {
                    int h= k==0 ? 10 : 5+k*side;
                    for (int y=2;y<=h;y++) {
                        int u=cx+3*k+k*y/4;
                        disk(u,y,z,1,y%3==0 ? MAGENTA_STAINED_GLASS : VIOLET);
                        put(u,y,z,lamp);
                    }
                    put(cx+3*k+k*h/4,h+1,z,VIOLET);
                }
            }
        }
        // The altar is below the equator, with a broken containment rim facing the entrance.
        for (int y=1;y<=5;y++) disk(72,y,72,17-y,y%2==0 ? accent : stone);
        disk(72,6,72,11,lamp);
        disk(72,7,72,11,VIOLET);
        ring(72,7,72,13,1,INK);
        for (int y=8;y<=12;y++) {
            ring(72,y,72,12,1,y==12 ? METAL : accent);
            fill(65,y,78,80,y,85,AIR);
        }
        for (int x : new int[]{38,106}) {
            needle(x,72,44);
            int side=x<72 ? 1 : -1;
            for (int i=0;i<12;i++) {
                int y=38-i*i/10;
                fill(x+side*i,y,71,x+side*i,y+2,73,stone);
                put(x+side*i,y+3,72,METAL);
            }
        }
        // Tilted concentric brass scales. Their axes are perpendicular in projection.
        orbit(34,78,-17,0,stone,false);
        orbit(29,65,58,32,accent,true);
        orbit(27,24,-20,0,METAL,true);
        orbit(23,48,-49,172,INK,false);
        kernel();
        for (int side : new int[]{-1,1}) {
            needle(72+side*34,29,side<0?58:47);
            needle(72+side*45,110,side<0?27:36);
            arcade(side<0?27:114,side);
            for (int i=0;i<18;i++) {
                int x=72+side*(21-i), y=11+(int)(Math.sqrt(i)*4);
                if (side>0 && i>9) break;
                fill(x,y-2,125,x,y,127,stone);
                put(x,y+1,126,accent);
                if (i%4==0) put(x,y-2,127,lamp);
            }
            needle(72+side*21,126,18);
        }
        for (int z : new int[]{104,114,120}) {
            for (int x : new int[]{77,87}) fill(x,1,z,x,7,z,stone);
            for (int i=-5;i<=5;i++) {
                int y=11-Math.abs(i);
                fill(82+i,y,z,82+i,y+1,z,accent);
                put(82+i,y+2,z,stone);
            }
            put(82,10,z,lamp);
        }
        for (int x : new int[]{24,124}) for (int z : new int[]{25,124}) {
            for (int d : new int[]{-1,1}) needle(x+7*d,z-5,(x+z+d*3)%7+9);
        }
    }

    private void orbit(int radius, int inclination, int azimuth, int phase, Block rim, boolean broken) {
        double tilt=Math.toRadians(inclination), yaw=Math.toRadians(azimuth);
        for (int degree=0;degree<360;degree++) {
            if (broken && (degree>127 && degree<155 || degree>291 && degree<305)) continue;
            double a=Math.toRadians(degree+phase);
            double u=radius*Math.cos(a), v=radius*Math.sin(a)*Math.cos(tilt);
            int x=72+(int)Math.round(u*Math.cos(yaw)-v*Math.sin(yaw));
            int y=43+(int)Math.round(radius*Math.sin(a)*Math.sin(tilt));
            int z=72+(int)Math.round(u*Math.sin(yaw)+v*Math.cos(yaw));
            boolean joint=degree%30<3;
            int r=radius==34 || joint ? 1 : 0;
            fill(x-r,y-r,z-r,x+r,y+r,z+r,joint ? METAL : rim);
            if (r==0) {
                put(x,y+1,z,rim);
                put(x+1,y,z,rim);
            }
            if (degree%30==2) {
                put(x,y,z+2,lamp);
                put(x,y+2,z,lamp);
                put(x,y,z-2,lamp);
            }
        }
    }

    private void kernel() {
        for (int y=27;y<=61;y++) {
            int dy=y-41;
            double r=dy<0 ? Math.sqrt(Math.max(0,196-dy*dy)) : 14*Math.pow(1-dy/21.0,1.4);
            for (int dx=-14;dx<=14;dx++) for (int dz=-14;dz<=14;dz++) {
                double depth=r-Math.hypot(dx,dz);
                if (depth<0 || depth>3) continue;
                int x=72+dx,z=72+dz;
                int fleck=GelRuinsSelections.roll(x*31L+z*157L,y,12);
                Block skin=depth<1.3 ? (fleck<3 ? MAGENTA_STAINED_GLASS : VIOLET)
                        : (fleck<4 ? lamp : dy<0 ? PURPLE_CONCRETE : MAGENTA_CONCRETE);
                if (dz>0 && (dx+6)*(dx+6)+(dy-4)*(dy-4)/2<6) skin=lamp;
                put(x,y,z,skin);
            }
        }
        for (int y=62;y<=71;y++) disk(72,y,72,1+(y-62)/4,y%3==0 ? lamp : VIOLET);
        for (int y=72;y<=75;y++) disk(72,y,72,78-y,y%2==0 ? METAL : INK);
        drop(72,22,72,3,VIOLET);
        drop(73,16,72,1,MAGENTA_STAINED_GLASS);
        drop(81,28,77,2,VIOLET);
        drop(62,30,68,2,MAGENTA_STAINED_GLASS);
        // Remnants of the broken scale drift beyond the torn segment.
        for (int i=0;i<5;i++) {
            int x=91+i*3,y=56+i*2,z=79-i*3;
            disk(x,y,z,1+i%2,accent);
            put(x,y+1,z,lamp);
        }
    }

    private void needle(int x,int z,int height) {
        for (int y=1;y<=height;y++) {
            int r=y<4 ? 4 : y<height/2 ? 3 : y<height-6 ? 2 : y<height-2 ? 1 : 0;
            boolean band=y%8==0 || y==height-5;
            disk(x,y,z,r+(band?1:0),band ? accent : y>height-5 ? VIOLET : stone);
            if (y%8==4 || y==height) {
                put(x,y,z+r,lamp);
                put(x,y,z-r,lamp);
            } else if (y<height-5) {
                put(x,y,z+r,INK);
                put(x,y,z-r,INK);
            }
        }
    }

    private void arcade(int cx,int side) {
        // Paired scalloped ribs around open-air work bays. Leave one side torn away.
        for (int z=47;z<=95;z+=8) {
            for (int s : new int[]{-1,1}) {
                if (s==side && z==(side<0?79:63)) continue;
                int x=cx+s*12;
                fill(x,1,z,x,13,z,stone);
                for (int y : new int[]{3,7,11}) put(x,y,z,lamp);
                for (int i=0;i<=12;i++) {
                    int h=14+(int)(Math.sqrt(i)*3);
                    int u=x-s*i;
                    fill(u,h-2,z-1,u,h,z+1,stone);
                    put(u,h+1,z,accent);
                    if (i%4==0) put(u,h-2,z,lamp);
                }
            }
        }
        fill(cx,23,47,cx,24,95,accent);
        for (int z=51;z<=91;z+=8) {
            fill(cx,19,z,cx,22,z,CHAIN);
            drop(cx,17,z,1,VIOLET);
        }
    }
}
