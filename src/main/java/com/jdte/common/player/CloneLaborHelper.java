package com.jdte.common.player;

import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.CropBlock;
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
        boolean life = false;
        ItemStack recovery = ItemStack.EMPTY;
        ItemStack harvest = ItemStack.EMPTY;
        int remaining = tier + 1;
        for (var item : actor.getInventory().items) {
            if (!life && item.is(JDTEItems.LIFE_SUPPORT_MODULE.get())) life = true;
            else if (recovery.isEmpty() && item.is(JDTEItems.RECOVERY_MODULE.get())) recovery = item;
            else if (harvest.isEmpty() && item.is(JDTEItems.HARVEST_MODULE.get())) harvest = item;
            else continue;
            if (--remaining == 0) break;
        }
        return new Modules(life, recovery, harvest);
    }

    public static boolean allows(PlayerCloneActor actor, ItemStack module, BlockPos pos) {
        var area = module.get(JDTEDataComponents.LABOR_AREA.get());
        if (area == null) return true;
        if (!area.complete() || !area.valid(actor.level())) return false;
        // A one-layer floor selection includes crops and items resting on it.
        return pos.getX() >= area.min().getX() && pos.getX() <= area.max().getX()
                && pos.getZ() >= area.min().getZ() && pos.getZ() <= area.max().getZ()
                && pos.getY() >= area.min().getY() && pos.getY() <= area.max().getY() + 1;
    }

    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof PlayerCloneActor actor
                && !allows(actor, actor.pickupModule(), event.getItemEntity().blockPosition())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    public static void work(PlayerCloneActor actor, Modules modules, int cycle) {
        if (modules.life() && actor.getHealth() < actor.getMaxHealth()) heal(actor);
        if (!modules.recovery().isEmpty()) {
            var nearby = new ArrayList<ItemEntity>(8);
            actor.serverLevel().getEntities(EntityType.ITEM, actor.getBoundingBox().inflate(3),
                    item -> item.isAlive() && !item.hasPickUpDelay() && allows(actor, modules.recovery(), item.blockPosition()), nearby, 8);
            for (var item : nearby) item.playerTouch(actor);
        }
        if (!modules.harvest().isEmpty() && !actor.isUsingItem()) harvest(actor, modules.harvest(), cycle);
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

    private static void harvest(PlayerCloneActor actor, ItemStack module, int cycle) {
        var level = actor.serverLevel();
        var inventory = actor.getInventory();
        // Five positions per second cover a 5x5 plot. Require a spare seed before breaking.
        for (int x = -2; x <= 2; x++) {
            var pos = BlockPos.containing(actor.getX(), actor.getY() + .125, actor.getZ()).offset(x, 0, cycle % 5 - 2);
            if (!allows(actor, module, pos) || !actor.mayInteract(level, pos) || !actor.mayInteract(level, pos.below())) continue;
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) continue;
            for (int slot = 0; slot < inventory.items.size(); slot++) {
                var seed = inventory.getItem(slot);
                if (!(seed.getItem() instanceof BlockItem item) || item.getBlock() != crop) continue;
                if (!actor.gameMode.destroyBlock(pos) || !level.isEmptyBlock(pos)) return;
                int selected = inventory.selected;
                var held = inventory.getItem(selected);
                inventory.setItem(slot, held);
                inventory.setItem(selected, seed);
                try {
                    var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
                    actor.gameMode.useItemOn(actor, level, seed, InteractionHand.MAIN_HAND, hit);
                } finally {
                    var remaining = inventory.getItem(selected);
                    inventory.setItem(selected, inventory.getItem(slot));
                    inventory.setItem(slot, remaining);
                }
                return;
            }
        }
    }
}
