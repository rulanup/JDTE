package com.jdte.common.blockentities;

import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class MineralGrowthBE extends BlockEntity {
    @Nullable private ResourceLocation source;

    public MineralGrowthBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.MINERAL_GROWTH.get(), pos, state);
    }

    @Nullable
    public ResourceLocation source() {
        return source;
    }

    @Nullable
    public Block sourceBlock() {
        return source == null ? null : BuiltInRegistries.BLOCK.getOptional(source)
                .filter(block -> !block.defaultBlockState().isAir() && !block.defaultBlockState().hasBlockEntity())
                .orElse(null);
    }

    @Nullable
    public GelCatalysisRecipe growthRule(ServerLevel level) {
        Block block = sourceBlock();
        return block == null ? null : MineralCatalysisHelper.growthRule(level, block);
    }

    public void setSource(ResourceLocation source) {
        if (!Objects.equals(this.source, source)) {
            this.source = source;
            syncSource();
        }
    }

    public void syncSource() {
        setChanged();
        if (level instanceof ServerLevel server) {
            BlockState state = getBlockState();
            server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (source != null) {
            tag.putString("source", source.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation previous = source;
        source = tag.contains("source") ? ResourceLocation.tryParse(tag.getString("source")) : null;
        if (level != null && level.isClientSide && !Objects.equals(previous, source)) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        source = input.get(JDTEDataComponents.MINERAL_SOURCE.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (source != null) {
            components.set(JDTEDataComponents.MINERAL_SOURCE.get(), source);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
