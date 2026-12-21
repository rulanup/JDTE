package com.jdte.common.blockentities;

import com.jdte.common.blocks.BioMotherRockBlock;
import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEDataComponents;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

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

    private int form() {
        if (sample == null) return 0;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(sample.type()).orElse(null);
        if (type == null) return 0;
        if (type == EntityType.CHICKEN || type == EntityType.PARROT) return 1;
        if (type.getCategory() == MobCategory.WATER_CREATURE
                || type.getCategory() == MobCategory.WATER_AMBIENT
                || type.getCategory() == MobCategory.UNDERGROUND_WATER_CREATURE) return 2;
        if (type.getWidth() > type.getHeight()) return 3;
        if (type.getCategory() == MobCategory.MONSTER) return 4;
        return 5;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide && sample != null
                && getBlockState().getValue(BioMotherRockBlock.FORM) != form()) syncSample();
    }

    public void syncSample() {
        setChanged();
        if (level != null && !level.isClientSide) {
            var state = getBlockState();
            var shaped = state.setValue(BioMotherRockBlock.FORM, form());
            if (shaped != state) level.setBlock(worldPosition, shaped, Block.UPDATE_CLIENTS);
            level.sendBlockUpdated(worldPosition, state, shaped, Block.UPDATE_CLIENTS);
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
