package com.jdte.common.manager;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blockentities.LifeGooBE;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public final class LifeFlowHandler implements IFluidHandler {
    private final Level level;
    private final BlockPos origin;

    public LifeFlowHandler(Level level, BlockPos origin) {
        this.level = level;
        this.origin = origin.immutable();
    }

    private FluidStack contents() {
        if (level instanceof ServerLevel server) {
            var source = GooFlowManager.sourceAt(server, origin);
            if (source != null && source.expires() > server.getGameTime() && source.contents().is(GooFluid.LIFE.source.get())) {
                return source.contents();
            }
        }
        return FluidStack.EMPTY;
    }

    public int getTanks() { return 1; }
    public int getTankCapacity(int tank) { return Integer.MAX_VALUE; }
    public boolean isFluidValid(int tank, FluidStack fluid) { return fluid.is(JDTEFluids.LIFE_FLUID_SOURCE.get()); }
    public FluidStack getFluidInTank(int tank) {
        int stored = contents().getOrDefault(JDTEDataComponents.GOO_LIFE.get(), 0);
        return stored == 0 ? FluidStack.EMPTY : new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), stored);
    }

    public int fill(FluidStack resource, FluidAction action) {
        if (!isFluidValid(0, resource)) return 0;
        var source = contents();
        if (source.isEmpty()) return 0;
        int amount = source.getOrDefault(JDTEDataComponents.GOO_LIFE.get(), 0);
        int accepted = Math.min(Integer.MAX_VALUE - amount, resource.getAmount());
        if (action.execute() && accepted > 0) {
            source.set(JDTEDataComponents.GOO_LIFE.get(), amount + accepted);
            level.getChunkAt(origin).setUnsaved(true);
        }
        return accepted;
    }

    public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
    public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }

    public static void infect(ServerLevel server, BlockPos pos, Mob mob) {
        if (!mob.isAlive() || mob.isPassenger() || mob.isVehicle() || !GooInfectionBudget.LIFE.admit(server)) return;
        var origin = GooFlowManager.upstream(server, pos, GooFluid.LIFE);
        if (origin == null) return;
        var contents = new LifeFlowHandler(server, origin).contents();
        int amount = contents.getOrDefault(JDTEDataComponents.GOO_LIFE.get(), 0);
        if (amount == 0) return;
        int cost = LifeGooBE.fluidCost(mob);
        if (cost > amount) return;
        var target = pos.equals(origin) ? pos.above() : pos;
        var state = server.getBlockState(target);
        if (!state.isAir() && !(state.is(GooFluid.LIFE.block.get()) && !state.getFluidState().isSource())) return;
        if (server.setBlockAndUpdate(target, JDTEBlocks.BIO_MOTHER_ROCK.get().defaultBlockState())
                && server.getBlockEntity(target) instanceof BioMotherRockBE rock) {
            rock.imprint(EntitySample.from(mob));
            contents.set(JDTEDataComponents.GOO_LIFE.get(), amount - cost);
            server.getChunkAt(origin).setUnsaved(true);
            mob.discard();
        }
    }
}
