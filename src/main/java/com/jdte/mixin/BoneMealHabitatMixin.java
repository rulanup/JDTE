package com.jdte.mixin;

import com.jdte.common.blocks.TerrainGooBlock.Habitat;
import com.jdte.common.manager.TerrainGooManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BoneMealItem.class)
public abstract class BoneMealHabitatMixin {
    @WrapOperation(method = "growWaterPlant", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private static Holder<Biome> jdte$reefBiome(Level level, BlockPos pos, Operation<Holder<Biome>> original) {
        return TerrainGooManager.covers(level, pos, Habitat.REEF)
                ? level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.WARM_OCEAN)
                : original.call(level, pos);
    }
}
