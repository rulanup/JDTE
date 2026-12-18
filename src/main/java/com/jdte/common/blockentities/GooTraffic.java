package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooRoute.Medium;
import java.util.*;

/** Measured deliveries, grouped by shared bus or physical direct link. No per-transfer maps or packets. */
public final class GooTraffic {
    private static final int CHANNELS=GooRoute.CHANNELS * Medium.values().length;
    private final Meter[] buses=new Meter[CHANNELS];
    private final Map<GooWire,Meter> direct=new IdentityHashMap<>();
    private long sampled=Long.MIN_VALUE;
    private Map<Integer,Long> snapshot=Map.of();

    public static int channel(Medium medium,int channel) {
        return medium.ordinal()*GooRoute.CHANNELS+channel-1;
    }
    public static int direct(int index) { return CHANNELS+index; }

    static final class Meter {
        private long period=Long.MIN_VALUE,previous,current;
        private long offered=Long.MIN_VALUE;
        void offer(long tick) { offered=tick; }
        void add(long tick,long amount) {
            long next=tick/20;
            if (period!=next) {
                previous=period==next-1?current:0;
                current=0;
                period=next;
            }
            current+=Math.min(amount,Long.MAX_VALUE-current);
        }
        long rate(long tick) {
            long window=tick/20-1;
            long count=period==window?current:period==window+1?previous:0;
            // Only flag an attempted delivery without a commit. Do not count empty machines as faults.
            return count==0 && offered>=tick-20 && !(period==window+1 && current>0) ? -1 : count;
        }
    }

    Meter bind(GooWire wire) {
        var meter=new Meter();
        direct.put(wire,meter);
        return meter;
    }
    void add(Medium type,int channel,long tick,long amount) {
        if (channel<1 || channel>GooRoute.CHANNELS) return;
        int i=channel(type,channel);
        if (buses[i]==null) buses[i]=new Meter();
        buses[i].add(tick,amount);
    }
    Map<Integer,Long> snapshot(long now,List<GooWire> wires) {
        if (sampled==now/20) return snapshot;
        var result=new HashMap<Integer,Long>();
        for (int i=0;i<buses.length;i++) if (buses[i]!=null) add(result,i,buses[i].rate(now));
        for (int i=0;i<wires.size();i++) {
            var meter=direct.get(wires.get(i));
            if (meter!=null) add(result,direct(i),meter.rate(now));
        }
        sampled=now/20;
        snapshot=Map.copyOf(result);
        return snapshot;
    }
    private static void add(Map<Integer,Long> out,int id,long value) {
        if (value!=0) out.put(id,value);
    }
}
