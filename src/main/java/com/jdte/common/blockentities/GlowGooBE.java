package com.jdte.common.blockentities;

import com.jdte.common.blocks.GlowCoating;
import com.jdte.common.blocks.GlowGooBlock;
import com.jdte.setup.JDTEBlockEntities;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

public final class GlowGooBE extends BlockEntity {
    private static final Direction[] SIDES = Direction.values();
    private Set<BlockPos> hosts = Set.of();
    private int brightness = -1;

    public GlowGooBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.GLOW_GOO.get(), pos, state);
    }

    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) apply(server, hosts, 0);
        hosts = Set.of();
        super.setRemoved();
    }

    private void apply(ServerLevel server, Collection<BlockPos> points, int value) {
        var batches = new HashMap<LevelChunk, List<BlockPos>>();
        for (var pos : points) {
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != null) batches.computeIfAbsent(chunk, key -> new ArrayList<>()).add(pos);
        }
        batches.forEach((chunk, positions) -> GlowCoating.change(chunk, positions, value, worldPosition));
    }

    public void spread(ServerLevel server) {
        var state = getBlockState();
        int value = state.getValue(BlockStateProperties.LEVEL);
        var center = worldPosition.relative(state.getValue(GlowGooBlock.FACING).getOpposite());
        var next = new LinkedHashSet<BlockPos>();
        var frontier = new ArrayDeque<BlockPos>();
        if (value > 0 && server.hasChunkAt(center)) {
            var base = server.getBlockState(center);
            if (GlowGooBlock.accepts(base)) {
                next.add(center);
                frontier.add(center);
            }
            while (!frontier.isEmpty() && next.size() < 32) {
                var pos = frontier.removeFirst();
                if (!hosts.contains(pos)) continue;
                for (var side : SIDES) {
                    var p = pos.relative(side);
                    if (p.distManhattan(center) > 4 || next.contains(p) || !server.hasChunkAt(p)
                            || !server.getBlockState(p).is(base.getBlock())) continue;
                    next.add(p);
                    frontier.add(p);
                    if (next.size() == 32) break;
                }
            }
        }
        if (!hosts.isEmpty()) {
            var removed = new HashSet<>(hosts);
            removed.removeAll(next);
            if (!removed.isEmpty()) apply(server, removed, 0);
        }
        var changed = new ArrayList<BlockPos>();
        for (var p : next) {
            var chunk = server.getChunkAt(p);
            if (value != brightness || !hosts.contains(p) || !GlowCoating.hasSource(chunk, p, worldPosition)) changed.add(p);
            if (!hosts.contains(p)) server.sendParticles(ParticleTypes.GLOW, p.getX() + .5, p.getY() + 1.03,
                    p.getZ() + .5, 3, .3, .1, .3, 0);
        }
        if (!changed.isEmpty()) apply(server, changed, value);
        boolean grew = !hosts.containsAll(next);
        hosts = next;
        brightness = value;
        if (value > 0) server.scheduleTick(worldPosition, state.getBlock(), grew ? 10 : 40);
    }
}
