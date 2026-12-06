package com.jdte.mixin;

import com.jdte.common.entities.PlayerCloneActor;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "doTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;tick()V", shift = At.Shift.AFTER), cancellable = true)
    private void jdte$skipCloneClientUpdates(CallbackInfo ci) {
        if ((Object) this instanceof PlayerCloneActor) {
            ci.cancel();
        }
    }
}
