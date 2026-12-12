package com.jdte.common.blockentities;

import com.jdte.common.items.EntitySample;
import com.jdte.common.manager.GooInfectionBudget;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEFluids;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public final class LifeGooBE extends BlockEntity {
    private UUID target;
    private int progress;
    public final FluidTank tank = new FluidTank(Integer.MAX_VALUE, fluid -> fluid.is(JDTEFluids.LIFE_FLUID_SOURCE.get())) {
        @Override
        protected void onContentsChanged() {
            if (isEmpty()) {
                target = null;
                progress = 0;
            }
            setChanged();
            schedule();
        }
    };

    public LifeGooBE(BlockPos pos, BlockState state) { super(JDTEBlockEntities.LIFE_GOO.get(), pos, state); }

    @Override public void onLoad() { super.onLoad(); schedule(); }

    private void schedule() {
        if (!tank.isEmpty() && level instanceof ServerLevel server)
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
    }

    public static int fluidCost(Mob mob) {
        var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        return Math.clamp((int)Math.ceil(25 * mob.getAttributeBaseValue(Attributes.MAX_HEALTH)
                + 100 * (attack == null ? 0 : attack.getBaseValue())), 1, Integer.MAX_VALUE);
    }

    private boolean eligible(Mob mob) {
        if (!mob.isAlive() || mob.isPassenger() || mob.isVehicle() || worldPosition.distToCenterSqr(mob.position()) > 9
                || fluidCost(mob) > tank.getFluidAmount() || !mob.level().hasChunkAt(mob.blockPosition())) return false;
        var state = mob.level().getBlockState(mob.blockPosition());
        return !state.hasBlockEntity() && state.canBeReplaced();
    }

    public void infect(ServerLevel server) {
        if (tank.isEmpty()) return;
        if (!GooInfectionBudget.LIFE.admit(server)) {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1 + server.random.nextInt(4));
            return;
        }
        Mob mob = target != null && server.getEntity(target) instanceof Mob current && eligible(current) ? current : null;
        if (mob == null) {
            if (target != null) setChanged();
            progress = 0;
            target = null;
            var candidates = new ArrayList<Mob>(1);
            server.getEntities(EntityTypeTest.forClass(Mob.class),
                    new AABB(worldPosition).inflate(3), this::eligible, candidates, 1);
            if (!candidates.isEmpty()) mob = candidates.getFirst();
        }
        if (mob != null) {
            target = mob.getUUID();
            server.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, mob.getX(), mob.getY() + mob.getBbHeight()/2,
                    mob.getZ(), 6, .3, .3, .3, .02);
            if (++progress >= 5) {
                var pos = mob.blockPosition();
                int cost = fluidCost(mob);
                if (server.setBlockAndUpdate(pos, JDTEBlocks.BIO_MOTHER_ROCK.get().defaultBlockState())
                        && server.getBlockEntity(pos) instanceof BioMotherRockBE mother) {
                    mother.imprint(EntitySample.from(mob));
                    tank.drain(cost, IFluidHandler.FluidAction.EXECUTE);
                    mob.discard();
                }
                target = null;
                progress = 0;
            }
            setChanged();
        }
        schedule();
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put("tank", tank.writeToNBT(provider, new CompoundTag()));
        if (target != null) tag.putUUID("target", target);
        tag.putInt("progress", progress);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        tank.readFromNBT(provider, tag.getCompound("tank"));
        target = tag.hasUUID("target") ? tag.getUUID("target") : null;
        progress = Math.clamp(tag.getInt("progress"), 0, 4);
    }
}
