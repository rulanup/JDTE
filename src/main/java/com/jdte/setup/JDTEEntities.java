package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.entities.TimeAcceleratorEffectEntity;
import com.jdte.common.entities.UltimateTimeWandEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class JDTEEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, JDTE.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TimeAcceleratorEffectEntity>> TIME_ACCELERATOR_EFFECT = ENTITIES.register(
            "time_accelerator_effect", () -> EntityType.Builder.<TimeAcceleratorEffectEntity>of(TimeAcceleratorEffectEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .noSave()
                    .build("time_accelerator_effect"));

    public static final DeferredHolder<EntityType<?>, EntityType<UltimateTimeWandEntity>> ULTIMATE_TIME_WAND = ENTITIES.register(
            "ultimate_time_wand", () -> EntityType.Builder.<UltimateTimeWandEntity>of(UltimateTimeWandEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("ultimate_time_wand"));
    public static final DeferredHolder<EntityType<?>, EntityType<PlayerCloneEntity>> PLAYER_CLONE = ENTITIES.register(
            "player_clone", () -> EntityType.Builder.of(PlayerCloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(8)
                    .noSave()
                    .build("player_clone"));
}
