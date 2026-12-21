package com.jdte.common.blockentities;

import com.jdte.JDTE;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.common.manager.GooInfectionBudget;
import com.jdte.common.network.data.TerrainBloomPayload;
import com.jdte.common.region.TerrainInfectionHelper;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

public final class TerrainGooBE extends BlockEntity {
    private ResourceLocation biome;
    private List<ResourceLocation> palette = List.of();
    private int cursor;

    public TerrainGooBE(BlockPos pos, BlockState state) { super(JDTEBlockEntities.TERRAIN_GOO.get(), pos, state); }

    public ResourceLocation biomeSample() { return biome; }

    public int progressPercent() { return Math.clamp(cursor, 0, 256) * 100 / 256; }

    public int paletteSize() { return palette.size(); }

    @Override
    public void onLoad() {
        super.onLoad();
        if (biome == null) {
            biome = switch (getBlockState().getValue(TerrainGooBlock.HABITAT)) {
                case FROST -> Biomes.SNOWY_PLAINS.location();
                case REEF -> Biomes.WARM_OCEAN.location();
                case MYCELIUM -> Biomes.MUSHROOM_FIELDS.location();
                default -> null;
            };
        }
        schedule();
    }

    private void schedule() {
        if (biome != null && cursor < 256 && level instanceof ServerLevel server) {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 8);
        }
    }

    public void infect(ServerLevel server) {
        if (biome == null || cursor >= 256) return;
        if (!GooInfectionBudget.TERRAIN.admit(server)) {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1 + server.random.nextInt(4));
            return;
        }
        cursor = pulse(server, worldPosition, biome, palette, cursor);
        schedule();
    }

    public static int pulse(ServerLevel server, BlockPos carrier, ResourceLocation biome,
                            List<ResourceLocation> palette, int cursor) {
        var target = server.registryAccess().registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME, biome));
        if (target.isEmpty()) return 256;
        var chunk = server.getChunkAt(carrier);
        var origin = chunk.getPos();

        int start = cursor;
        List<Short> heights = new ArrayList<>(8);
        for (int i = 0; i < 8 && cursor < 256; i++, cursor++) {
            int column = TerrainInfectionHelper.column(cursor);
            int x = origin.getMinBlockX() + (column & 15);
            int z = origin.getMinBlockZ() + (column >> 4);
            var pos = new BlockPos(x, chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15), z);
            heights.add((short) pos.getY());
            var state = chunk.getBlockState(pos);
            if (!palette.isEmpty() && server.random.nextInt(4) == 0 && natural(state)) {
                var sample = BuiltInRegistries.BLOCK.getOptional(palette.get(server.random.nextInt(palette.size())));
                if (sample.isPresent() && natural(sample.get().defaultBlockState()))
                    server.setBlock(pos, sample.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        int color = target.get().value().getGrassColor(carrier.getX(), carrier.getZ());
        PacketDistributor.sendToPlayersTrackingChunk(server, origin,
                new TerrainBloomPayload(carrier, start, color, heights));
        if (cursor == 256) {
            var holder = target.orElseThrow();
            chunk.fillBiomesFromNoise((x, y, z, sampler) -> holder, server.getChunkSource().randomState().sampler());
            server.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, carrier.getX() + .5, carrier.getY() + 1,
                    carrier.getZ() + .5, 80, 4, 1.25, 4, .12);
        }
        chunk.setUnsaved(true);
        return cursor;
    }

    public static boolean natural(BlockState state) {
        return !state.hasBlockEntity() && state.getFluidState().isEmpty() && (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.END_STONE) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.ICE) || state.is(Blocks.MOSS_BLOCK)
                || state.is(BlockTags.create(JDTE.id("terrain_materials"))));
    }

    public void describe(ServerPlayer player) {
        player.displayClientMessage(biome == null ? Component.translatable("jdte.habitat.blank")
                : Component.translatable("jdte.terrain_goo.progress", Component.translatable(biome.toLanguageKey("biome")), cursor * 100 / 256), true);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        biome = input.get(JDTEDataComponents.BIOME_SAMPLE.get());
        palette = input.getOrDefault(JDTEDataComponents.SURFACE_PALETTE.get(), List.of());
        schedule();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        if (biome != null) out.set(JDTEDataComponents.BIOME_SAMPLE.get(), biome);
        out.set(JDTEDataComponents.SURFACE_PALETTE.get(), palette);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (biome != null) tag.putString("biome", biome.toString());
        var entries = new ListTag();
        palette.forEach(id -> entries.add(StringTag.valueOf(id.toString())));
        tag.put("palette", entries);
        tag.putInt("cursor", cursor);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        biome = tag.contains("biome") ? ResourceLocation.tryParse(tag.getString("biome")) : null;
        palette = tag.getList("palette", Tag.TAG_STRING).stream().limit(12)
                .map(n -> ResourceLocation.tryParse(n.getAsString())).filter(Objects::nonNull).toList();
        cursor = Math.clamp(tag.getInt("cursor"), 0, 256);
    }
}
