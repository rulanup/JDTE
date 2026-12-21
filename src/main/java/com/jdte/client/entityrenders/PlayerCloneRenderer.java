package com.jdte.client.entityrenders;

import com.jdte.common.entities.PlayerCloneEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

public final class PlayerCloneRenderer extends EntityRenderer<PlayerCloneEntity> {
    private final Map<PlayerCloneEntity, PreviewPlayer> previews = new WeakHashMap<>();

    public PlayerCloneRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public boolean shouldRender(PlayerCloneEntity clone, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        // A parked body can overlap the active player when they deploy at their feet or swap in place.
        return !clone.getBoundingBox().inflate(0.1).contains(cameraX, cameraY, cameraZ)
                && super.shouldRender(clone, frustum, cameraX, cameraY, cameraZ);
    }

    @Override
    public void render(PlayerCloneEntity clone, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        PreviewPlayer preview = previews.get(clone);
        if (preview == null || !preview.getUUID().equals(clone.skinOwner())) {
            preview = new PreviewPlayer(clone);
            previews.put(clone, preview);
        }
        preview.setPos(clone.position());
        preview.setYRot(yaw);
        preview.setXRot(clone.getXRot());
        preview.xRotO = preview.getXRot();
        preview.yBodyRot = preview.yBodyRotO = yaw;
        preview.yHeadRot = preview.yHeadRotO = yaw;
        preview.tickCount = clone.tickCount;
        int animation = clone.animation();
        preview.setShiftKeyDown((animation & 1) != 0);
        preview.setPose(clone.isPassenger() ? Pose.SITTING : (animation & 1) != 0 ? Pose.CROUCHING : Pose.STANDING);
        preview.setSprinting((animation & 2) != 0);
        preview.animate(clone.tickCount, (animation & 4) != 0, animation >> 3);
        if (CloneAppearanceEvents.render(preview, clone.appearance(), yaw, partialTick, poseStack, buffers, packedLight)) return;
        entityRenderDispatcher.getRenderer(preview).render(preview, yaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerCloneEntity clone) {
        PreviewPlayer preview = previews.get(clone);
        return preview == null ? DefaultPlayerSkin.get(clone.skinOwner()).texture() : preview.getSkin().texture();
    }

    private static final class PreviewPlayer extends RemotePlayer {
        private final WeakReference<PlayerCloneEntity> clone;
        private int lastAnimationTick = -1;
        private int swingStart = -1;

        private PreviewPlayer(PlayerCloneEntity clone) {
            super((ClientLevel) clone.level(), new GameProfile(clone.skinOwner(), "JDTE Clone"));
            this.clone = new WeakReference<>(clone);
            setMainArm(clone.mainArm());
        }

        private void animate(int tick, boolean swing, int movement) {
            if (tick != lastAnimationTick) {
                walkAnimation.update(Math.min(1, movement / 40F), 0.35F);
                if (swing && (swingStart < 0 || tick - swingStart >= 6)) {
                    swingStart = tick;
                } else if (!swing) {
                    swingStart = -1;
                }
                oAttackAnim = attackAnim;
                attackAnim = swingStart < 0 ? 0.0F : (tick - swingStart) / 6.0F;
                lastAnimationTick = tick;
            }
        }

        @Override
        public ItemStack getItemBySlot(EquipmentSlot slot) {
            PlayerCloneEntity owner = clone == null ? null : clone.get();
            return owner == null ? ItemStack.EMPTY : owner.equippedItem(slot);
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            PlayerCloneEntity owner = clone == null ? null : clone.get();
            return owner != null && owner.isModelPartShown(part);
        }

        @Override
        public Component getDisplayName() {
            PlayerCloneEntity owner = clone == null ? null : clone.get();
            return owner == null ? super.getDisplayName() : owner.getDisplayName();
        }
    }
}
