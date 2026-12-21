package com.jdte.mixin;

import com.jdte.common.blocks.CamouflageData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class CamouflageRemovalMixin implements com.jdte.common.blocks.GlowCoating.Access {
    @org.spongepowered.asm.mixin.Unique
    private volatile it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap jdte$glow;

    @Override public int jdte$emission(long pos) {
        var lights = jdte$glow;
        return lights == null ? 0 : lights.get(pos);
    }

    @Override public void jdte$publish(it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap lights) {
        jdte$glow = lights;
    }

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void jdte$clearReplacedMaterial(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> ci) {
        var chunk = (LevelChunk)(Object)this;
        if (!chunk.getLevel().isClientSide && ci.getReturnValue() != null && !ci.getReturnValue().is(state.getBlock())) {
            CamouflageData.paint(chunk, pos, null);
            com.jdte.common.blocks.GooCoating.clear(chunk, pos);
            if (jdte$emission(pos.asLong()) > 0) com.jdte.common.blocks.GlowCoating.clear(chunk, pos);
        }
    }
}
