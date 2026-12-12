package com.jdte.client.entityrenders;

import com.jdte.JDTE;
import com.jdte.common.items.EntitySample;
import com.jdte.common.network.data.CloneAppearancePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = JDTE.MODID, value = Dist.CLIENT)
public final class CloneAppearanceEvents {
    private static final Map<UUID, EntitySample> FORMS = new HashMap<>();
    private static final Map<Player, Preview> MODELS = new WeakHashMap<>();

    private CloneAppearanceEvents() {}

    public static void update(CloneAppearancePayload payload) {
        payload.sample().ifPresentOrElse(sample -> FORMS.put(payload.player(), sample), () -> FORMS.remove(payload.player()));
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        FORMS.clear();
        MODELS.clear();
    }

    @SubscribeEvent
    public static void onPlayer(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (FORMS.isEmpty() || player.isInvisible() || player.isSpectator()
                || player.level().getPlayerByUUID(player.getUUID()) != player) return;
        if (render(player, FORMS.get(player.getUUID()), player.getYRot(), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight())) event.setCanceled(true);
    }

    static boolean render(Player player, EntitySample sample, float yaw, float partialTick, PoseStack pose,
                          MultiBufferSource buffers, int light) {
        if (sample == null) return false;
        Preview preview = MODELS.get(player);
        if (preview == null || !sample.equals(preview.sample)) {
            preview = new Preview(player, sample);
            MODELS.put(player, preview);
        }
        var mob = preview.mob;
        if (mob == null) return false;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob);
        if (renderer == null) return false;
        mob.setPos(player.position());
        mob.setYRot(yaw);
        mob.setXRot(player.getXRot());
        mob.xRotO = player.xRotO;
        mob.yBodyRot = player.yBodyRot;
        mob.yBodyRotO = player.yBodyRotO;
        mob.yHeadRot = player.yHeadRot;
        mob.yHeadRotO = player.yHeadRotO;
        mob.attackAnim = player.attackAnim;
        mob.oAttackAnim = player.oAttackAnim;
        mob.setOnGround(player.onGround());
        if (mob.tickCount != player.tickCount) {
            mob.tickCount = player.tickCount;
            mob.walkAnimation.update(player.walkAnimation.speed(), 1);
        }
        float scale = Math.min(1.8F / mob.getBbHeight(), 1.25F / mob.getBbWidth());
        pose.pushPose();
        try {
            if (Float.isFinite(scale) && scale > 0) pose.scale(scale, scale, scale);
            renderer.render(mob, yaw, partialTick, pose, buffers, light);
            return true;
        } finally {
            pose.popPose();
        }
    }

    private static final class Preview {
        final EntitySample sample;
        LivingEntity mob;

        Preview(Player player, EntitySample sample) {
            this.sample = sample;
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(sample.type()).orElse(null);
            if (type == null) return;
            try {
                if (type.create(player.level()) instanceof LivingEntity living && !(living instanceof Player)) {
                    if (living instanceof Sheep sheep) sample.color().ifPresent(sheep::setColor);
                    mob = living;
                }
            } catch (RuntimeException exception) {
                com.mojang.logging.LogUtils.getLogger().warn("Cannot create clone preview for {}", sample.type(), exception);
            }
        }
    }
}
