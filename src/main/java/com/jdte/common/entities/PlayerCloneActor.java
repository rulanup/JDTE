package com.jdte.common.entities;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static com.jdte.common.player.PlayerCloneRecording.*;

/** Executes world interactions for a parked body. The visible entity remains the clone shell. */
public final class PlayerCloneActor extends FakePlayer {
    private final ServerPlayer owner;
    private BlockHitResult mining;
    private float miningProgress;
    private int useDelay;

    public PlayerCloneActor(ServerPlayer owner, ServerLevel level) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(("jdte:clone:" + owner.getUUID())
                .getBytes(StandardCharsets.UTF_8)), "JDTEClone"));
        this.owner = owner;
    }

    public boolean areaLoaded() {
        BlockPos pos = blockPosition();
        return level().isInWorldBounds(pos) && level().getWorldBorder().isWithinBounds(pos)
                && level().hasChunksAt(pos.offset(-6, -1, -6), pos.offset(6, 2, 6));
    }

    public void act(int input, PlayerCloneEntity shell) {
        ++tickCount;
        ++attackStrengthTicker;
        updateSwingTime();
        gameMode.tick();
        boolean sneaking = has(input, SNEAK);
        setShiftKeyDown(sneaking);
        setSprinting(!sneaking && has(input, SPRINT));
        updatePlayerPose();
        if (shell.isPassenger()) {
            setPos(shell.position());
        } else {
            if (has(input, JUMP)) {
                if (onGround()) {
                    jumpFromGround();
                } else if (isInWater()) {
                    setDeltaMovement(getDeltaMovement().add(0, 0.04, 0));
                }
            }
            double speed = sneaking ? getAttributeValue(Attributes.SNEAKING_SPEED) : 1.0;
            setSpeed((float) getAttributeValue(Attributes.MOVEMENT_SPEED));
            travel(new Vec3(axis(input, LEFT, RIGHT) * speed * 0.98, 0,
                    axis(input, FORWARD, BACK) * speed * 0.98));
        }

        if (has(input, SWAP)) {
            var swap = net.neoforged.neoforge.common.CommonHooks.onLivingSwapHandItems(this);
            if (!swap.isCanceled()) {
                setItemInHand(InteractionHand.MAIN_HAND, swap.getItemSwappedToMainHand());
                setItemInHand(InteractionHand.OFF_HAND, swap.getItemSwappedToOffHand());
                stopUsingItem();
            }
        }
        if (has(input, DROP_STACK) || has(input, DROP)) {
            drop(has(input, DROP_STACK));
        }
        boolean use = has(input, USE | USE_ONCE);
        if (useDelay > 0) {
            --useDelay;
        }
        if (isUsingItem()) {
            if (!use) {
                releaseUsingItem();
            } else {
                ItemStack held = getItemInHand(getUsedItemHand());
                if (held.isEmpty() || !net.neoforged.neoforge.common.CommonHooks.canContinueUsing(getUseItem(), held)) {
                    stopUsingItem();
                } else {
                    updateUsingItem(held);
                }
            }
        }
        boolean used = use && !isUsingItem() && (useDelay == 0 || has(input, USE_ONCE)) && use(shell);
        if (!used && !isUsingItem() && has(input, ATTACK | ATTACK_ONCE)) {
            attack(shell, has(input, ATTACK_ONCE));
        } else {
            stopMining();
        }

        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(0.5, 0.1, 0.5))) {
            item.playerTouch(this);
        }
    }

    private boolean use(PlayerCloneEntity shell) {
        useDelay = 4;
        HitResult hit = target(shell);
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = getItemInHand(hand);
            InteractionResult result = InteractionResult.PASS;
            if (hit instanceof EntityHitResult entityHit) {
                result = interactOn(entityHit.getEntity(), hand);
            } else if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                if (!mayInteract(level(), blockHit.getBlockPos())) {
                    return false;
                }
                result = gameMode.useItemOn(this, level(), stack, hand, blockHit);
            }
            if (result == InteractionResult.FAIL) {
                return false;
            }
            if (!result.consumesAction() && !stack.isEmpty()) {
                result = gameMode.useItem(this, level(), stack, hand);
            }
            if (result.consumesAction()) {
                swing(hand);
                return true;
            }
        }
        return false;
    }

    private void attack(PlayerCloneEntity shell, boolean pulse) {
        HitResult hit = target(shell);
        if (hit instanceof EntityHitResult entityHit) {
            stopMining();
            if (pulse || getAttackStrengthScale(0.5F) >= 1.0F) {
                attack(entityHit.getEntity());
                swing(InteractionHand.MAIN_HAND);
            }
        } else if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && mayInteract(level(), blockHit.getBlockPos())) {
            BlockPos pos = blockHit.getBlockPos();
            if (mining == null || !mining.getBlockPos().equals(pos) || pulse) {
                stopMining();
                mining = blockHit;
                mine(Action.START_DESTROY_BLOCK);
            }
            miningProgress += level().getBlockState(pos).getDestroyProgress(this, level(), pos);
            if (miningProgress >= 1.0F && !level().getBlockState(pos).isAir()) {
                mine(Action.STOP_DESTROY_BLOCK);
                mining = null;
                miningProgress = 0;
            }
            swing(InteractionHand.MAIN_HAND);
        } else {
            stopMining();
            if (pulse) {
                swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private void mine(Action action) {
        gameMode.handleBlockBreakAction(mining.getBlockPos(), action, mining.getDirection(), level().getMaxBuildHeight(), 0);
    }

    private void stopMining() {
        if (mining != null) {
            if (level().hasChunkAt(mining.getBlockPos())) {
                mine(Action.ABORT_DESTROY_BLOCK);
            }
            mining = null;
            miningProgress = 0;
        }
    }

    private HitResult target(PlayerCloneEntity shell) {
        Vec3 eye = getEyePosition();
        Vec3 look = getLookAngle();
        double range = Math.min(5.0, blockInteractionRange());
        BlockHitResult block = level().clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        double entityRange = Math.min(range, Math.min(entityInteractionRange(), eye.distanceTo(block.getLocation())));
        Vec3 entityEnd = eye.add(look.scale(entityRange));
        var entity = ProjectileUtil.getEntityHitResult(this, eye, entityEnd,
                getBoundingBox().expandTowards(look.scale(entityRange)).inflate(1),
                target -> target != shell && target.isPickable() && !(target instanceof PlayerCloneEntity),
                entityRange * entityRange);
        return entity != null ? entity : block;
    }

    public void mount(PlayerCloneEntity shell, boolean any) {
        HitResult target = target(shell);
        if (target instanceof EntityHitResult hit && (any || hit.getEntity() instanceof net.minecraft.world.entity.vehicle.VehicleEntity
                || hit.getEntity() instanceof net.minecraft.world.entity.animal.horse.AbstractHorse
                || hit.getEntity() instanceof net.minecraft.world.entity.animal.Pig
                || hit.getEntity() instanceof net.minecraft.world.entity.monster.Strider)) {
            shell.startRiding(hit.getEntity());
        }
    }

    public void finish() {
        stopMining();
        stopUsingItem();
    }

    @Override
    public boolean mayInteract(Level level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(owner, pos) && super.mayInteract(level, pos);
    }

    private static boolean has(int input, int flags) {
        return (input & flags) != 0;
    }

    private static int axis(int input, int positive, int negative) {
        return (has(input, positive) ? 1 : 0) - (has(input, negative) ? 1 : 0);
    }
}
