package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooWire;
import java.util.*;
import net.minecraft.core.BlockPos;

/** Build once per topology revision. A shared channel costs one vertex, not one edge per pair. */
final class GooGraph {
    static final int WIDTH = 176, HEIGHT = 100;
    static final class Point {
        final int x,y;
        Point(int x,int y) { this.x=x; this.y=y; }
        int x() { return x; }
        int y() { return y; }
    }

    private record Bus(Medium medium,int channel) {}
    private final Map<Object,Set<Object>> forward = new LinkedHashMap<>(), reverse = new HashMap<>();
    private final List<BlockPos> devices = new ArrayList<>();

    GooGraph(Collection<Row> rows, List<GooWire> wires) {
        for (var row : rows) {
            devices.add(row.pos());
            forward.put(row.pos(),new LinkedHashSet<>());
        }
        for (var wire : wires) if (forward.containsKey(wire.from()) && forward.containsKey(wire.to()))
            edge(wire.from(),wire.to());
        for (var row : rows) if (row.route().logistics()) {
            for (var medium : Medium.values()) {
                int in=row.route().input(medium).channel(), out=row.route().output(medium).channel();
                if (in>0) edge(new Bus(medium,in),row.pos());
                if (out>0) edge(row.pos(),new Bus(medium,out));
            }
        }
    }

    private void edge(Object from,Object to) {
        forward.computeIfAbsent(from,k->new LinkedHashSet<>()).add(to);
        forward.computeIfAbsent(to,k->new LinkedHashSet<>());
        reverse.computeIfAbsent(to,k->new LinkedHashSet<>()).add(from);
    }

    Set<BlockPos> walk(Collection<BlockPos> seeds, boolean downstream) {
        var map=downstream?forward:reverse;
        var visited=new HashSet<Object>(seeds);
        var queue=new ArrayDeque<Object>(seeds);
        var result=new HashSet<>(seeds);
        while (!queue.isEmpty()) {
            for (var next:map.getOrDefault(queue.remove(),Set.of())) if (visited.add(next)) {
                if (next instanceof BlockPos p) result.add(p);
                queue.add(next);
            }
        }
        return result;
    }

