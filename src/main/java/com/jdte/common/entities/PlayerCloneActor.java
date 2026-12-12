package com.jdte.common.entities;

import com.jdte.common.manager.PlayerCloneManager;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

import static com.jdte.common.player.PlayerCloneRecording.*;

/** Executes world interactions for a parked body. The visible entity remains the clone shell. */
public final class PlayerCloneActor extends FakePlayer {
    private final ServerPlayer owner;
    private ItemStack pickupModule = ItemStack.EMPTY;
    private BlockPos harvestPosition;
    private BlockHitResult mining;
    private float miningProgress;
    private int useDelay;
    private boolean ridingShell;
    private boolean laboring;
    private boolean forwardingDamage;
    private final EmbeddedChannel network;

    public PlayerCloneActor(ServerPlayer owner, ServerLevel level) {
        this(owner, level, com.jdte.common.player.PlayerCloneData.current(owner).id());
    }

    public PlayerCloneActor(ServerPlayer owner, ServerLevel level, UUID cloneId) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(("jdte:clone:" + owner.getUUID() + ":" + cloneId)
                .getBytes(StandardCharsets.UTF_8)), "JDTEClone"));
        this.owner = owner;
        // Mods can query negotiated channels from tick hooks. Give each actor an empty local channel.
        Connection local = new Connection(PacketFlow.SERVERBOUND);
        network = new EmbeddedChannel(local);
        connection = new ServerGamePacketListenerImpl(server, local, this,
                CommonListenerCookie.createInitial(getGameProfile(), false)) {
            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}

            @Override
            public void teleport(double x, double y, double z, float yaw, float pitch, Set<RelativeMovement> relative) {}

            @Override
            public boolean isAcceptingMessages() {
                return false;
            }
        };
    }

    public void setPickupModule(ItemStack module) { pickupModule = module; }

    public ItemStack pickupModule() { return pickupModule; }

    @Nullable
    public BlockPos harvestPosition() { return harvestPosition; }

    public boolean harvest(BlockPos pos) {
        harvestPosition = pos;
        try {
            return gameMode.destroyBlock(pos);
        } finally {
            harvestPosition = null;
        }
    }

    public boolean areaLoaded() {
        return areaLoaded(serverLevel(), blockPosition());
    }

    public static boolean areaLoaded(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.hasChunksAt(pos.offset(-6, -1, -6), pos.offset(6, 2, 6));
    }

    public void initializeHealth(float health) {
        refreshHealthLimit();
        setHealth(Math.min(health, PlayerCloneManager.cloneMaxHealth(owner)));
    }

    private void refreshHealthLimit() {
        var maxHealth = getAttribute(Attributes.MAX_HEALTH);
        double limit = Math.max(1, PlayerCloneManager.cloneMaxHealth(owner));
        if (maxHealth.getBaseValue() != limit) {
            maxHealth.setBaseValue(limit);
        }
        double cap = PlayerCloneManager.cloneMaxHealth(owner);
        if (getHealth() > cap) {
            setHealth((float) cap);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (isRemoved() || forwardingDamage || PlayerCloneManager.blocksCloneDamage(owner, source)) {
            return true;
        }
        boolean immune = isInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.isCreativePlayer()
                || source.is(DamageTypeTags.IS_FIRE) && (fireImmune() || !rule(GameRules.RULE_FIRE_DAMAGE))
                || source.is(DamageTypeTags.IS_FALL) && !rule(GameRules.RULE_FALL_DAMAGE)
                || source.is(DamageTypeTags.IS_DROWNING) && !rule(GameRules.RULE_DROWNING_DAMAGE)
                || source.is(DamageTypeTags.IS_FREEZING) && !rule(GameRules.RULE_FREEZE_DAMAGE);
        return CommonHooks.isEntityInvulnerableTo(this, source, immune)
                || EnchantmentHelper.isImmuneToDamage(serverLevel(), this, source);
    }

    private boolean rule(GameRules.Key<GameRules.BooleanValue> rule) {
        return level().getGameRules().getBoolean(rule);
    }

    public boolean canBeHurtBy(Player attacker) {
        return PlayerCloneManager.canAttackClone(owner, attacker);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!Float.isFinite(amount) || amount <= 0) {
            return false;
        }
        float healthBefore = getHealth();
        boolean hurt = super.hurt(source, amount);
        float healthLost = healthBefore - getHealth();
        if (healthLost > 0) {
            forwardingDamage = true;
            try {
                PlayerCloneManager.shareCloneDamage(owner, source, healthLost);
            } finally {
                forwardingDamage = false;
            }
        }
        return hurt;
    }

    @Override
    public boolean canTrample(net.minecraft.world.level.block.state.BlockState state, BlockPos pos, float fallDistance) {
        return !laboring && super.canTrample(state, pos, fallDistance);
    }

    public void act(int input, PlayerCloneEntity shell) {
        act(input, shell, false);
    }

    public void act(int input, PlayerCloneEntity shell, boolean autonomous) {
        laboring = autonomous;
        refreshHealthLimit();
        if (invulnerableTime > 0) {
            invulnerableTime--;
        }
        ridingShell = shell.isPassenger();
        if (ridingShell) {
            setPos(shell.position());
        }
        setOldPosAndRot();
        tickCount++;
        if (EventHooks.fireEntityTickPre(this).isCanceled()) {
            return;
        }
        boolean sneaking = has(input, SNEAK);
        setShiftKeyDown(sneaking);
        setSprinting(!sneaking && has(input, SPRINT));
        updatePlayerPose();
        float speed = (float) (sneaking ? getAttributeValue(Attributes.SNEAKING_SPEED) : 1.0);
        xxa = axis(input, LEFT, RIGHT) * speed;
        zza = axis(input, FORWARD, BACK) * speed;
        setJumping(!ridingShell && has(input, JUMP));
        setSpeed((float) getAttributeValue(Attributes.MOVEMENT_SPEED));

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
        if (isUsingItem() && !use) {
            releaseUsingItem();
        }
        gameMode.tick();
        // This body has no persistent XP pool. Leave XP orbs for real players.
        takeXpDelay = Math.max(2, takeXpDelay);
        doTick();
        if (isRemoved() || !isAlive()) {
            return;
        }
        boolean used = use && !isUsingItem() && (useDelay == 0 || has(input, USE_ONCE)) && use(shell);
        if (!used && !isUsingItem() && has(input, ATTACK | ATTACK_ONCE)) {
            attack(shell, has(input, ATTACK_ONCE));
        } else {
            stopMining();
        }

        EventHooks.fireEntityTickPost(this);
    }

    @Override
    public void travel(Vec3 input) {
        if (!ridingShell) {
            super.travel(input);
        }
    }

    @Override
    public @Nullable Entity changeDimension(DimensionTransition transition) {
        // Only the shell is in the world. Vanilla player transfers would register the actor too.
        return null;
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

    public void dispose() {
        try {
            discard();
        } finally {
            network.finishAndReleaseAll();
        }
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
