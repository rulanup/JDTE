package com.jdte.common.blockentities;

import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class BioMotherRockBE extends BlockEntity {
    @Nullable
    private EntitySample sample;

    public BioMotherRockBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.BIO_MOTHER_ROCK.get(), pos, state);
    }

    @Nullable
    public EntitySample sample() {
        return sample;
    }

    public void imprint(EntitySample sample) {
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
            EntitySample.CODEC.encodeStart(NbtOps.INSTANCE, sample).result().ifPresent(value -> tag.put("sample", value));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        EntitySample previous = sample;
        sample = EntitySample.CODEC.parse(NbtOps.INSTANCE, tag.getCompound("sample")).result().orElse(null);
        if (level != null && level.isClientSide && !Objects.equals(previous, sample)) {
            var state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        sample = input.get(JDTEDataComponents.ENTITY_SAMPLE.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (sample != null) {
            components.set(JDTEDataComponents.ENTITY_SAMPLE.get(), sample);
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