    Map<BlockPos,Point> arrange(boolean spatial) {
        var layers=new TreeMap<Integer,List<BlockPos>>();
        if (spatial) {
            for (var p:devices) layers.computeIfAbsent(p.getX(),k->new ArrayList<>()).add(p);
            for (var column:layers.values()) column.sort(Comparator.<BlockPos>comparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY));
        } else {
            var degree=new LinkedHashMap<Object,Integer>();
            var depth=new HashMap<Object,Integer>();
            var ready=new ArrayDeque<Object>();
            for (var key:forward.keySet()) {
                int n=reverse.getOrDefault(key,Set.of()).size();
                degree.put(key,n);
                if (n==0) ready.add(key);
            }
            while (!degree.isEmpty()) {
                // Break a feedback loop deterministically; the closing wire uses an outside lane.
                Object key=ready.isEmpty()?degree.firstEntry().getKey():ready.remove();
                if (degree.remove(key)==null) continue;
                int next=depth.getOrDefault(key,0)+(key instanceof Bus?0:1);
                for (var to:forward.get(key)) if (degree.containsKey(to)) {
                    depth.merge(to,next,Math::max);
                    if (degree.merge(to,-1,Integer::sum)==0) ready.add(to);
                }
            }
            var loose=new ArrayList<BlockPos>();
            for (var p:devices) {
                if (forward.get(p).isEmpty() && !reverse.containsKey(p)) loose.add(p);
                else layers.computeIfAbsent(depth.getOrDefault(p,0),k->new ArrayList<>()).add(p);
            }
            int columns=Math.max(1,Math.max(layers.size(),(int)Math.ceil(Math.sqrt(loose.size()))));
            for (int i=0;i<loose.size();i++) layers.computeIfAbsent(i%columns,k->new ArrayList<>()).add(loose.get(i));
        }
        var result=new LinkedHashMap<BlockPos,Point>();
        // Compress empty stretches while keeping equal X/Z aligned across the factory.
        var depths=new TreeMap<Integer,Integer>();
        if (spatial) {
            for (var column:layers.values()) {
                int count=0, lastZ=Integer.MIN_VALUE;
                for (var p:column) {
                    count=p.getZ()==lastZ?count+1:1;
                    lastZ=p.getZ();
                    depths.merge(lastZ,count,Math::max);
                }
            }
            int row=0;
            for (var entry:depths.entrySet()) {
                int occupied=entry.getValue();
                entry.setValue(row);
                row+=occupied;
            }
        }
        int x=-(layers.size()-1)*WIDTH/2;
        for (var column:layers.values()) {
            if (!spatial) column.sort(Comparator.comparingDouble(p -> {
                int n=0; double sum=0;
                for (var parent:reverse.getOrDefault(p,Set.of())) {
                    var at=result.get(parent);
                    if (at!=null) { n++; sum+=at.y; }
                }
                return n==0 ? 0 : sum/n;
            }));
            int y=-(column.size()/2)*HEIGHT;
            int lastZ=Integer.MIN_VALUE;
            for (var p:column) {
                if (spatial && p.getZ()!=lastZ) y=depths.get(p.getZ())*HEIGHT;
                result.put(p,new Point(x,y));
                lastZ=p.getZ();
                y+=HEIGHT;
            }
            x+=WIDTH;
        }
        return result;
    }

    record Path(List<Point> points, Point badge) {}

    /** For each orthogonal segment only search the band of rows or columns it touches. */
    static final class Obstacles {
        private final Point[] byX,byY;
        Obstacles(Collection<Point> points) {
            byX=points.toArray(Point[]::new);
            byY=byX.clone();
            Arrays.sort(byX,Comparator.comparingInt(p->p.x));
            Arrays.sort(byY,Comparator.comparingInt(p->p.y));
        }
        boolean clear(int x,int y,int u,int v) {
            boolean vertical=x==u;
            var sorted=vertical?byX:byY;
            int start=vertical?x-51:y-43;
            int end=vertical?x+51:y+24;
            int low=0,high=sorted.length;
            while (low<high) {
                int mid=(low+high)>>>1;
                if ((vertical?sorted[mid].x:sorted[mid].y)<=start) low=mid+1;
                else high=mid;
            }
            int minX=Math.min(x,u), maxX=Math.max(x,u), minY=Math.min(y,v), maxY=Math.max(y,v);
            for (int i=low;i<sorted.length;i++) {
                var p=sorted[i];
                if ((vertical?p.x:p.y)>=end) break;
                if (minX<p.x+51 && maxX>p.x-51 && minY<p.y+43 && maxY>p.y-24) return false;
            }
            return true;
        }
    }

    static Path route(Point a,Point b,Collection<Point> nodes,int lane) {
        return route(a,b,new Obstacles(nodes),lane);
    }

    static Path route(Point a, Point b, Obstacles nodes, int lane) {
        int x=a.x+52, y=a.y+10, tx=b.x-52, ty=b.y+10;
        boolean parallel=lane>=4;
        int shift=(lane%4-1)*5;
        int left=x+19+shift, right=tx-19+shift;
        var path=new ArrayList<Point>();
        path.add(new Point(x,y));
        Point badge;
        int mid=(x+tx)/2+shift;
        if (parallel && tx-x>=60 && y==ty && nodes.clear(left,y-24,right,y-24)) {
            int offset=switch (lane%4) { case 0 -> -24; case 1 -> 0; case 2 -> 24; default -> -48; };
            path.add(new Point(left,y));
            path.add(new Point(left,y+offset));
            path.add(new Point(right,y+offset));
            path.add(new Point(right,ty));
            badge=new Point((x+tx)/2,y+offset);
        } else if (tx-x>=40 && nodes.clear(x,y,mid,y) && nodes.clear(mid,y,mid,ty) && nodes.clear(mid,ty,tx,ty)) {
            path.add(new Point(mid,y));
            path.add(new Point(mid,ty));
            badge=new Point(mid,(y+ty)/2);
        } else {
            int top=Math.min(a.y,b.y)-42+shift;
            int bottom=Math.max(a.y,b.y)+58+shift;
            int bend=top;
            if (!nodes.clear(left,top,right,top) && nodes.clear(left,bottom,right,bottom)) bend=bottom;
            else if (!nodes.clear(left,top,right,top)) {
                if (nodes.byY.length>0) bend=Math.min(bend,nodes.byY[0].y-40+shift);
            }
            path.add(new Point(left,y));
            path.add(new Point(left,bend));
            path.add(new Point(right,bend));
            path.add(new Point(right,ty));
            badge=new Point((left+right)/2,bend);
        }
        path.add(new Point(tx,ty));
        return new Path(List.copyOf(path),badge);
    }
}
