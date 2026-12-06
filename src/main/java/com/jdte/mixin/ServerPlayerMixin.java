package com.jdte.mixin;

import com.jdte.common.entities.PlayerCloneActor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Shadow
    private int spawnInvulnerableTime;

    @Redirect(method = "hurt", at = @At(value = "FIELD",
            target = "Lnet/minecraft/server/level/ServerPlayer;spawnInvulnerableTime:I"))
    private int jdte$cloneHasNoLoginProtection(ServerPlayer player) {
        return player instanceof PlayerCloneActor ? 0 : spawnInvulnerableTime;
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;canHarmPlayer(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean jdte$checkIncomingClonePvP(ServerPlayer player, Player attacker) {
        return player instanceof PlayerCloneActor actor ? actor.canBeHurtBy(attacker) : player.canHarmPlayer(attacker);
    }

    @Inject(method = "doTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;tick()V", shift = At.Shift.AFTER), cancellable = true)
    private void jdte$skipCloneClientUpdates(CallbackInfo ci) {
        if ((Object) this instanceof PlayerCloneActor) {
            ci.cancel();
        }
    }
}
