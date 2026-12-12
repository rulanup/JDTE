package com.jdte.common.manager;

import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.common.items.CloneLaborModuleItem.Area;
import com.jdte.common.player.CloneLaborHelper;
import com.jdte.common.player.CloneLaborHelper.Modules;
import com.jdte.common.player.PlayerCloneRecording;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/** One active labor command. All positions are in the actor's loaded level. */
public final class CloneLaborManager {
    private final PlayerCloneActor actor;
    private final Area home;
    private final Map<BlockPos, Integer> retryAfter = new HashMap<>();
    private int tick;
    private int cursor;
    private int nextScan;
    private int nextPickup;
    private boolean preferHarvest;
    private BlockPos goal;
    private ItemEntity drop;
    private Route route;
    private int deadline;

    public CloneLaborManager(PlayerCloneActor actor) {
        this.actor = actor;
        var center = CloneLaborHelper.feet(actor);
        home = new Area(actor.level().dimension().location(), center.offset(-8, -1, -8), center.offset(8, 1, 8), true);
    }

    private Area area(ItemStack module) {
        if (module.isEmpty()) return null;
        var selection = module.get(JDTEDataComponents.LABOR_AREA.get());
        if (selection == null) return home;
        return selection.complete() && selection.valid(actor.level()) ? selection : null;
    }

    public int tick(Modules modules) {
        tick++;
        if (actor.isUsingItem() || actor.isRemoved() || !actor.isAlive()) return 0;
        if (tick % 40 == 0) retryAfter.values().removeIf(until -> until <= tick);
        if (goal == null) {
            if (tick < nextScan) return 0;
            if (preferHarvest) findCrop(modules.harvest());
            if (goal == null && tick >= nextPickup) findDrop(modules.recovery());
            if (goal == null && !preferHarvest) findCrop(modules.harvest());
            if (goal == null) return 0;
            preferHarvest = drop != null;
            deadline = tick + 400;
        }
        var module = drop == null ? modules.harvest() : modules.recovery();
        Area area = area(module);
        if (area == null || !area.contains(goal) || !actor.serverLevel().shouldTickBlocksAt(goal)) {
            return finish(false);
        }
        if (drop != null) {
            if (!CloneLaborHelper.canCollect(actor, module, drop) || !goal.equals(drop.blockPosition())) return finish(false);
        } else if (CloneLaborHelper.seedSlot(actor, goal) < 0) {
            return finish(false);
        }
        var target = drop == null ? goal.getCenter() : drop.position().add(0, .15, 0);
        boolean collectYield = drop == null && modules.recovery().isEmpty();
        double reachSquared = collectYield ? 1.25 : 4;
        if (actor.distanceToSqr(target) <= reachSquared && CloneLaborHelper.visible(actor, target)) {
            lookAt(target);
            if (drop == null) {
                boolean harvesting = !actor.level().isEmptyBlock(goal);
                boolean worked = CloneLaborHelper.farm(actor, module, goal);
                finish(!worked);
                // Let normal player pickup catch this crop's drops after vanilla's pickup delay.
                if (worked && harvesting && collectYield) nextScan = tick + 12;
                return 0;
            }
            drop.playerTouch(actor);
            return finish(drop.isAlive());
        }
        if (tick >= deadline) return finish(true);
        if (route == null || !area.equals(route.area)) route = new Route(CloneLaborHelper.feet(actor), goal, area);
        if (!route.advance()) return route.open.isEmpty() ? finish(true) : 0;
        var next = route.steps.peek();
        if (next == null) return finish(true);
        if (next.getCenter().subtract(actor.position()).horizontalDistanceSqr() < .09
                && Math.abs(next.getY() - actor.getY()) < .4) {
            route.steps.remove();
            next = route.steps.peek();
            if (next == null) return finish(true);
            route.stuck = 0;
        }
        if (++route.stuck > 24 || !PlayerCloneActor.areaLoaded(actor.serverLevel(), next) || !walkable(next)) {
            return finish(true);
        }
        lookAt(next.getCenter().add(0, 1, 0));
        return PlayerCloneRecording.FORWARD | (next.getY() > actor.getY() + .6 ? PlayerCloneRecording.JUMP : 0);
    }

