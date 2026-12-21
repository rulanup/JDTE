package com.jdte.common.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static net.minecraft.world.level.block.Blocks.*;

/** The breach faces the processional path. All coordinates precede the structure rotation. */
final class OverworldConservatory {
    private static final Block COPPER = WAXED_OXIDIZED_CUT_COPPER;
    private static final Block BRONZE = WAXED_EXPOSED_CUT_COPPER;
    private static final Block DARK = DEEPSLATE_TILES;
    private static final Block EDGE = POLISHED_TUFF;
    private static final Block RIB = CALCITE;
    private final GelRuinsPlan plan;

    OverworldConservatory(GelRuinsPlan plan) { this.plan = plan; }

    private void fill(int x, int y, int z, int u, int v, int w, Block block) {
        var state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.PERSISTENT)) state = state.setValue(BlockStateProperties.PERSISTENT, true);
        plan.box(x,y,z,u,v,w,state);
    }

    private void put(int x, int y, int z, Block block) { fill(x,y,z,x,y,z,block); }

    private static int noise(int x, int y, int z) {
        return (int) (GelRuinsSelections.mix(73856093L*x + 19349663L*y + 83492791L*z) & 255);
    }

    private static Block stone(int x, int y, int z) {
        int n = noise(x,y,z);
        if (n < 33 || (y < 8 && n < 90)) return MOSSY_STONE_BRICKS;
        if (n < 108) return CRACKED_STONE_BRICKS;
        return n < 210 ? STONE_BRICKS : TUFF_BRICKS;
    }

    void draw() {
        terraces();
        weatheredPaths();
        crypt();
        gallery();
        for (int side : new int[]{-1, 1}) {
            nursery(side);
            for (int z : new int[]{54,90}) {
                int x = 72 + side * 24;
                spire(x,z,z == 54 ? (side < 0 ? 79 : 68) : (side < 0 ? 57 : 39), z == 90 && side > 0);
                brace(x,z,side);
            }
        }
        nave();
        forecourt();
        heart();
        overgrowth();
        reservoir(35,109,13,false);
        reservoir(110,108,9,true);
        fill(41,1,51,44,5,54,AIR);
        fill(41,17,71,44,21,71,AIR);
        for (int i=1;i<=16;i++) {
            plan.box(41,i,54+i,44,i,54+i,STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            plan.box(41,16+i,71+i,44,16+i,71+i,STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            fill(41,i+1,54+i,44,i+4,54+i,AIR);
            fill(41,17+i,71+i,44,20+i,71+i,AIR);
        }
        // Bypass both bell towers on the inner side of the ambulatory.
        for (int x : new int[]{51,89}) {
            fill(x,32,52,x+4,32,61,EDGE);
            fill(x,33,52,x+4,36,61,AIR);
        }
        fill(49,32,56,94,32,58,EDGE);
        fill(49,33,56,94,36,58,AIR);
        fill(70,32,52,74,32,58,EDGE);
        fill(70,33,52,74,36,58,AIR);
        // Wall supports for the bilingual field notes.
        for (int[] post : new int[][]{{65,127},{100,58},{100,60},{50,43},{95,110}})
            fill(post[0],1,post[1],post[0],3,post[1],CHISELED_STONE_BRICKS);
    }

    private void terraces() {
        // A lobed outline, stepped banks and exposed outcrops replace the continuous perimeter wall.
        for (int z = 4; z <= 139; z++) {
            int end = Math.min(z,143-z);
            int inset = Math.max(0, 21 - end) + (int) (3 * Math.sin(z * .18));
            int left = 10 + inset, right = 133 - inset;
            fill(left,-2,z,right,-1,z,TUFF);
            fill(left,0,z,right,0,z,MOSS_BLOCK);
            fill(left,1,z,right,5,z,AIR);
            for (int edge : new int[]{left,right}) {
                int sign = edge == left ? -1 : 1;
                for (int i = 0; i <= 5; i++) {
                    int x = edge + i * sign;
                    int top = -2*i - noise(x,0,z) % 3;
                    fill(x,i==0 ? -32 : top-4,z,x,top-1,z,i < 2 ? TUFF : ANDESITE);
                    put(x,top,z,MOSS_BLOCK);
                }
            }
        }
        for (int x=24; x<=119; x++) {
            if (x<65 || x>79) {
                int rim=136+(int)(2.5*Math.sin(x*.24))+noise(x,5,2)%3;
                if (rim<=139) fill(x,-2,rim,x,0,139,AIR);
                fill(x,-32,rim,x,-2,rim,TUFF);
                for (int i=0; i<=Math.min(5,143-rim); i++) {
                    int y= -1-i*(1+noise(x,3,i)%2);
                    fill(x,y-5,rim+i,x,y-1,rim+i,stone(x,y,i));
                    put(x,y,rim+i,MOSS_BLOCK);
                    if (noise(x,y,i)<50) put(x,y+1,rim+i,AZALEA_LEAVES);
                }
            }
            int z=4;
            int depth = 1 + noise(x,1,z) % 4;
            int front = z-depth;
            fill(x,-32,z,x,-2,z,TUFF);
            fill(x,-7,Math.min(z,front),x,-4,Math.max(z,front),TUFF);
            put(x,-3,front,MOSS_BLOCK);
        }
        for (int a : new int[]{22,72,121}) {
            fill(a-4,0,16,a+4,0,130,POLISHED_ANDESITE);
            fill(16,0,a-4,128,0,a+4,POLISHED_ANDESITE);
            for (int i : new int[]{a-4,a+4}) {
                fill(i,0,16,i,0,130,EDGE);
                fill(16,0,i,128,0,i,EDGE);
            }
        }
        // Wide stairs descending between overgrown retaining walls.
        fill(65,0,121,79,0,127,EDGE);
        for (int x : new int[]{64,80}) {
            for (int k=0;k<12;k++) {
                int h=(12-k)/3;
                fill(x,-16,128+k,x,h-k,128+k,stone(x,k,128));
                put(x,h-k+1,128+k,MOSS_BLOCK);
            }
        }
        for (int i=0;i<16;i++) {
            int z=128+i;
            fill(65,-32,z,79,-i,z,TUFF_BRICKS);
            fill(65,1-i,z,79,5,z,AIR);
            plan.box(66,-i,z,78,-i,z,STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
            for (int x : new int[]{65,79}) {
                fill(x,-i,z,x,1-i,z,stone(x,i,z));
                if (i%4==0) put(x,2-i,z,OCHRE_FROGLIGHT);
            }
        }
        for (int x : new int[]{28,41,55,86,105,117}) {
            for (int i=-5;i<=5;i++) {
                int h=noise(x,i,15)%4;
                int z=130+noise(x,1,i)%3;
                fill(x+i,1,z,x+i,1+h,z+1,stone(x,i,z));
                put(x+i,2+h,z,AZALEA_LEAVES);
                if (i%3==0) put(x+i,1,z-1,MOSSY_COBBLESTONE);
            }
        }
        // Broken cloisters around the four outlying supply caches.
        for (int x : new int[]{24,124}) for (int z : new int[]{25,124}) {
            fill(x-5,0,z-5,x+5,0,z+5,EDGE);
            for (int dx : new int[]{-5,5}) {
                int h = 5 + noise(x+dx,3,z)%11;
                pier(x+dx,z-4,h);
                drape(x+dx,h+1,z-4,h/2);
            }
            for (int i=0;i<5;i++) {
                fill(x-5+i,1,z+3,x-5+i,1+noise(i,x,z)%3,z+4,stone(i,x,z));
            }
        }
    }

    private void weatheredPaths() {
        for (int a : new int[]{22,72,121}) for (int step=18;step<128;step++) {
            int n=noise(step,a,7);
            if (n<110) continue;
            int across=a+n%7-3;
            Block block=n<160 ? MOSSY_COBBLESTONE : n<190 ? MOSS_BLOCK : CRACKED_STONE_BRICKS;
            put(step,0,across,block);
            put(across,0,step,block);
        }
        for (int side : new int[]{-1,1}) for (int z=26;z<=126;z+=10) {
            int x=72+side*44;
            fill(x-2,0,z,x+2,0,z,BRONZE);
            fill(x,0,z-2,x,0,z+2,BRONZE);
            plan.light(x,0,z,13);
        }
    }

    // Settling tanks on either side of the gate. The east tank has split and spilled into the rubble.
    private void reservoir(int cx,int cz,int height,boolean breach) {
        for (int i=-7;i<=7;i++) for (int j=-7;j<=7;j++) {
            int d=i*i+j*j;
            if (d>52) continue;
            int x=cx+i,z=cz+j;
            fill(x,1,z,x,2,z,DARK);
            if (d<34) {
                int h=breach?3:6+noise(i,2,j)%2;
                fill(x,3,z,x,h,z,LIME_STAINED_GLASS);
                put(x,3,z,noise(i,1,j)<44?VERDANT_FROGLIGHT:GREEN_CONCRETE);
                fill(x,h+1,z,x,height,z,AIR);
            } else if (breach && j>1 && i>-5) {
                fill(x,2,z,x,2+noise(i,5,j)%4,z,stone(x,3,z));
            } else {
                if (d<=46) fill(x,3,z,x,height,z,Math.abs(i*j)<5?DARK:CYAN_STAINED_GLASS);
                for (int y : new int[]{3,height-1,height}) put(x,y,z,y==height?BRONZE:COPPER);
            }
        }
        for (int dir : new int[]{-1,1}) {
            fill(cx+dir*7,2,cz,cx+dir*7,height+1,cz,DARK);
            put(cx+dir*7,height+2,cz,OCHRE_FROGLIGHT);
        }
        if (breach) spill(cx,cz+5,8,5);
        else drape(cx-4,height+1,cz+5,7);
    }

    private void crypt() {
        fill(48,-13,48,95,-1,95,TUFF_BRICKS);
        fill(49,-11,49,94,-1,94,AIR);
        fill(48,0,48,95,0,95,POLISHED_ANDESITE);
        for (int step=1;step<=12;step++) {
            fill(53,1-step,77+step,56,3,77+step,AIR);
            plan.box(53,-step,77+step,56,-step,77+step,STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
        }
        for (int i=52;i<=92;i+=8) {
            plan.light(i,-12,51,13);
            plan.light(i,-12,92,13);
        }
    }

    private void pier(int x,int z,int h) {
        fill(x-2,1,z-2,x+2,2,z+2,DARK);
        fill(x-1,3,z-1,x+1,h,z+1,TUFF_BRICKS);
        for (int y=3;y<h;y+=5) {
            fill(x,y,z-1,x,Math.min(h,y+4),z-1,stone(x,y,z));
            fill(x,y,z+1,x,Math.min(h,y+4),z+1,stone(x+1,y,z));
        }
        fill(x-2,h-1,z-2,x+2,h,z+2,EDGE);
        fill(x-2,h,z-2,x+2,h,z+2,COPPER);
        put(x,h-1,z+2,BRONZE);
    }

    // Two circular arcs meeting at a pointed crown. The ribs carry a thin copper outer course.
    private void arch(int cx,int cz,boolean alongX,int span,int spring,int rise,boolean broken) {
        for (int i=-span;i<=span;i++) {
            if (broken && i > -span/3 && i < span*2/3) continue;
            int d=span-Math.abs(i);
            int y=spring+(int)Math.round(rise*Math.sqrt(d*(1.5*span-.5*d))/span);
            int prev=spring+(int)Math.round(rise*Math.sqrt(Math.max(0,d-1)*(1.5*span-.5*(d-1)))/span);
            int x=cx+(alongX?i:0), z=cz+(alongX?0:i);
            int dx=alongX?0:1, dz=alongX?1:0;
            fill(x-dx,prev,z-dz,x+dx,y+2,z+dz,stone(x,y,z));
            fill(x-dx,prev,z-dz,x+dx,prev,z+dz,RIB);
            put(x,y+3,z,COPPER);
            if (i%5==0) put(x,y+3,z,BRONZE);
            if (i%5==0 && !broken) {
                put(x,prev,z,OCHRE_FROGLIGHT);
                if (span>15) {
                    put(x+dx,y+1,z+dz,BRONZE);
                    put(x+dx,y,z+dz,OCHRE_FROGLIGHT);
                }
            }
        }
    }

    private void gallery() {
        // A horseshoe maintenance walk with an open sightline from the entrance to the core.
        for (int x : new int[]{48,96}) {
            fill(x-3,32,49,x+3,32,94,EDGE);
            for (int z : new int[]{54,72,90}) pier(x,z,31);
            for (int z : new int[]{63,81}) arch(x,z,false,9,17,11,false);
        }
        fill(45,32,48,99,32,54,EDGE);
        fill(65,32,42,79,32,56,EDGE);
        for (int x : new int[]{66,78}) pier(x,44,31);
        arch(72,44,true,6,20,8,false);
        for (int x : new int[]{60,84}) arch(x,54,true,12,16,12,false);
        pier(72,54,31);
        for (int z=55;z<=90;z+=7) for (int x : new int[]{46,98}) plan.light(x,32,z,12);
        // Two flights with a generous landing and walk-through access below.
        for (int i=1;i<=16;i++) {
            fill(41,i-1,54+i,44,i-1,54+i,EDGE);
            fill(41,15+i,71+i,44,15+i,71+i,EDGE);
        }
        fill(41,16,71,44,16,71,EDGE);
        fill(41,1,71,44,15,71,TUFF_BRICKS);
        fill(41,32,88,46,32,90,EDGE);
        fill(41,32,71,51,32,74,EDGE);
        fill(41,32,72,44,32,87,EDGE);
        fill(41,33,84,44,36,90,AIR);
        fill(41,32,80,44,32,86,AIR);
        for (int x : new int[]{48,96}) {
            fill(x-1,1,72,x-1,32,72,EDGE);
            plan.box(x-2,1,72,x-2,32,72,LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.WEST));
        }
    }

    private void nursery(int side) {
        int cx = side < 0 ? 27 : 114;
        fill(cx-13,0,47,cx+13,0,96,POLISHED_ANDESITE);
        for (int z=47;z<=95;z++) {
            boolean rib=(z-47)%8==0;
            // A continuous diagonal tear through the eastern glazing, two missing bays to the west.
            for (int i=-13;i<=13;i++) {
                int y=10+(int)Math.round(Math.sqrt(169-i*i));
                int prev=10+(int)Math.round(Math.sqrt(Math.max(0,169-(Math.abs(i)+1)*(Math.abs(i)+1))));
                int gap=side<0 ? (z-80)*(z-80)+i*i : (z-66)*(z-66)/2+(i-(z-66)/3)*(i-(z-66)/3);
                if (gap < (rib?54:125+noise(i,5,z)%30)) continue;
                int x=cx+i;
                fill(x,prev,z,x,y,z,rib?DARK:LIGHT_BLUE_STAINED_GLASS);
                if (rib || Math.abs(i)==13 || i==0) put(x,y+1,z,i==0?BRONZE:COPPER);
                if (rib && i%5==0) put(x,y,z,RIB);
            }
            if (rib) for (int x : new int[]{cx-13,cx+13}) {
                if (side < 0 && x == 40 && z >= 55 && z <= 87) {
                    // A slim mullion on the greenhouse side of the west gallery stair.
                    fill(39,1,z,40,10,z,EDGE);
                } else pier(x,z,10);
            }
        }
        for (int z : new int[]{47,95}) arch(cx,z,true,13,10,12,side>0 && z==95);
        for (int z=51;z<95;z+=8) for (int x : new int[]{cx-11,cx+11}) plan.light(x,0,z,13);
        // Fallen glass and copper rafters below each breach.
        for (int i=0;i<12;i++) {
            int z=(side<0?76:65)+i/2;
            int x=cx-6+i;
            fill(x,1,z,x,1+i*i/22,z+1,i%4==0?BRONZE:COPPER);
            if (i%2==0) put(x,1,z-1,LIGHT_BLUE_STAINED_GLASS);
        }
    }

    private void spire(int x,int z,int h,boolean broken) {
        int base=broken?h-7:h-22;
        for (int y=1;y<=base;y++) {
            int radius=y<6?5:y<17?4:3;
            for (int i=-radius;i<=radius;i++) {
                int w=Math.min(radius,radius*2-2-Math.abs(i));
                fill(x+i,y,z-w,x+i,y,z+w,stone(x+i,y,z));
            }
            if (y==6 || y==17 || y==base-2 || y==base) {
                fill(x-4,y,z-3,x+4,y,z+3,y==base-2?BRONZE:DARK);
                fill(x-3,y,z-4,x+3,y,z+4,y==base-2?BRONZE:DARK);
            }
            if (y>7 && y<base-3 && y%17>2) {
                for (int s : new int[]{-1,1}) {
                    put(x+s*radius,y,z,DARK);
                    put(x,y,z+s*radius,y%6==3?VERDANT_FROGLIGHT:CYAN_STAINED_GLASS);
                }
            }
        }
        for (int dx : new int[]{-3,3}) for (int dz : new int[]{-3,3}) {
            fill(x+dx,1,z+dz,x+dx,base+3,z+dz,EDGE);
            fill(x+dx,base+4,z+dz,x+dx,base+6,z+dz,COPPER);
            put(x+dx,base+7,z+dz,BRONZE);
        }
        if (broken) {
            for (int i=-3;i<=3;i++) fill(x+i,base+1,z-2,x+i,base+1+noise(x,i,z)%6,z+1,stone(i,base,z));
            spill(x,z+4,base,12);
        } else {
            for (int j=1;j<=22;j++) {
                int r=(22-j)*(22-j)/110+(j<19?1:0);
                for (int i=-r;i<=r;i++) {
                    int w=(int)Math.sqrt(r*r-i*i);
                    fill(x+i,base+j,z-w,x+i,base+j,z+w,j==4||j==15||j==22?BRONZE:i==0?DARK:COPPER);
                }
            }
        }
    }

    private void brace(int x,int z,int side) {
        for (int i=0;i<=17;i++) {
            int px=x+i*side;
            int y=17+(17-i)*(17-i)/17;
            fill(px,y,z-1,px,y+3,z+1,stone(px,y,z));
            put(px,y+4,z,COPPER);
            put(px,y-1,z,RIB);
        }
        pier(x+side*17,z,17);
    }

    private void nave() {
        arch(72,90,true,24,34,31,false);
        arch(72,54,true,24,43,31,false);
        for (int x : new int[]{48,96}) arch(x,72,false,18,34,26,x==96);
        // Exposed vault skeleton. The remaining glass clings to the western ribs.
        for (int z=56;z<=88;z++) {
            boolean rib=z==62||z==72||z==82;
            int base=43-(z-54)/4;
            for (int i=-23;i<=23;i++) {
                if (i>0 && !rib || i>0 && z==82 && i<17 || z==72 && i>6 && i<15) continue;
                if (!rib && (i>-9 || Math.abs(z-68)+Math.abs(i+16)<10 || z>=83)) continue;
                int y=base+(int)(31*Math.sqrt(1-i*i/576.0));
                int low=base+(int)(31*Math.sqrt(1-(Math.abs(i)+1)*(Math.abs(i)+1)/576.0));
                fill(72+i,low,z,72+i,y,z,rib?COPPER:CYAN_STAINED_GLASS);
                if (rib) put(72+i,y+1,z,DARK);
            }
        }
        for (int z : new int[]{72,82}) {
            fill(95,32,z,95,49,z,COPPER);
            fill(95,39,z,96,40,z,BRONZE);
        }
        fill(71,66,54,73,68,90,COPPER);
        for (int z=54;z<=90;z++) {
            int y=74-(z-54)/4;
            fill(71,y,z,73,y+2,z,DARK);
            if (z%4==2 && y>=67) fill(71,67,z,73,y,z,BRONZE);
        }
        // Broken lancets in the mineral transept.
        for (int x=48;x<=96;x+=12) pier(x,19,19);
        for (int x=54;x<96;x+=12) arch(x,19,true,6,19,9,x>70);
        for (int z : new int[]{31,43}) {
            for (int x : new int[]{48,96}) pier(x,z,19);
            for (int x : new int[]{48,96}) arch(x,z-6,false,6,19,8,z==43 && x==96);
        }
        for (int x=51;x<=93;x+=6) {
            plan.light(x,0,24,13);
            plan.light(x,0,40,13);
        }
    }

    private void forecourt() {
        for (int side : new int[]{-1,1}) {
            int x=72+side*20;
            for (int z=102;z<=126;z+=12) {
                int height=side>0 && z==126 ? 7 : 16;
                pier(x,z,height);
                if (z<126) arch(x,z+6,false,6,16,9,side>0 && z==114);
                drape(x,height+1,z,height/2);
            }
        }
        fill(91,8,125,93,17,126,TUFF_BRICKS);
        // Two incomplete halves frame the approach without blocking the hanging drop.
        for (int i=0;i<10;i++) {
            int x=52+i, y=16+(int)Math.sqrt(i*24);
            fill(x,y-3,125,x,y+1,127,stone(x,y,126));
            put(x,y+2,126,COPPER);
            if (i<4) fill(92-i,6+i*2,125,92-i,9+i*2,127,EDGE);
        }
        // Copper pressure lines and roofless test bays frame the two interactive doors and sluice.
        for (int z : new int[]{112,118}) {
            for (int x : new int[]{57,65}) {
                fill(x,1,z,x,6,z,EDGE);
                put(x,5,z,OCHRE_FROGLIGHT);
            }
            arch(61,z,true,4,5,4,false);
        }
        for (int z : new int[]{104,114,120}) {
            for (int x : new int[]{77,87}) fill(x,1,z,x,6,z,EDGE);
            arch(82,z,true,5,6,5,z==120);
        }
        for (int x : new int[]{57,65,77,87}) {
            int start=x<70?112:104, end=x<70?118:120;
            fill(x,6,start,x,6,end,COPPER);
            for (int z=start;z<=end;z+=3) put(x,6,z,BRONZE);
        }
        for (int z : new int[]{104,114,120}) {
            for (int x : new int[]{77,87}) put(x,4,z,BRONZE);
        }
        for (int x : new int[]{66,78}) for (int z=85;z<=132;z+=6) {
            plan.light(x,0,z,14);
            put(x,0,z+1,BRONZE);
        }
        for (int z=95;z<=130;z+=5) {
            put(72,0,z,VERDANT_FROGLIGHT);
            for (int d=1;d<4;d++) for (int side : new int[]{-1,1}) put(72+side*d,0,z+d,DEEPSLATE_BRICKS);
        }
    }

    private void heart() {
        // Broken compression hoops, hanging feeds and a viscous neck widening into the suspended mass.
        for (int y : new int[]{7,48,59}) {
            int r=y==7?18:y==48?17:10;
            for (int i=-r;i<=r;i++) for (int j=-r;j<=r;j++) {
                int d=i*i+j*j;
                if (d>r*r || d<(r-2)*(r-2) || (y!=59 && j>0 && i>-11 && i<15)) continue;
                fill(72+i,y,72+j,72+i,y+1,72+j,DARK);
                put(72+i,y+2,72+j,(i+j)%7==0?BRONZE:COPPER);
            }
        }
        for (int s : new int[]{-1,1}) {
            fill(72+s*16,1,71,72+s*16,49,73,DEEPSLATE_BRICKS);
            fill(72+s*16,49,71,72+s*16,51,73,BRONZE);
            fill(72+s*9,59,71,72+s*9,67,73,COPPER);
            for (int i=9;i<=16;i++) fill(72+s*i,65-i,72,72+s*i,69-i,72,BRONZE);
            for (int i=0;i<=11;i++) {
                int y=9+(11-i)*(11-i)/12;
                fill(72+s*(5+i),y,70,72+s*(5+i),y+2,74,COPPER);
            }
        }
        fill(69,59,69,75,66,75,DARK);
        fill(67,58,67,77,60,77,BRONZE);
        for (int i=0;i<8;i++) {
            double a=i*Math.PI/4;
            int x=72+(int)Math.round(15*Math.cos(a)), z=72+(int)Math.round(15*Math.sin(a));
            if (z>76) continue;
            fill(x,49,z,x,52,z,BRONZE);
            put(x,48,z,OCHRE_FROGLIGHT);
            plan.light(x,9,z,14);
        }
        for (int x : new int[]{56,88}) {
            fill(x,1,75,x,7,75,DARK);
            fill(x,1,69,x,7,69,DARK);
        }
        for (int y=22;y<=58;y++) {
            double radius=y<=35 ? Math.sqrt(170-(35-y)*(35-y)) : 2.5+10.5*Math.pow((58-y)/23.0,1.65);
            int cx=72+(y>45?(y-45)/6:0);
            for (int i=-13;i<=13;i++) for (int j=-13;j<=13;j++) {
                double edge=radius-Math.sqrt(i*i+j*j);
                if (edge<0 || edge>2.5) continue;
                int x=cx+i,z=72+j;
                int n=noise(x/2,y/2,z/2);
                Block block=edge>1.15 ? (n<29?VERDANT_FROGLIGHT:y<31?GREEN_CONCRETE:LIME_CONCRETE)
                        : (i+7)*(i+7)+(y-39)*(y-39)/2<7 && j>0 ? VERDANT_FROGLIGHT
                        : n<68?SLIME_BLOCK:LIME_STAINED_GLASS;
                put(x,y,z,block);
            }
        }
        for (int[] point : new int[][]{{72,19,73,2},{70,13,73,1},{78,24,80,2},{83,26,73,2},{62,28,78,2},{79,48,75,1}}) {
            glob(point[0],point[1],point[2],point[3]);
        }
        for (int x : new int[]{61,84}) {
            fill(x,30,75,x,35,75,SLIME_BLOCK);
            put(x,29,75,LIME_STAINED_GLASS);
        }
        // The basin and two irregular runoff trails use solids only.
        for (int i=-16;i<=16;i++) for (int j=-16;j<=16;j++) {
            double r=Math.sqrt(i*i+j*j);
            if (r<13) {
                put(72+i,0,72+j,noise(i,0,j)<55?VERDANT_FROGLIGHT:LIME_CONCRETE);
                put(72+i,1,72+j,noise(i,1,j)<55?SLIME_BLOCK:LIME_STAINED_GLASS);
            } else if (r<15) fill(72+i,1,72+j,72+i,2,72+j,stone(i,1,j));
        }
        for (int z=84;z<=130;z++) {
            int cx=72+(int)(Math.sin(z*.24)*3);
            int w=1+noise(cx,0,z)%2;
            for (int i=-w;i<=w;i++) {
                int x=cx+i;
                put(x,0,z,noise(x,1,z)<40?VERDANT_FROGLIGHT:SLIME_BLOCK);
                put(x,1,z,LIME_STAINED_GLASS);
                if (z<88) put(x,2,z,AIR);
            }
        }
        // The feed pipe breaks at the gate and weeps over its exposed end.
        fill(53,30,125,61,31,127,COPPER);
        fill(59,30,116,61,31,126,COPPER);
        fill(59,12,116,61,29,116,BRONZE);
        for (int y=14;y<=28;y+=6) fill(58,y,115,62,y,117,COPPER);
        fill(59,11,116,61,11,118,BRONZE);
        spill(54,126,31,14);
        spill(51,90,37,22);
        spill(115,95,23,17);
        spill(22,47,21,13);
    }

    private void glob(int x,int y,int z,int r) {
        for (int i=-r;i<=r;i++) for (int j=-r;j<=r;j++) {
            int d=r*r-i*i-j*j;
            if (d<0) continue;
            int w=(int)Math.sqrt(d);
            fill(x+i,y-w,z+j,x+i,y+w,z+j,noise(i,y,j)<90?SLIME_BLOCK:LIME_STAINED_GLASS);
        }
        put(x,y,z,VERDANT_FROGLIGHT);
    }

    private void spill(int x,int z,int y,int length) {
        glob(x,y,z,3);
        put(x,y+1,z+2,VERDANT_FROGLIGHT);
        for (int i=-2;i<=2;i++) {
            int low=y-(i==0?length:2+noise(i,y,z)%(length-3));
            fill(x+i,low,z+2,x+i,y,z+2,SLIME_BLOCK);
            fill(x+i,low+1,z+3,x+i,y,z+3,LIME_STAINED_GLASS);
            if (i%2==0) for (int j=low+4;j<y;j+=5) put(x+i,j,z+2,VERDANT_FROGLIGHT);
            put(x+i,low,z+2,VERDANT_FROGLIGHT);
        }
        if (y-length>4) glob(x,y-length-3,z+2,1);
        for (int i=-4;i<=4;i++) for (int j=0;j<6;j++) {
            if (i*i+(j-2)*(j-2)<6+noise(i,y,j)%13) put(x+i,0,z+j,noise(i,z,j)<55?VERDANT_FROGLIGHT:SLIME_BLOCK);
        }
    }

    private void drape(int x,int y,int z,int length) {
        for (int i=-2;i<=2;i++) for (int j=-2;j<=2;j++) {
            if (i*i+j*j>5) continue;
            int n=noise(x+i,y,z+j);
            put(x+i,y,z+j,n<55?FLOWERING_AZALEA_LEAVES:AZALEA_LEAVES);
            if (n<160 && (Math.abs(i)==2 || Math.abs(j)==2)) {
                fill(x+i,Math.max(1,y-1-n%length),z+j,x+i,y-1,z+j,OAK_LEAVES);
            }
        }
    }

    private void overgrowth() {
        for (int x : new int[]{14,40,101,127}) for (int z : new int[]{47,63,87,95}) {
            if ((x!=40 || z==47 || z==95) && noise(x,0,z)<205) drape(x,12,z,9);
        }
        for (int[] site : new int[][]{{48,36,91},{96,34,90},{48,44,54},{72,33,54},{34,24,95},
                {112,24,47},{72,20,19},{84,10,19},{96,20,43},{52,17,113},{92,17,102}}) {
            drape(site[0],site[1],site[2],12);
        }
        // Reclaimed courtyards. Keep clear of paths, machines and randomized chest locations.
        for (int x : new int[]{17,33,44,104,116,128}) for (int z : new int[]{32,40,104,116}) {
            int n=noise(x,0,z);
            if (n<46) continue;
            for (int i=-4;i<=4;i++) for (int j=-4;j<=4;j++) {
                int m=noise(x+i,2,z+j);
                if (i*i+j*j>6+m%14) continue;
                fill(x+i,1,z+j,x+i,1+m%3,z+j,m<95?MOSS_BLOCK:stone(x+i,1,z+j));
                if (m>105) put(x+i,2+m%3,z+j,m<201?AZALEA_LEAVES:FLOWERING_AZALEA_LEAVES);
            }
            if (n>154) {
                int h=6+n%9;
                fill(x,1,z,x,h,z,OAK_LOG);
                for (int i=-2;i<=2;i+=2) {
                    fill(x+i/2,h-3,z+i/2,x+i/2,h-1,z+i/2,OAK_LOG);
                    drape(x+i,h-i/2,z+i,5);
                    drape(x-i,h-2,z+i,4);
                }
            }
        }
    }
}
