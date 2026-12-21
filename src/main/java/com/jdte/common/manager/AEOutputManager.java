package com.jdte.common.manager;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.jdte.common.autoioconfig.AutoIoTransferHelper;
import com.jdte.common.blockentities.GreenhouseEssenceConversionHelper;
import com.jdte.common.greenhouse.ICreativeGreenhouse;
import com.jdte.common.integrations.ae2.AEOutputNetwork;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.upgrades.UpgradeType;
import com.jdte.setup.JDTEConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class AEOutputManager {
    private static final int MAX_BACKOFF = 20;
    private static final int FLUID_TRANSFER_BUDGET = 64_000;
    private static final Map<BaseMachineBE, State> MACHINES =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private AEOutputManager() {
    }

    public static void refresh(BaseMachineBE machine) {
        if (machine == null) return;
        if (machine.getLevel() != null && !(machine.getLevel() instanceof ServerLevel)) {
            MACHINES.remove(machine);
            return;
        }
        // Attachment deserialization can call this before the handler has been fully attached.
        // Track first and let the post-tick validation prune machines without a usable card.
        MACHINES.computeIfAbsent(machine, ignored -> new State()).wake();
    }

    public static void suspend(BaseMachineBE machine) {
        MACHINES.remove(machine);
    }

    public static void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ArrayList<Map.Entry<BaseMachineBE, State>> snapshot;
        synchronized (MACHINES) {
            snapshot = new ArrayList<>(MACHINES.entrySet());
        }
        for (Map.Entry<BaseMachineBE, State> entry : snapshot) {
            BaseMachineBE machine = entry.getKey();
            if (machine.isRemoved()) {
                MACHINES.remove(machine);
                continue;
            }
            if (machine.getLevel() != null && !(machine.getLevel() instanceof ServerLevel)) {
                MACHINES.remove(machine);
                continue;
            }
            if (!(machine.getLevel() instanceof ServerLevel level)) continue;
            if (level.getServer() != server) continue;
            State state = entry.getValue();
            // Check for actual outputs once on registration, after the handler has been attached.
            if (!UpgradeHelper.hasAEOutputUpgrade(machine)
                    || !state.outputVerified && !AutoIoTransferHelper.supportsAEOutput(machine)) {
                MACHINES.remove(machine);
                continue;
            }
            state.outputVerified = true;
            boolean isAdvanced = UpgradeHelper.hasAdvancedAEOutputUpgrade(machine);
            if (!isAdvanced && level.getGameTime() < state.nextAttemptTick) continue;

            int passes = isAdvanced ? 10 : 1;
            boolean anyMoved = false;
            for (int pass = 0; pass < passes; pass++) {
                boolean moved = flush(level, machine);
                if (moved) {
                    anyMoved = true;
                } else {
                    break;
                }
            }

            if (anyMoved) {
                state.failureBackoff = 0;
                state.nextAttemptTick = level.getGameTime()
                        + (isAdvanced ? 0 : JDTEConfig.COMMON.aeOutputReturnInterval.get());
                machine.setChanged();
            } else {
                if (isAdvanced) {
                    state.failureBackoff = 0;
                    state.nextAttemptTick = level.getGameTime() + 1;
                } else {
                    state.failureBackoff = state.failureBackoff <= 0 ? 5 : Math.min(MAX_BACKOFF, state.failureBackoff * 2);
                    state.nextAttemptTick = level.getGameTime() + state.failureBackoff;
                }
            }
        }
    }

    public static boolean flush(ServerLevel level, BaseMachineBE machine) {
        if (machine == null || level == null) return false;
        ItemStack upgrade = UpgradeHelper.getAEOutputUpgrade(machine);
        if (upgrade.isEmpty() || !AEOutputNetwork.isLinked(upgrade)) return false;
        GreenhouseEssenceConversionHelper.prepareOutput(level, machine);
        boolean isAdvanced = UpgradeHelper.hasAdvancedAEOutputUpgrade(machine)
                || UpgradeHelper.isUpgrade(upgrade, UpgradeType.ADVANCED_AE_OUTPUT);
        AutoIoTransferHelper.AEOutputRoutes routes = AutoIoTransferHelper.getAEOutputRoutes(machine);
        long movedItems = machine instanceof ICreativeGreenhouse greenhouse
                ? flushInfiniteItems(level, upgrade, greenhouse)
                : flushItems(level, upgrade, machine, routes.itemSlots());
        int movedFluid = flushFluid(level, upgrade, routes.fluidOutput(), isAdvanced);
        return movedItems > 0 || movedFluid > 0;
    }

    private static long flushInfiniteItems(ServerLevel level, ItemStack upgrade,
                                           ICreativeGreenhouse greenhouse) {
        List<ItemStack> prototypes = new ArrayList<>(greenhouse.distinctOutputTypes());
        for (int entry = 0; entry < greenhouse.distinctOutputTypes(); entry++) {
            ItemStack prototype = greenhouse.catalogPrototypeAt(entry);
            if (!prototype.isEmpty()) prototypes.add(prototype);
        }
        return AEOutputNetwork.transferInfiniteItems(level, upgrade, prototypes).moved();
    }

    private static long flushItems(ServerLevel level, ItemStack upgrade, BaseMachineBE machine, int[] slots) {
        List<AEOutputNetwork.ItemSource> sources = new ArrayList<>(slots.length);
        collectItemSources(machine, slots, sources);
        AEOutputNetwork.ItemTransferResult result = AEOutputNetwork.transferItems(level, upgrade, sources);
        for (BaseMachineBE changed : result.changedMachines()) changed.setChanged();
        return result.moved();
    }

    private static void collectItemSources(BaseMachineBE machine, int[] slots,
                                           List<AEOutputNetwork.ItemSource> target) {
        ItemStackHandler handler = machine.getMachineHandler();
        if (handler == null || slots.length == 0) return;
        for (int slot : slots) {
            if (slot < 0 || slot >= handler.getSlots() || handler.getStackInSlot(slot).isEmpty()) continue;
            if (machine.getLevel() instanceof ServerLevel level
                    && GreenhouseEssenceConversionHelper.shouldRetainForConversion(level, machine, handler.getStackInSlot(slot))) continue;
            target.add(new AEOutputNetwork.ItemSource(machine, handler, slot));
        }
    }

    private static int flushFluid(ServerLevel level, ItemStack upgrade, IFluidHandler source, boolean isAdvanced) {
        if (source == null) return 0;
        int budget = isAdvanced ? Integer.MAX_VALUE : FLUID_TRANSFER_BUDGET;
        if (budget <= 0) return 0;
        FluidStack offered = source.drain(budget, IFluidHandler.FluidAction.SIMULATE);
        if (offered.isEmpty()) return 0;
        int accepted = AEOutputNetwork.insertFluid(level, upgrade, offered, true);
        if (accepted <= 0) return 0;
        FluidStack drained = source.drain(Math.min(accepted, offered.getAmount()), IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) return 0;
        int inserted = AEOutputNetwork.insertFluid(level, upgrade, drained, false);
        if (inserted < drained.getAmount()) {
            source.fill(drained.copyWithAmount(drained.getAmount() - Math.max(0, inserted)),
                    IFluidHandler.FluidAction.EXECUTE);
        }
        return Math.max(0, inserted);
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            synchronized (MACHINES) {
                MACHINES.keySet().removeIf(machine -> machine.getLevel() == level);
            }
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        synchronized (MACHINES) {
            MACHINES.keySet().removeIf(machine -> machine.getLevel() instanceof ServerLevel level
                    && level.getServer() == event.getServer());
        }
    }

    public static class State {
        boolean outputVerified;
        int failureBackoff;
        long nextAttemptTick;

        private void wake() {
            failureBackoff = 0;
            nextAttemptTick = 0L;
        }
    }
}