    private void lookAt(Vec3 point) {
        var delta = point.subtract(actor.getEyePosition());
        actor.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        actor.setXRot((float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
    }

    private int finish(boolean failed) {
        if (failed) retryAfter.put(goal, tick + 100);
        goal = null;
        drop = null;
        route = null;
        nextScan = tick + 4;
        return 0;
    }

    private void findDrop(ItemStack module) {
        nextPickup = tick + 10;
        Area area = area(module);
        if (area == null) return;
        var candidates = new ArrayList<ItemEntity>(16);
        actor.serverLevel().getEntities(EntityType.ITEM, area.bounds().expandTowards(0, 1, 0),
                item -> !retryAfter.containsKey(item.blockPosition()) && CloneLaborHelper.canCollect(actor, module, item), candidates, 16);
        drop = candidates.stream().min(Comparator.comparingDouble(actor::distanceToSqr)).orElse(null);
        if (drop != null) goal = drop.blockPosition();
    }

    private void findCrop(ItemStack module) {
        Area area = area(module);
        if (area == null) return;
        int width = area.max().getX() - area.min().getX() + 1;
        int depth = area.max().getZ() - area.min().getZ() + 1;
        int height = area.max().getY() - area.min().getY() + 2;
        int volume = width * depth * height;
        double best = Double.MAX_VALUE;
        // Scan vertically within each column so a floor-only plot is as responsive as a crop selection.
        for (int i = 0; i < Math.min(volume, 64); i++) {
            int index = cursor++ % volume;
            int column = index / height;
            var pos = area.min().offset(column % width, index % height, column / width);
            if (retryAfter.containsKey(pos) || !actor.serverLevel().shouldTickBlocksAt(pos)
                    || CloneLaborHelper.seedSlot(actor, pos) < 0) continue;
            double score = actor.distanceToSqr(pos.getCenter()) + (actor.level().isEmptyBlock(pos) ? 1024 : 0);
            if (score < best) {
                goal = pos;
                best = score;
            }
        }
        cursor %= volume;
        if (goal == null) nextScan = tick + (volume <= 64 ? 10 : 2);
    }

    private boolean walkable(BlockPos pos) {
        var level = actor.serverLevel();
        if (!level.shouldTickBlocksAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var floor = level.getBlockState(pos.below());
        if (!(floor.getBlock() instanceof FarmBlock) && !floor.isFaceSturdy(level, pos.below(), Direction.UP)) return false;
        if (floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS) || !floor.getFluidState().isEmpty()) return false;
        return clear(pos) && clear(pos.above());
    }

    private boolean clear(BlockPos pos) {
        var level = actor.serverLevel();
        var state = level.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && !state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_FIRE)
                && !state.is(Blocks.SWEET_BERRY_BUSH) && !state.is(Blocks.POWDER_SNOW)
                && state.getCollisionShape(level, pos).isEmpty();
    }

    private record Node(BlockPos pos, int cost, int score, Node parent) {}

    // FakePlayer has no Mob navigation. Spread the A* search across admitted labor ticks.
    private final class Route {
        private final PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(Node::score));
        private final Map<BlockPos, Integer> costs = new HashMap<>();
        private final ArrayDeque<BlockPos> steps = new ArrayDeque<>();
        private final BlockPos destination;
        private final Area area;
        private int stuck;

        Route(BlockPos start, BlockPos destination, Area area) {
            this.destination = destination;
            this.area = area;
            costs.put(start, 0);
            open.add(new Node(start, 0, 0, null));
        }

        boolean advance() {
            if (!steps.isEmpty()) return true;
            for (int i = 0; i < 16 && !open.isEmpty(); i++) {
                Node node = open.remove();
                BlockPos here = node.pos();
                if (node.cost() > costs.get(here)) continue;
                if (here.equals(destination) || drop != null && here.equals(destination.above())) {
                    for (var step = node; step.parent() != null; step = step.parent()) steps.addFirst(step.pos());
                    return true;
                }
                if (costs.size() >= 1024) {
                    open.clear();
                    return false;
                }
                for (var side : Direction.Plane.HORIZONTAL) {
                    var next = here.relative(side);
                    if (costs.getOrDefault(next, Integer.MAX_VALUE) <= node.cost() + 1) continue;
                    if (!walkable(next)) {
                        if (walkable(next.above()) && clear(here.above(2))) next = next.above();
                        else if (walkable(next.below()) && clear(next.above())) next = next.below();
                        else continue;
                    }
                    if (area.contains(here) && !area.contains(next)) continue;
                    int cost = node.cost() + (next.getY() == here.getY() ? 1 : 3);
                    if (cost >= costs.getOrDefault(next, Integer.MAX_VALUE)) continue;
                    costs.put(next, cost);
                    open.add(new Node(next, cost, cost + next.distManhattan(destination), node));
                }
            }
            return false;
        }
    }
}
