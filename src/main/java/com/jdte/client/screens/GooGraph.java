package com.jdte.client.screens;

import com.jdte.common.blockentities.GooControllerBE.Row;
import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.blockentities.GooWire;
import java.util.*;
import net.minecraft.core.BlockPos;

/** Build once per topology revision. A shared channel costs one vertex, not one edge per pair. */
final class GooGraph {
    static final int WIDTH = 176, HEIGHT = 100, LOW = 43, HUB = 60;
    static final class Point {
        final int x,y;
        Point(int x,int y) { this.x=x; this.y=y; }
        int x() { return x; }
        int y() { return y; }
    }

    /** A shared channel, drawn as a hub that machines feed and drain. */
    record Bus(Medium medium,int channel) {}
    record Layout(Map<BlockPos,Point> devices, Map<Bus,Point> hubs) {}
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

    Map<BlockPos,Point> arrange(boolean spatial) { return arrange(spatial,p->LOW); }

    /** {@code low} is the distance from a node origin to its lower edge. Taller nodes get more room. */
    Map<BlockPos,Point> arrange(boolean spatial, java.util.function.ToIntFunction<BlockPos> low) {
        return layout(spatial,low).devices;
    }

    /** Hubs take a column of their own between the machines that feed them and those they supply. */
    Layout layout(boolean spatial, java.util.function.ToIntFunction<BlockPos> low) {
        var hubs=new LinkedHashMap<Bus,Point>();
        var placed=place(spatial,low,hubs);
        return new Layout(placed,hubs);
    }

    private Map<BlockPos,Point> place(boolean spatial, java.util.function.ToIntFunction<BlockPos> low, Map<Bus,Point> hubs) {
        java.util.function.ToIntFunction<BlockPos> pitch=p->Math.max(HEIGHT,low.applyAsInt(p)+57);
        int tallest=HEIGHT;
        if (spatial) for (var p:devices) tallest=Math.max(tallest,pitch.applyAsInt(p));
        var layers=new TreeMap<Integer,List<BlockPos>>();
        var hubLayers=new TreeMap<Integer,List<Bus>>();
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
                int next=depth.getOrDefault(key,0)+1;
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
            for (var key:forward.keySet()) if (key instanceof Bus bus)
                hubLayers.computeIfAbsent(depth.getOrDefault(key,0),k->new ArrayList<>()).add(bus);
            for (var layer:hubLayers.keySet()) layers.computeIfAbsent(layer,k->new ArrayList<>());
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
        if (spatial) {
            // Hubs have no place in the world. Line them up above the floor plan.
            int at=x;
            for (var key:forward.keySet()) if (key instanceof Bus bus) {
                hubs.put(bus,new Point(at,-tallest));
                at+=WIDTH;
            }
        }
        for (var entry:layers.entrySet()) {
            var column=entry.getValue();
            if (!spatial) column.sort(Comparator.comparingDouble(p -> {
                int n=0; double sum=0;
                for (var parent:reverse.getOrDefault(p,Set.of())) {
                    var at=result.get(parent);
                    if (at!=null) { n++; sum+=at.y; }
                }
                return n==0 ? 0 : sum/n;
            }));
            var buses=spatial?List.<Bus>of():hubLayers.getOrDefault(entry.getKey(),List.of());
            int y=-(buses.size()/2)*HUB;
            for (int i=0;i<column.size()/2;i++) y-=spatial?tallest:pitch.applyAsInt(column.get(i));
            for (var bus:buses) {
                hubs.put(bus,new Point(x,y));
                y+=HUB;
            }
            int lastZ=Integer.MIN_VALUE;
            for (var p:column) {
                if (spatial && p.getZ()!=lastZ) y=depths.get(p.getZ())*tallest;
                result.put(p,new Point(x,y));
                lastZ=p.getZ();
                y+=spatial?tallest:pitch.applyAsInt(p);
            }
            x+=WIDTH;
        }
        return result;
    }

    record Path(List<Point> points, Point badge) {}

    /** Where a link meets a node: {@code dy} below the origin, on a node reaching {@code low} below it. */
    record Anchor(Point node,int dy,int low,int half) {
        Anchor(Point node,int dy,int low) { this(node,dy,low,50); }
    }

    /** For each orthogonal segment only search the band of rows or columns it touches. */
    static final class Obstacles {
        private record Body(int x,int y,int low) {}
        private final Body[] byX,byY;
        private int tallest=LOW;
        Obstacles(Collection<Point> points) {
            byX=points.stream().map(p->new Body(p.x,p.y,LOW)).toArray(Body[]::new);
            byY=sort();
        }
        Obstacles(Map<BlockPos,Point> nodes, java.util.function.ToIntFunction<BlockPos> low) {
            this(nodes,low,List.of());
        }
        Obstacles(Map<BlockPos,Point> nodes, java.util.function.ToIntFunction<BlockPos> low, Collection<Point> hubs) {
            byX=new Body[nodes.size()+hubs.size()];
            int i=0;
            for (var hub:hubs) byX[i++]=new Body(hub.x,hub.y,23);
            for (var e:nodes.entrySet()) {
                var body=new Body(e.getValue().x,e.getValue().y,low.applyAsInt(e.getKey()));
                tallest=Math.max(tallest,body.low);
                byX[i++]=body;
            }
            byY=sort();
        }
        private Body[] sort() {
            var other=byX.clone();
            Arrays.sort(byX,Comparator.comparingInt(Body::x));
            Arrays.sort(other,Comparator.comparingInt(Body::y));
            return other;
        }
        boolean clear(int x,int y,int u,int v) {
            boolean vertical=x==u;
            var sorted=vertical?byX:byY;
            int start=vertical?x-51:y-tallest;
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
                if (minX<p.x+51 && maxX>p.x-51 && minY<p.y+p.low && maxY>p.y-24) return false;
            }
            return true;
        }
    }

    static Path route(Point a,Point b,Collection<Point> nodes,int lane) {
        return route(a,b,new Obstacles(nodes),lane);
    }

    static Path route(Point a, Point b, Obstacles nodes, int lane) {
        return route(new Anchor(a,10,LOW),new Anchor(b,10,LOW),nodes,lane);
    }

    static Path route(Anchor from, Anchor to, Obstacles nodes, int lane) {
        var a=from.node;
        var b=to.node;
        int x=a.x+from.half+2, y=a.y+from.dy, tx=b.x-to.half-2, ty=b.y+to.dy;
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
            int bottom=Math.max(a.y+from.low,b.y+to.low)+15+shift;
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
