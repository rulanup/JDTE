package com.jdte.mixin;

import com.jdte.common.entities.MachineLightningEffects;
import com.jdte.common.utils.LightningHitReferenceHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Synced presentation controls on vanilla lightning.
 *
 * <p>The sound gate is a HEAD inject into {@code playLocalSound} rather than a {@code @Redirect} on
 * {@code LightningBolt#tick}: redirectors are first-come-first-served across mods, and a second
 * {@code @Redirect} on the same invoke is skipped (or fails its injection check) when another mod
 * claims that call site. Injecting at the callee's own entry cannot collide with anyone.</p>
 */
@Mixin(LightningBolt.class)
public abstract class LightningBoltEffectsMixin implements MachineLightningEffects {
    @Shadow
    private Set<Entity> hitEntities;

    @Unique
    private static final EntityDataAccessor<Boolean> jdte$RENDER_LIGHTNING =
            SynchedEntityData.defineId(LightningBolt.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void jdte$defineLightningEffects(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(jdte$RENDER_LIGHTNING, true);
    }

    @Override
    public boolean jdte$isLightningRenderEnabled() {
        return ((LightningBolt) (Object) this).getEntityData().get(jdte$RENDER_LIGHTNING);
    }

    @Override
    public void jdte$setLightningRenderEnabled(boolean enabled) {
        ((LightningBolt) (Object) this).getEntityData().set(jdte$RENDER_LIGHTNING, enabled);
    }

    @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
    private void jdte$hideLightning(double distance, CallbackInfoReturnable<Boolean> cir) {
        if (!jdte$isLightningRenderEnabled()) cir.setReturnValue(false);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setSkyFlashTime(I)V"), require = 1)
    private void jdte$controlSkyFlash(Level level, int duration) {
        if (jdte$isLightningRenderEnabled()) level.setSkyFlashTime(duration);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void jdte$clearMachineLightningHitReferencesBeforeTick(CallbackInfo ci) {
        LightningBolt lightning = (LightningBolt) (Object) this;
        LightningHitReferenceHelper.clearMachineLightningReferences(lightning, hitEntities);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void jdte$clearMachineLightningHitReferences(CallbackInfo ci) {
        LightningBolt lightning = (LightningBolt) (Object) this;
        LightningHitReferenceHelper.clearMachineLightningReferences(lightning, hitEntities);
    }
}
