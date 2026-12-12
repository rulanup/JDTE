package com.jdte.common.player;

import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.common.items.CloneLaborModuleItem.Area;
import net.minecraft.world.entity.player.Inventory;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.ArrayList;

public final class CloneLaborHelper {
    private CloneLaborHelper() {}

    public record Modules(boolean life, ItemStack recovery, ItemStack harvest) {
        public boolean empty() { return !life && recovery.isEmpty() && harvest.isEmpty(); }
    }

    public static Modules modules(PlayerCloneActor actor, int tier) {
        return modules(actor.getInventory(), tier);
    }

    public static Modules modules(Inventory inventory, int tier) {
        boolean life = false;
        ItemStack recovery = ItemStack.EMPTY;
        ItemStack harvest = ItemStack.EMPTY;
        int remaining = tier + 1;
        for (var item : inventory.items) {
            if (!life && item.is(JDTEItems.LIFE_SUPPORT_MODULE.get())) life = true;
            else if (recovery.isEmpty() && item.is(JDTEItems.RECOVERY_MODULE.get())) recovery = item;
            else if (harvest.isEmpty() && item.is(JDTEItems.HARVEST_MODULE.get())) harvest = item;
            else continue;
            if (--remaining == 0) break;
        }
        return new Modules(life, recovery, harvest);
    }

    public static boolean newlyBound(ItemStack before, ItemStack after) {
        Area area = after.get(JDTEDataComponents.LABOR_AREA.get());
        return area != null && area.complete() && !area.equals(before.get(JDTEDataComponents.LABOR_AREA.get()));
    }

    public static boolean allows(PlayerCloneActor actor, ItemStack module, BlockPos pos) {
        var area = module.get(JDTEDataComponents.LABOR_AREA.get());
        return area == null || area.complete() && area.valid(actor.level()) && area.contains(pos);
    }

    // Keep a worker's harvest over its plot. Drops still spawn and follow ordinary pickup rules.
    public static void onHarvestDrops(BlockDropsEvent event) {
        if (event.getBreaker() instanceof PlayerCloneActor actor && event.getPos().equals(actor.harvestPosition())) {
            for (var item : event.getDrops()) {
                item.setDeltaMovement(0, item.getDeltaMovement().y, 0);
            }
        }
    }

    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof PlayerCloneActor actor
                && !allows(actor, actor.pickupModule(), event.getItemEntity().blockPosition())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    public static void work(PlayerCloneActor actor, Modules modules, int cycle, boolean autonomous) {
        if (modules.life() && actor.getHealth() < actor.getMaxHealth()) heal(actor);
        if (!modules.recovery().isEmpty()) {
            var nearby = new ArrayList<ItemEntity>(8);
            actor.serverLevel().getEntities(EntityType.ITEM, actor.getBoundingBox().inflate(3),
                    item -> canCollect(actor, modules.recovery(), item), nearby, 8);
            for (var item : nearby) {
                if (visible(actor, item.position().add(0, .15, 0))) item.playerTouch(actor);
            }
        }
        if (autonomous || modules.harvest().isEmpty() || actor.isUsingItem()) return;
        // Passive support during recordings must never redirect the player's recorded movement.
        var feet = feet(actor);
        for (int x = -2; x <= 2; x++) {
            var pos = feet.offset(x, 0, cycle % 5 - 2);
            if (actor.level().hasChunkAt(pos) && !actor.level().isEmptyBlock(pos)
                    && farm(actor, modules.harvest(), pos)) return;
        }
    }

    private static void heal(PlayerCloneActor actor) {
        var inventory = actor.getInventory();
        var dose = new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), 25);
        for (int i = 0; i < inventory.items.size(); i++) {
            var item = inventory.getItem(i);
            if (item.getCount() != 1) continue;
            var tank = FluidUtil.getFluidHandler(item).orElse(null);
            if (tank == null || tank.drain(dose, FluidAction.SIMULATE).getAmount() != 25) continue;
            if (tank.drain(dose, FluidAction.EXECUTE).getAmount() == 25) actor.heal(1);
            inventory.setItem(i, tank.getContainer());
            return;
        }
    }

    public static BlockPos feet(PlayerCloneActor actor) {
        return BlockPos.containing(actor.getX(), actor.getY() + .125, actor.getZ());
    }

    public static boolean visible(PlayerCloneActor actor, Vec3 target) {
        var hit = actor.level().clip(new ClipContext(actor.getEyePosition(), target,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor));
        return hit.getType() == HitResult.Type.MISS;
    }

    public static boolean canCollect(PlayerCloneActor actor, ItemStack module, ItemEntity item) {
        if (module.isEmpty() || !item.isAlive() || item.hasPickUpDelay() || item.level() != actor.level()
                || item.getTarget() != null && !item.getTarget().equals(actor.getUUID())
                || !allows(actor, module, item.blockPosition()) || !actor.serverLevel().shouldTickBlocksAt(item.blockPosition())) return false;
        var bag = actor.getInventory();
        return bag.getFreeSlot() >= 0 || bag.getSlotWithRemainingSpace(item.getItem()) >= 0;
    }

    public static int seedSlot(PlayerCloneActor actor, BlockPos pos) {
        var level = actor.serverLevel();
        if (!level.isInWorldBounds(pos)) return -1;
        var state = level.getBlockState(pos);
        if (state.isAir()) {
            if (!(level.getBlockState(pos.below()).getBlock() instanceof FarmBlock)) return -1;
        } else if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return -1;
        }
        var inventory = actor.getInventory();
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            var seed = inventory.getItem(slot);
            if (!(seed.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof CropBlock crop)) continue;
            if (state.is(crop) || state.isAir() && crop.defaultBlockState().canSurvive(level, pos)) return slot;
        }
        return -1;
    }

    public static boolean farm(PlayerCloneActor actor, ItemStack module, BlockPos pos) {
        var level = actor.serverLevel();
        if (module.isEmpty() || !allows(actor, module, pos) || !actor.mayInteract(level, pos)
                || !actor.mayInteract(level, pos.below()) || !actor.canInteractWithBlock(pos, 0)
                || !visible(actor, pos.getCenter())) return false;
        int slot = seedSlot(actor, pos);
        if (slot < 0) return false;
        var inventory = actor.getInventory();
        var seed = inventory.getItem(slot);
        if (!level.isEmptyBlock(pos) && (!actor.harvest(pos) || !level.isEmptyBlock(pos))) return false;
        if (seed.isEmpty() || inventory.getItem(slot) != seed) return false;
        int selected = inventory.selected;
        inventory.setItem(slot, inventory.getItem(selected));
        inventory.setItem(selected, seed);
        try {
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
            var result = actor.gameMode.useItemOn(actor, level, seed, InteractionHand.MAIN_HAND, hit);
            if (result.consumesAction()) actor.swing(InteractionHand.MAIN_HAND);
            return result.consumesAction();
        } finally {
            var remaining = inventory.getItem(selected);
            inventory.setItem(selected, inventory.getItem(slot));
            inventory.setItem(slot, remaining);
        }
    }
}
