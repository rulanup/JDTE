package com.jdte.common.blockentities;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static com.jdte.common.blockentities.GooRoute.Medium.*;
import static org.junit.jupiter.api.Assertions.*;

class GooProfileTest {
    @Test void fluidFiltersSurviveWireAndDiskRoundTrips() {
        var origin = net.minecraft.core.BlockPos.ZERO;
        var water = GooFilter.resource(ResourceLocation.parse("minecraft:water"));
        var wire = new GooWire(origin,origin.east(),FLUID,null,null,water);
        assertTrue(wire.valid());
        assertFalse(water.validFor(ITEM));
        assertFalse(water.validFor(ENERGY));
        assertEquals(wire,GooWire.load(wire.save(origin),origin));
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            wire.write(buf);
            assertEquals(wire,GooWire.read(buf));
        } finally { buf.release(); }
    }

    @Test void portDirectionsAndSamplesRoundTrip() {
        var id = ResourceLocation.parse("mekanism:ethene");
        var profile = new GooProfile(7 << 18,1 << 18,2 << 18,
                List.of(new GooProfile.Material(CHEMICAL,id,2)));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            profile.write(buffer);
            var copy = GooProfile.read(buffer);
            assertEquals(profile, copy);
            assertEquals(0,buffer.readableBytes());
            int faces = 15 << 18 | 63;
            assertEquals(9,copy.allowed(CHEMICAL,faces,false));
            assertEquals(10,copy.allowed(CHEMICAL,faces,true));
            assertEquals(63,copy.allowed(ITEM,faces,true));
            assertEquals(0,copy.allowed(FLUID,faces,true));
        } finally {
            buffer.release();
        }
    }
}
