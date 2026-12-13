package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.common.acceleration.MotherRockAccelerationHelper;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.integrations.ae2.ExtendedTimeAcceleratorAE2Integration;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Executes one bounded Time Accelerator target request for the Ultimate Time Wand and the
 * shared accelerator scheduler.
 */
public final class UltimateTimeWandTargetRuntime {
    private UltimateTimeWandTargetRuntime() {
    }

    public static int admit(int requestedTicks, int batchSize, long remainingBudget) {
        return TimeAcceleratorExecutionPolicy.requestedTicks(requestedTicks, batchSize, remainingBudget);
    }

    public static Route route(boolean ae2Available, boolean hasTickable, boolean ordinaryAvailable) {
        if (ae2Available && hasTickable) {
            return Route.AE2;
        }
        return ordinaryAvailable ? Route.ORDINARY : Route.NONE;
    }

    static Route route(ServerLevel level, BlockPos pos) {
        return route(true, ExtendedTimeAcceleratorAE2Integration.hasTickable(level, pos),
                hasOrdinaryTarget(level, pos));
    }

    private static boolean hasOrdinaryTarget(ServerLevel level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        boolean motherRock = MotherRockAccelerationHelper.growsByRandomTick(blockEntity);
        if (blockEntity != null && !motherRock) {
            if (blockEntity.isRemoved() || blockEntity instanceof TimeAcceleratorMachine) {
                return false;
            }
            BlockState state = blockEntity.getBlockState();
            @SuppressWarnings("unchecked")
            BlockEntityTicker<BlockEntity> ticker = state.getTicker(
                    level, (BlockEntityType<BlockEntity>) blockEntity.getType());
            return ticker != null && MiscTools.isValidTickAccelBlock(level, state, blockEntity);
        }
        BlockState state = level.getBlockState(pos);
        return (motherRock || !state.hasBlockEntity()) && state.isRandomlyTicking()
                && MiscTools.isValidTickAccelBlock(level, state, null);
    }

    /**
     * Executes one direct wand request. AE2 targets have priority and never also receive an
     * ordinary block-entity or random-tick execution from the same request.
     */
    public static Result execute(ServerLevel level, BlockPos pos, int requestedTicks, long remainingBudget) {
        return execute(new TimeAccelerationTarget(level, pos), requestedTicks,
                JDTEConfig.COMMON.timeAcceleratorExecutionBatchSize.get(), remainingBudget,
                new ServerTargetExecutor());
    }

    static Result execute(int requestedTicks, int batchSize, long remainingBudget, TargetExecutor target) {
        int admittedTicks = admit(requestedTicks, batchSize, remainingBudget);
        if (admittedTicks <= 0) {
            return Result.noWork();
        }

        if (target.hasAe2Tickable()) {
            return target.executeAe2(admittedTicks);
        }
        return target.executeOrdinary(admittedTicks);
    }

    static Result execute(TimeAccelerationTarget target, int requestedTicks, int batchSize,
                          long remainingBudget, TargetExecutor executor) {
        int admittedTicks = admit(requestedTicks, batchSize, remainingBudget);
        if (admittedTicks <= 0) {
            return Result.noWork();
        }

        if (executor.hasAe2Tickable(target)) {
            return executor.executeAe2(target, admittedTicks);
        }
        return executor.executeOrdinary(target, admittedTicks);
    }

    public static Result executeOrdinary(ServerLevel level, BlockPos pos, int requestedTicks, long remainingBudget) {
        return executeOrdinary(new TimeAccelerationTarget(level, pos), requestedTicks, remainingBudget);
    }

    public static Result executeOrdinary(TimeAccelerationTarget target, int requestedTicks, long remainingBudget) {
        BlockEntity blockEntity = target.level().getBlockEntity(target.pos());
        if (blockEntity instanceof CoalescedAcceleratedMachine) {
            return executeBlockEntity(target.level(), target.pos(), blockEntity, requestedTicks);
        }
        int admittedTicks = admit(requestedTicks, JDTEConfig.COMMON.timeAcceleratorExecutionBatchSize.get(), remainingBudget);
        if (admittedTicks <= 0) {
            return Result.noWork();
        }
        return executeOrdinaryTarget(target, admittedTicks);
    }

    private static Result executeOrdinaryTarget(TimeAccelerationTarget target, int requestedTicks) {
        ServerLevel level = target.level();
        BlockPos pos = target.pos();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        boolean motherRock = MotherRockAccelerationHelper.growsByRandomTick(blockEntity);
        if (blockEntity != null && !motherRock) {
            return executeBlockEntity(level, pos, blockEntity, requestedTicks);
        }
        return executeRandomTicks(level, pos, requestedTicks, motherRock);
    }

