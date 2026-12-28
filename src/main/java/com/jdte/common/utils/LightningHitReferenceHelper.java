package com.jdte.common.utils;

import com.jdte.common.blockentities.ChargedLightningRodBE;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;

import java.util.Set;

public final class LightningHitReferenceHelper {
    private LightningHitReferenceHelper() {}

    public static void clearMachineLightningReferences(LightningBolt lightning, Set<Entity> hitEntities) {
        if (lightning.getPersistentData().contains(ChargedLightningRodBE.MACHINE_POSITION_TAG)) {
            hitEntities.removeIf(LightningBolt.class::isInstance);
        }
    }
}
