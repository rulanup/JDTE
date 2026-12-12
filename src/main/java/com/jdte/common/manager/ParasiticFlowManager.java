package com.jdte.common.manager;

import com.jdte.common.blockentities.ParasiticGooBE;
import com.jdte.common.fluid.GooChunkData;
import com.jdte.common.fluid.GooFluid;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class ParasiticFlowManager {
    private final Map<BlockPos, Colony> colonies = new LinkedHashMap<>();

    void touch(ServerLevel level, BlockPos fluid, BlockPos host, BlockPos origin, GooChunkData.Source source) {
        if (colonies.containsKey(host) || !ExtendedTimeAccelerationManager.canHostGoo(level, host)) return;
        colonies.put(host, new Colony(level, fluid, host, origin, source));
    }

    void tick(ServerLevel level) {
        if (colonies.isEmpty()) return;
        var iterator = colonies.values().iterator();
        while (iterator.hasNext()) {
            var colony = iterator.next();
            if (!colony.isActive()) {
                iterator.remove();
                if (level.shouldTickBlocksAt(colony.host)) {
                    for (var side : Direction.values()) {
                        var pos = colony.host.relative(side);
                        if (level.hasChunkAt(pos) && level.getBlockState(pos).is(GooFluid.PARASITIC.block.get())) {
                            GooFlowManager.queue(level, pos);
                        }
                    }
                }
                continue;
            }
            colony.tick();
        }
    }

    private static final class Colony implements GooContributor {
        private final ServerLevel level;
        private final BlockPos fluid;
        private final BlockPos host;
        private final BlockPos origin;
        private final GooChunkData.Source source;
        private Map<BlockPos, BlockEntity> hosts = Map.of();
        private long nextSpread;

        Colony(ServerLevel level, BlockPos fluid, BlockPos host, BlockPos origin, GooChunkData.Source source) {
            this.level = level;
            this.fluid = fluid;
            this.host = host;
            this.origin = origin;
            this.source = source;
        }

        public boolean isActive() {
            return level.getGameTime() < source.expires() && level.shouldTickBlocksAt(host) && level.shouldTickBlocksAt(fluid)
                    && GooFlowManager.sourceAt(level, origin) == source && level.getBlockState(fluid).is(GooFluid.PARASITIC.block.get())
                    && (hosts.isEmpty() || hasHost(level, host));
        }

        public BlockState getBlockState() { return GooFluid.PARASITIC.block.get().defaultBlockState(); }

        public boolean hasHost(ServerLevel server, BlockPos pos) {
            var entity = hosts.get(pos);
            return entity != null && !entity.isRemoved() && server.shouldTickBlocksAt(pos);
        }

        void tick() {
            if (level.getGameTime() >= nextSpread) {
                hosts = ParasiticGooBE.spread(level, host, level.getBlockState(host), hosts);
                nextSpread = level.getGameTime() + 20;
            }
            if (!hosts.isEmpty()) ExtendedTimeAccelerationManager.submitGoo(level, this, hosts.keySet());
        }
    }
}
