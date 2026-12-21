package com.jdte.common.entities;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.manager.PlayerCloneManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** Visible representation of the inactive body. Its items are render data only. */
public final class PlayerCloneEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> FORM = SynchedEntityData.defineId(
            PlayerCloneEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(
            PlayerCloneEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> LEFT_HANDED = SynchedEntityData.defineId(
            PlayerCloneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MODEL_PARTS = SynchedEntityData.defineId(
            PlayerCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIMATION = SynchedEntityData.defineId(
            PlayerCloneEntity.class, EntityDataSerializers.INT);
    private static final Map<EquipmentSlot, EntityDataAccessor<ItemStack>> EQUIPMENT = new EnumMap<>(EquipmentSlot.class);

    static {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            EQUIPMENT.put(slot, SynchedEntityData.defineId(PlayerCloneEntity.class, EntityDataSerializers.ITEM_STACK));
        }
    }

    public PlayerCloneEntity(EntityType<? extends PlayerCloneEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void initialize(Player owner, Function<EquipmentSlot, ItemStack> equipment) {
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(LEFT_HANDED, owner.getMainArm() == HumanoidArm.LEFT);
        int modelParts = 0;
        for (PlayerModelPart part : PlayerModelPart.values()) {
            if (owner.isModelPartShown(part)) {
                modelParts |= part.getMask();
            }
        }
        entityData.set(MODEL_PARTS, modelParts);
        updateEquipment(equipment);
    }

    public void updateEquipment(Function<EquipmentSlot, ItemStack> equipment) {
        EQUIPMENT.forEach((slot, accessor) -> {
            ItemStack next = equipment.apply(slot);
            if (!ItemStack.matches(entityData.get(accessor), next)) {
                entityData.set(accessor, next.copy());
            }
        });
    }

    public void updateAutomationPose(boolean sneaking, boolean sprinting, boolean swinging, float movement) {
        int state = (sneaking ? 1 : 0) | (sprinting ? 2 : 0) | (swinging ? 4 : 0);
        entityData.set(ANIMATION, state | (Math.min(255, (int) (movement * 256)) << 3));
    }

    public int animation() {
        return entityData.get(ANIMATION);
    }

    public void setAppearance(EntitySample sample) {
        var stack = ItemStack.EMPTY;
        if (sample != null) {
            stack = new ItemStack(JDTEItems.PLAYER_CLONE_MODULE.get());
            stack.set(JDTEDataComponents.ENTITY_SAMPLE.get(), sample);
        }
        entityData.set(FORM, stack);
    }

    public EntitySample appearance() {
        return entityData.get(FORM).get(JDTEDataComponents.ENTITY_SAMPLE.get());
    }

    public static ItemStack equipmentFrom(Inventory inventory, EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> inventory.getSelected();
            case OFFHAND -> inventory.offhand.getFirst();
            case FEET, LEGS, CHEST, HEAD -> inventory.getArmor(slot.getIndex());
            default -> ItemStack.EMPTY;
        };
    }

    private UUID cloneId;

    public void bind(UUID id) { cloneId = id; }
    public UUID cloneId() { return cloneId; }

    public UUID skinOwner() {
        return entityData.get(OWNER).orElse(getUUID());
    }

    public HumanoidArm mainArm() {
        return entityData.get(LEFT_HANDED) ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
    }

    public boolean isModelPartShown(PlayerModelPart part) {
        return (entityData.get(MODEL_PARTS) & part.getMask()) != 0;
    }

    public ItemStack equippedItem(EquipmentSlot slot) {
        EntityDataAccessor<ItemStack> accessor = EQUIPMENT.get(slot);
        return accessor == null ? ItemStack.EMPTY : entityData.get(accessor);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(skinOwner());
        return owner != null && PlayerCloneManager.hurtClone(owner, this, source, amount);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!skinOwner().equals(player.getUUID())) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer owner) {
            var roster = owner.getData(com.jdte.setup.JDTEAttachments.PLAYER_CLONE);
            var target = PlayerCloneManager.resolve(owner, this);
            if (target == null) return InteractionResult.PASS;
            if (target != roster.selected()) {
                for (int i = 0; i < roster.size(); i++) {
                    if (roster.at(i) == target && !PlayerCloneManager.select(owner, i)) return InteractionResult.FAIL;
                }
            }
            if (owner.isShiftKeyDown()) {
                PlayerCloneManager.store(owner);
            } else {
                PlayerCloneContainer.open(owner);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, Optional.empty()).define(LEFT_HANDED, false).define(MODEL_PARTS, 0).define(ANIMATION, 0);
        builder.define(FORM, ItemStack.EMPTY);
        EQUIPMENT.values().forEach(accessor -> builder.define(accessor, ItemStack.EMPTY));
    }

    @Override
    public void tick() {
        if (tickCount % 20 == 0 && level() instanceof ServerLevel level) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(skinOwner());
            if (owner != null) {
                PlayerCloneAutomationManager.prepareIdle(owner, this);
            }
        }
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
