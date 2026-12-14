package com.jdte.common.manager;

import com.jdte.common.blocks.CamouflageData;
import com.jdte.common.fluid.GooChunkData;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.LiquidBlock;
import com.jdte.common.fluid.GooChunkData.Source;
import com.jdte.common.fluid.GooFluid;
import com.jdte.common.fluid.GooLiquidBlock;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEDataComponents;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class GooFlowManager {
    private static final int CONTACT_BUDGET = 64;
    private static final int EXPIRY_BUDGET = 32;
    private static final Direction[] FACES = Direction.values();
    private final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
    private final TreeMap<Long, LongOpenHashSet> expiry = new TreeMap<>();
    private final Long2ObjectOpenHashMap<ResourceLocation> painted = new Long2ObjectOpenHashMap<>();
    private final Map<LevelChunk, Map<Long, ResourceLocation>> paintBatch = new IdentityHashMap<>();
    private final GlowFlowManager glow = new GlowFlowManager();
    private final ParasiticFlowManager parasites = new ParasiticFlowManager();
    private final TerrainFlowManager terrain = new TerrainFlowManager();
    private final GooContactHandler contacts = new GooContactHandler();

    public static GooFlowManager get(ServerLevel level) {
        return level.getData(JDTEAttachments.GOO_RUNTIME);
    }

    public static void queue(ServerLevel level, BlockPos pos) {
        get(level).pending.add(pos.asLong());
    }

    public static void place(ServerLevel level, BlockPos pos, GooFluid kind, BlockState state, BlockState old) {
        if (state.getFluidState().isSource()) {
            if (!old.is(state.getBlock()) || !old.getFluidState().isSource()) {
                initialize(level, pos, kind, new FluidStack(kind.source.get(), 1000));
            }
        } else {
            var chunk = level.getChunkAt(pos);
            var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
            get(level).forget(pos.asLong(), data.sources.remove(pos.asLong()));
            data.flow.add(pos.asLong());
            chunk.setUnsaved(true);
            queue(level, pos);
        }
    }

    public static void initialize(ServerLevel level, BlockPos pos, GooFluid kind, DataComponentHolder input) {
        var state = level.getBlockState(pos);
        if (!state.is(kind.block.get()) || !state.getFluidState().isSource()) return;
        var stack = new FluidStack(kind.source.get(), 1000);
        GooFluid.copyData(input, stack);
        int time = stack.getOrDefault(JDTEDataComponents.GOO_TIME.get(), GooFluid.DURATION);
        stack.remove(JDTEDataComponents.GOO_TIME.get());
        var source = new Source(level.getGameTime() + Math.clamp(time, 1, GooFluid.DURATION), stack);
        var chunk = level.getChunkAt(pos);
        var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
        data.flow.remove(pos.asLong());
        var previous = data.sources.put(pos.asLong(), source);
        var manager = get(level);
        manager.forget(pos.asLong(), previous);
        manager.track(pos.asLong(), source);
        chunk.setUnsaved(true);
    }

    private void track(long key, Source source) {
        expiry.computeIfAbsent(source.expires(), ignored -> new LongOpenHashSet()).add(key);
        pending.add(key);
    }

    private void forget(long key, @Nullable Source source) {
        if (source == null) return;
        glow.detach(source, pending);
        var group = expiry.get(source.expires());
        if (group != null && group.remove(key) && group.isEmpty()) expiry.remove(source.expires());
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        var manager = get(level);
        long key = pos.asLong();
        manager.glow.remove(level, key);
        var chunk = level.getChunkAt(pos);
        if (!chunk.hasData(JDTEAttachments.GOO_FLOWS)) return;
        var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
        manager.pending.remove(key);
        manager.painted.remove(key);
        manager.forget(key, data.sources.remove(key));
        data.flow.remove(key);
        if (data.sources.isEmpty() && data.flow.isEmpty()) chunk.removeData(JDTEAttachments.GOO_FLOWS);
        chunk.setUnsaved(true);
    }

    public void chunkChanged(LevelChunk chunk, boolean loaded) {
        var data = chunk.getData(JDTEAttachments.GOO_FLOWS);
        if (!loaded) {
            terrain.unload(chunk);
            if (!glow.isEmpty() && chunk.getLevel() instanceof ServerLevel server) {
                for (long key : data.sources.keySet()) glow.remove(server, key);
                for (long key : data.flow) glow.remove(server, key);
            }
        }
        for (var entry : data.sources.long2ObjectEntrySet()) {
            long key = entry.getLongKey();
            if (loaded) track(key, entry.getValue());
            else {
                forget(key, entry.getValue());
                pending.remove(key);
                painted.remove(key);
            }
        }
        if (loaded) pending.addAll(data.flow);
        else {
            pending.removeAll(data.flow);
            for (long key : data.flow) painted.remove(key);
        }
    }

    @Nullable
    static Source sourceAt(ServerLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null || !chunk.hasData(JDTEAttachments.GOO_FLOWS)) return null;
        return chunk.getData(JDTEAttachments.GOO_FLOWS).sources.get(pos.asLong());
    }

    public static FluidStack collect(ServerLevel level, BlockPos pos, GooFluid kind) {
        var source = sourceAt(level, pos);
        if (source == null || !source.contents().is(kind.source.get()) || source.expires() <= level.getGameTime()) {
            return FluidStack.EMPTY;
        }
        var result = source.contents().copy();
        result.set(JDTEDataComponents.GOO_TIME.get(), (int) (source.expires() - level.getGameTime()));
        return result;
    }

    private static net.minecraft.world.level.material.FluidState upstreamFluid(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof com.jdte.common.blocks.TideGateBlock
                ? com.jdte.common.blocks.TideGateBlock.stream(level, pos, state) : state.getFluidState();
    }

    @Nullable
    static BlockPos upstream(ServerLevel level, BlockPos start, GooFluid kind) {
        var pos = start;
        var state = level.getFluidState(pos);
        while (!state.isSource()) {
            var above = pos.above();
            var top = upstreamFluid(level, above);
            if (top.getType().isSame(kind.source.get())) {
                pos = above;
                state = top;
                continue;
            }
            BlockPos next = null;
            for (var direction : Direction.Plane.HORIZONTAL) {
                var neighbor = pos.relative(direction);
                if (!level.hasChunkAt(neighbor)) continue;
                var fluid = upstreamFluid(level, neighbor);
                if (fluid.getAmount() > state.getAmount() && fluid.getType().isSame(kind.source.get())) {
                    next = neighbor;
                    state = fluid;
                }
            }
            if (next == null) return null;
            pos = next;
        }
        return pos;
    }

    public static boolean samplePattern(ServerLevel level, BlockPos pos, ResourceLocation sample) {
        var source = sourceAt(level, pos);
        if (source == null || !source.contents().is(GooFluid.PATTERN.source.get()) || source.expires() <= level.getGameTime()) return false;
        source.contents().set(JDTEDataComponents.BUILDING_SAMPLE.get(), sample);
        level.getChunkAt(pos).setUnsaved(true);
        queue(level, pos);
        return true;
    }

    private void paint(ServerLevel level, BlockPos pos, Source source) {
        var sample = source.contents().get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (sample == null || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(sample)) return;
        boolean propagate = !sample.equals(painted.put(pos.asLong(), sample));
        for (var face : FACES) {
            var target = pos.relative(face);
            if (!level.hasChunkAt(target)) continue;
            var state = level.getBlockState(target);
            if (state.is(GooFluid.PATTERN.block.get())) {
                if (propagate) queue(level, target);
            } else if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock)) {
                var chunk = level.getChunkAt(target);
                if (!sample.equals(CamouflageData.at(chunk, target))) {
                    paintBatch.computeIfAbsent(chunk, ignored -> new HashMap<>()).putIfAbsent(target.asLong(), sample);
                }
            }
        }
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        for (int i = 0; i < EXPIRY_BUDGET && !expiry.isEmpty() && expiry.firstKey() <= now; i++) {
            var group = expiry.firstEntry();
            var iterator = group.getValue().iterator();
            long key = iterator.nextLong();
            iterator.remove();
            if (group.getValue().isEmpty()) expiry.pollFirstEntry();
            var pos = BlockPos.of(key);
            var source = sourceAt(level, pos);
            if (source == null || source.expires() > now) continue;
            if (level.getFluidState(pos).is(source.contents().getFluid())) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            } else remove(level, pos);
        }
        int budget = Math.min(CONTACT_BUDGET, pending.size());
        for (int i = 0; i < budget && !pending.isEmpty(); i++) {
            var pos = BlockPos.of(pending.removeFirstLong());
            if (!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof GooLiquidBlock block)) {
                remove(level, pos);
                continue;
            }
            if (block.kind == GooFluid.LIFE) continue;
            var origin = upstream(level, pos, block.kind);
            if (origin == null) {
                if (block.kind == GooFluid.GLOW) glow.remove(level, pos.asLong());
                level.scheduleTick(pos, state.getFluidState().getType(), 1);
                continue;
            }
            var source = sourceAt(level, origin);
            if (source == null || source.expires() <= now || !source.contents().is(block.kind.source.get())) {
                if (block.kind == GooFluid.GLOW) glow.remove(level, pos.asLong());
                continue;
            }
            if (block.kind == GooFluid.GLOW) {
                glow.touch(level, pos, source);
                continue;
            }
            if (block.kind == GooFluid.TERRAIN) {
                terrain.enter(level, pos, source);
                continue;
            }
            if (block.kind == GooFluid.PATTERN) {
                paint(level, pos, source);
                continue;
            }
            if (block.kind == GooFluid.PATTERN_RESTORE) {
                restorePattern(level, pos);
                continue;
            }
            for (var face : FACES) {
                var target = pos.relative(face);
                if (!level.hasChunkAt(target)) continue;
                if (block.kind == GooFluid.PARASITIC) parasites.touch(level, pos, target, origin, source);
                else contacts.apply(level, target, face, block.kind);
            }
        }
        parasites.tick(level);
        terrain.tick(level);
        if (!paintBatch.isEmpty()) {
            paintBatch.forEach(CamouflageData::paintBatch);
            paintBatch.clear();
        }
    }

    private void restorePattern(ServerLevel level, BlockPos fluidPos) {
        for (var face : FACES) {
            BlockPos target = fluidPos.relative(face);
            if (!level.hasChunkAt(target)) continue;
            var chunk = level.getChunkAt(target);
            if (CamouflageData.at(chunk, target) != null)
                paintBatch.computeIfAbsent(chunk, ignored -> new HashMap<>()).put(target.asLong(), null);
        }
    }
}
