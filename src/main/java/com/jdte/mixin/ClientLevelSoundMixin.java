package com.jdte.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Honours {@code Entity#isSilent()} for lightning sounds.
 *
 * <p>Vanilla's {@code LightningBolt#tick} plays its thunder and impact sounds without consulting the
 * silent flag, so the Charged Lightning Rod's sound toggle used to be a {@code @Redirect} on that call
 * site. Redirectors are first-come-first-served across mods: another mod redirecting the same
 * {@code Level#playLocalSound} invoke (Sunwell does, to retime thunder for its own bolts) makes the
 * second one miss its target, and the non-zero {@code require} then fails the injection check at load.
 * Injecting at the callee's own entry cannot collide with a call-site redirect, so both mods gate the
 * sound independently.</p>
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSoundMixin {

    @Inject(
            method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V",
            at = @At("HEAD"),
            cancellable = true)
    private void jdte$muteSilentLightning(double x, double y, double z, SoundEvent sound, SoundSource source,
                                          float volume, float pitch, boolean distanceDelay, CallbackInfo ci) {
        if (sound != SoundEvents.LIGHTNING_BOLT_THUNDER && sound != SoundEvents.LIGHTNING_BOLT_IMPACT) {
            return;
        }
        ClientLevel level = (ClientLevel) (Object) this;
        // Vanilla passes the bolt's own position, so a tight box selects exactly the bolt that is speaking.
        AABB area = new AABB(x - 1.0D, y - 1.0D, z - 1.0D, x + 1.0D, y + 1.0D, z + 1.0D);
        for (LightningBolt bolt : level.getEntitiesOfClass(LightningBolt.class, area)) {
            if (bolt.isSilent()) {
                ci.cancel();
                return;
            }
        }
    }
}