    @SuppressWarnings("unchecked")
    private static Result executeBlockEntity(ServerLevel level, BlockPos pos, BlockEntity blockEntity, int requestedTicks) {
        if (blockEntity.isRemoved() || blockEntity instanceof TimeAcceleratorMachine) {
            return Result.invalid();
        }
        BlockState state = blockEntity.getBlockState();
        BlockEntityTicker<BlockEntity> ticker = state.getTicker(level, (BlockEntityType<BlockEntity>) blockEntity.getType());
        if (ticker == null || !MiscTools.isValidTickAccelBlock(level, state, blockEntity)) {
            return Result.invalid();
        }
        if (blockEntity instanceof CoalescedAcceleratedMachine coalesced) {
            int multiplier = 1;
            if (blockEntity instanceof BaseMachineBE machine) {
                multiplier = UpgradeHelper.getExecutionMultiplier(machine);
                if (multiplier <= 0 || !UpgradeHelper.mayRunWithUpgrades(machine)) {
                    return new Result(requestedTicks, true, true, null);
                }
            }
            long totalWorkTicks = (long) requestedTicks * multiplier;
            coalesced.accumulateAcceleratedTicks((int) Math.min(Integer.MAX_VALUE, totalWorkTicks));
            return new Result(requestedTicks, true, false, coalesced);
        }

        int executed = 0;
        var controller = GooLinkManager.controller(level, pos);
        int serviced = 0;
        int idleStreak = 0;
        for (; executed < requestedTicks && !blockEntity.isRemoved(); executed++) {
            if (blockEntity instanceof BaseMachineBE machine) {
                if (machine instanceof com.direwolf20.justdirethings.common.blockentities.basebe.RedstoneControlledBE redstone
                        && !redstone.isActiveRedstoneTestOnly()) {
                    break;
                }
                if (!UpgradeHelper.mayRunWithUpgrades(machine)) {
                    break;
                }
                if (!machine.canRun()) {
                    if (++idleStreak >= 2) {
                        break;
                    }
                } else {
                    idleStreak = 0;
                }
            }
            ticker.tick(level, pos, blockEntity.getBlockState(), blockEntity);
            if (controller != null && executed + 1 - serviced >= 128 && !blockEntity.isRemoved()) {
                controller.accelerated(level, pos, 128);
                serviced = executed + 1;
            }
        }
        if (controller != null && executed > serviced && !blockEntity.isRemoved()) {
            controller.accelerated(level, pos, executed - serviced);
        }
        return new Result(executed, true, false, null);
    }

    private static Result executeRandomTicks(ServerLevel level, BlockPos pos, int requestedTicks, boolean motherRock) {
        BlockState state = level.getBlockState(pos);
        if ((!motherRock && state.hasBlockEntity()) || !state.isRandomlyTicking()
                || !MiscTools.isValidTickAccelBlock(level, state, null)) {
            return Result.invalid();
        }
        for (int executed = 0; executed < requestedTicks; executed++) {
            state.randomTick(level, pos, level.random);
        }
        return new Result(requestedTicks, true, false, null);
    }

    public enum Route {
        AE2,
        ORDINARY,
        NONE
    }

    interface TargetExecutor {
        boolean hasAe2Tickable();

        Result executeAe2(int requestedTicks);

        Result executeOrdinary(int requestedTicks);

        boolean hasAe2Tickable(TimeAccelerationTarget target);

        Result executeAe2(TimeAccelerationTarget target, int requestedTicks);

        Result executeOrdinary(TimeAccelerationTarget target, int requestedTicks);
    }

    private static final class ServerTargetExecutor implements TargetExecutor {
        @Override
        public boolean hasAe2Tickable() {
            throw new UnsupportedOperationException("A target is required");
        }

        @Override
        public Result executeAe2(int requestedTicks) {
            throw new UnsupportedOperationException("A target is required");
        }

        @Override
        public Result executeOrdinary(int requestedTicks) {
            throw new UnsupportedOperationException("A target is required");
        }

        @Override
        public boolean hasAe2Tickable(TimeAccelerationTarget target) {
            return ExtendedTimeAcceleratorAE2Integration.hasTickable(target.level(), target.pos());
        }

        @Override
        public Result executeAe2(TimeAccelerationTarget target, int requestedTicks) {
            ExtendedTimeAcceleratorAE2Integration.Result result =
                    ExtendedTimeAcceleratorAE2Integration.accelerate(target.level(), target.pos(), requestedTicks);
            return new Result(result.executed(), result.valid(), result.idle(), null);
        }

        @Override
        public Result executeOrdinary(TimeAccelerationTarget target, int requestedTicks) {
            return executeOrdinaryTarget(target, requestedTicks);
        }
    }

    public static record Result(int executed, boolean valid, boolean idle,
                                CoalescedAcceleratedMachine coalescedTarget) {
        private static Result invalid() {
            return new Result(0, false, true, null);
        }

        private static Result noWork() {
            return new Result(0, true, true, null);
        }
    }
}
