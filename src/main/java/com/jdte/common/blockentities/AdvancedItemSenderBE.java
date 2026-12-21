package com.jdte.common.blockentities;

import com.jdte.setup.JDTEBlockEntities;
import com.jdte.setup.JDTEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class AdvancedItemSenderBE extends PoweredItemSenderBE {
    public static final int BASE_ENERGY_CAPACITY = 50000;
    public static final int BASE_ENERGY_COST = 500;

    public AdvancedItemSenderBE(BlockPos pos, BlockState state) {
        super(JDTEBlockEntities.ADVANCED_ITEM_SENDER.get(), pos, state,
                JDTEConfig.COMMON.advancedItemSenderEnergyCapacity::get,
                JDTEConfig.COMMON.advancedItemSenderEnergyCost::get);
    }
}
