package com.jdte.client.renderers;

import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.jetbrains.annotations.Nullable;

public final class MineralGrowthColors {
    private MineralGrowthColors() {
    }

    public static void registerBlocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> color(
                        level != null && pos != null && level.getBlockEntity(pos) instanceof MineralGrowthBE growth
                                ? growth.source() : null, tint),
                JDTEBlocks.MINERAL_MOTHER_ROCK.get(), JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get());
    }

    public static void registerItems(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> color(stack.get(JDTEDataComponents.MINERAL_SOURCE.get()), tint),
                JDTEBlocks.MINERAL_MOTHER_ROCK.get());
    }

    private static int color(@Nullable ResourceLocation source, int tint) {
        if (tint < 0 || tint > 1) {
            return -1;
        }
        if (source == null || !source.getNamespace().equals("minecraft")) {
            return tint == 0 ? 0x818588 : 0xA5AEB0;
        }
        if (tint == 0) {
            return source.getPath().startsWith("deepslate_") ? 0x626575 : 0xAAAAA4;
        }
        return switch (source.getPath()) {
            case "copper_ore", "deepslate_copper_ore" -> 0xE2824F;
            case "coal_ore", "deepslate_coal_ore" -> 0x656371;
            case "iron_ore", "deepslate_iron_ore" -> 0xE2B393;
            default -> 0xA5AEB0;
        };
    }
}
