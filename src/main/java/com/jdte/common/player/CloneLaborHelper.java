package com.jdte.common.player;

import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.Direction;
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
    private static final int LIFE = 1;
    private static final int RECOVERY = 2;
    private static final int HARVEST = 4;

    private CloneLaborHelper() {}

    public static int modules(PlayerCloneActor actor, int tier) {
        int enabled = 0;
        for (var item : actor.getInventory().items) {
            if (item.is(JDTEItems.LIFE_SUPPORT_MODULE.get())) enabled |= LIFE;
            if (item.is(JDTEItems.RECOVERY_MODULE.get())) enabled |= RECOVERY;
            if (item.is(JDTEItems.HARVEST_MODULE.get())) enabled |= HARVEST;
            if (Integer.bitCount(enabled) >= tier + 1) break;
        }
        return enabled;
    }

    public static void work(PlayerCloneActor actor, int tier, int cycle) {
        int enabled = modules(actor, tier);
        if ((enabled & LIFE) != 0 && actor.getHealth() < actor.getMaxHealth()) heal(actor);
        if ((enabled & RECOVERY) != 0) {
            var nearby = new ArrayList<ItemEntity>(8);
            actor.serverLevel().getEntities(EntityType.ITEM, actor.getBoundingBox().inflate(3),
                    item -> item.isAlive() && !item.hasPickUpDelay(), nearby, 8);
            for (var item : nearby) item.playerTouch(actor);
        }
        if ((enabled & HARVEST) != 0 && !actor.isUsingItem()) harvest(actor, cycle);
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

    private static void harvest(PlayerCloneActor actor, int cycle) {
        var level = actor.serverLevel();
        var inventory = actor.getInventory();
        // Five positions per second cover a 5x5 plot. Require a spare seed before breaking.
        for (int x = -2; x <= 2; x++) {
            var pos = actor.blockPosition().offset(x, 0, cycle % 5 - 2);
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)
                    || !level.mayInteract(actor, pos) || !level.mayInteract(actor, pos.below())) continue;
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
