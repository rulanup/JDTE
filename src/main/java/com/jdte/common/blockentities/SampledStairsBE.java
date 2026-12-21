package com.jdte.common.blockentities;

import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class SampledStairsBE extends BlockEntity {
    public static final ModelProperty<ResourceLocation> MATERIAL = new ModelProperty<>();
    @Nullable
    private ResourceLocation sample;

    public SampledStairsBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.SAMPLED_STAIRS.get(), pos, state);
    }

    @Nullable
    public ResourceLocation sample() {
        return sample;
    }

    public void setSample(ResourceLocation sample) {
        this.sample = sample;
        syncSample();
    }

    public void syncSample() {
        setChanged();
        if (level != null && !level.isClientSide) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (sample != null) {
            tag.putString("sample", sample.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation previous = sample;
        sample = tag.contains("sample") ? ResourceLocation.tryParse(tag.getString("sample")) : null;
        if (sample != null && sample.getPath().isBlank()) sample = null;
        if (level != null && level.isClientSide && !Objects.equals(previous, sample)) {
            requestModelDataUpdate();
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ModelData getModelData() {
        return sample == null ? ModelData.EMPTY : ModelData.of(MATERIAL, sample);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        sample = input.get(JDTEDataComponents.BUILDING_SAMPLE.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (sample != null) {
            components.set(JDTEDataComponents.BUILDING_SAMPLE.get(), sample);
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
