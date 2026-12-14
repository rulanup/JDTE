package com.jdte.common.blockentities;

import com.jdte.common.blockentities.GooRoute.Medium;
import com.jdte.common.integrations.MekanismGooIntegration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Small display-only samples. Missing data never grants access to a face. */
public record GooProfile(int known, int inputs, int outputs, List<Material> samples) {
    public static final GooProfile EMPTY = new GooProfile(0,0,0,List.of());
    public record Material(Medium medium, ResourceLocation id, int sides) {}
    private static final Direction[] FACES = Direction.values();

    public int allowed(Medium medium, int faces, boolean output) {
        return medium.faces(faces & (~known | (output ? outputs : inputs)));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(known).writeVarInt(inputs).writeVarInt(outputs);
        buf.writeVarInt(samples.size());
        for (var m : samples) {
            buf.writeEnum(m.medium);
            buf.writeResourceLocation(m.id);
            buf.writeByte(m.sides);
        }
    }

    public static GooProfile read(FriendlyByteBuf buf) {
        int known = buf.readVarInt(), in = buf.readVarInt(), out = buf.readVarInt();
        int size = buf.readVarInt();
        if (size < 0 || size > 6) throw new IllegalArgumentException("Invalid sample count");
        var list = new ArrayList<Material>(size);
        for (int i=0;i<size;i++) list.add(new Material(buf.readEnum(Medium.class),buf.readResourceLocation(),buf.readUnsignedByte()));
        return new GooProfile(known,in,out,List.copyOf(list));
    }

    static GooProfile inspect(ServerLevel level, BlockPos pos, int faces) {
        if (!level.hasChunkAt(pos) || faces == 0) return EMPTY;
        var be = level.getBlockEntity(pos);
        var materials = new ArrayList<Material>();
        int known = 0, inputs = 0, outputs = 0;
        boolean mek = ModList.get().isLoaded("mekanism");
        for (var medium : Medium.values()) {
            int mask = medium.faces(faces);
            Object previous=null;
            int previousBit=0;
            for (var side : FACES) {
                int bit = 1 << side.ordinal();
                if ((mask & bit) == 0) continue;
                int flag = bit << (medium.ordinal()*6);
                int role = mek ? MekanismGooIntegration.role(be,medium,side) : -1;
                if (medium == Medium.ENERGY && role < 0) {
                    var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK,pos,side);
                    if (energy != null) role = (energy.canReceive()?1:0) | (energy.canExtract()?2:0);
                }
                if (role >= 0) {
                    known |= flag;
                    if ((role & 1) != 0) inputs |= flag;
                    if ((role & 2) != 0) outputs |= flag;
                }
                if (role == 0 || role == 1 || medium == Medium.ENERGY) continue;
                if (medium == Medium.ITEM) {
                    var items = level.getCapability(Capabilities.ItemHandler.BLOCK,pos,side);
                    if (items == null) continue;
                    if (items==previous) { reuse(materials,medium,previousBit,bit); continue; }
                    previous=items;
                    previousBit=bit;
                    for (int i=0;i<Math.min(items.getSlots(),8);i++) {
                        var stack = items.getStackInSlot(i);
                        if (!stack.isEmpty() && !items.extractItem(i,1,true).isEmpty())
                            add(materials,medium,BuiltInRegistries.ITEM.getKey(stack.getItem()),bit);
                    }
                } else if (medium == Medium.FLUID) {
                    var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK,pos,side);
                    if (fluids == null) continue;
                    if (fluids==previous) { reuse(materials,medium,previousBit,bit); continue; }
                    previous=fluids;
                    previousBit=bit;
                    for (int i=0;i<Math.min(fluids.getTanks(),4);i++) {
                        var fluid = fluids.getFluidInTank(i);
                        if (!fluid.isEmpty() && !fluids.drain(fluid.copyWithAmount(1),
                                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty())
                            add(materials,medium,BuiltInRegistries.FLUID.getKey(fluid.getFluid()),bit);
                    }
                } else if (mek) MekanismGooIntegration.sample(level,pos,side,materials);
            }
        }
        return new GooProfile(known,inputs,outputs,List.copyOf(materials));
    }

    // A barrel or tank commonly exposes the same handler for all six faces.
    private static void reuse(List<Material> samples, Medium medium, int oldBit, int bit) {
        for (int i=0;i<samples.size();i++) {
            var sample=samples.get(i);
            if (sample.medium==medium && (sample.sides & oldBit)!=0)
                samples.set(i,new Material(medium,sample.id,sample.sides | bit));
        }
    }

    public static void add(List<Material> list, Medium medium, ResourceLocation id, int bit) {
        for (int i=0;i<list.size();i++) {
            var m = list.get(i);
            if (m.medium == medium && m.id.equals(id)) {
                list.set(i,new Material(medium,id,m.sides | bit));
                return;
            }
        }
        if (list.size()<6) list.add(new Material(medium,id,bit));
    }
}
