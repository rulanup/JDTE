package com.jdte.common.blockentities;

import com.jdte.JDTE;
import com.jdte.common.blocks.ParasiticGooBlock;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.setup.JDTEBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ParasiticGooBE extends BlockEntity implements TimeAcceleratorMachine, com.jdte.common.manager.GooContributor {
    public static final int RADIUS = 4;
    private static final int MAX_HOSTS = 32;
    private Map<BlockPos, BlockEntity> hosts = Map.of();
    private long nextSpread;
    @Nullable
    private ResourceLocation anchorType;

    public ParasiticGooBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.PARASITIC_GOO.get(), pos, state);
    }

    public BlockPos hostPos() { return worldPosition.relative(getBlockState().getValue(ParasiticGooBlock.FACING).getOpposite()); }

    public int targetCount() { return hosts.size(); }

    public boolean isActive() {
        return !isRemoved() && level != null && getBlockState().getValue(ParasiticGooBlock.ENABLED)
                && !getBlockState().getValue(ParasiticGooBlock.POWERED);
    }

    public boolean hasHost(ServerLevel server, BlockPos pos) {
        BlockEntity be = hosts.get(pos);
        return be != null && !be.isRemoved() && server.shouldTickBlocksAt(pos);
    }

    public void tick(ServerLevel server) {
        if (!isActive()) {
            hosts = Map.of();
            nextSpread = 0;
            return;
        }
        BlockPos center = hostPos();
        if (!server.shouldTickBlocksAt(center)) {
            hosts = Map.of();
            nextSpread = 0;
            return;
        }
        if (server.getGameTime() >= nextSpread || !hosts.isEmpty() && !hasHost(server, center)) {
            var host = server.getBlockState(center);
            var id = BuiltInRegistries.BLOCK.getKey(host.getBlock());
            if (anchorType != null && !anchorType.equals(id)) {
                server.destroyBlock(worldPosition, true);
                return;
            }
            if (anchorType == null) {
                anchorType = id;
                setChanged();
            }
            hosts = spread(server, center, host, hosts);
            nextSpread = server.getGameTime() + 20;
        }
        if (!hosts.isEmpty()) ExtendedTimeAccelerationManager.submitGoo(server, this, hosts.keySet());
    }

    public static Map<BlockPos, BlockEntity> spread(ServerLevel server, BlockPos center, BlockState source,
                                                     Map<BlockPos, BlockEntity> hosts) {
        List<TagKey<Block>> families = source.getTags()
                .filter(tag -> tag.location().getNamespace().equals(JDTE.MODID)
                        && tag.location().getPath().startsWith("parasite_families/")).toList();
        Map<BlockPos, BlockEntity> found = new LinkedHashMap<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
        frontier.add(center);
        visited.add(center);
        while (!frontier.isEmpty() && found.size() < MAX_HOSTS) {
            BlockPos pos = frontier.removeFirst();
            if (!server.shouldTickBlocksAt(pos)) continue;
            var state = server.getBlockState(pos);
            if (!state.is(source.getBlock()) && families.stream().noneMatch(state::is)) continue;
            if (!ExtendedTimeAccelerationManager.canHostGoo(server, pos)) continue;
            found.put(pos, server.getBlockEntity(pos));
            if (!hosts.containsKey(pos)) {
                server.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + 0.5, pos.getY() + 1.05,
                        pos.getZ() + 0.5, 5, 0.35, 0.06, 0.35, 0);
            }
            // New hosts may transmit only on the next spread pulse.
            if (!hosts.containsKey(pos)) continue;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (Math.abs(next.getX() - center.getX()) <= RADIUS
                        && Math.abs(next.getY() - center.getY()) <= RADIUS
                        && Math.abs(next.getZ() - center.getZ()) <= RADIUS && visited.add(next)) {
                    frontier.addLast(next);
                }
            }
        }
        return found;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (anchorType != null) tag.putString("anchor_type", anchorType.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        anchorType = tag.contains("anchor_type") ? ResourceLocation.tryParse(tag.getString("anchor_type")) : null;
    }
}
