package com.jdte.client.renderers;

import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blocks.BioPodBlock;
import com.jdte.common.items.EntitySample;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.jetbrains.annotations.Nullable;

public final class BioGrowthColors {
    private static final ResourceLocation SHEEP = ResourceLocation.withDefaultNamespace("sheep");
    private static final ResourceLocation CHICKEN = ResourceLocation.withDefaultNamespace("chicken");

    private BioGrowthColors() {
    }

    public static void registerBlocks(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> tint == 0 && level != null && pos != null
                        && level.getBlockEntity(pos) instanceof BioMotherRockBE mother ? color(mother.sample()) : -1,
                JDTEBlocks.BIO_MOTHER_ROCK.get());
        event.register((state, level, pos, tint) -> tint == 0 && level != null && pos != null
                        && level.getBlockEntity(pos.relative(state.getValue(BioPodBlock.FACING).getOpposite()))
                        instanceof BioMotherRockBE mother ? color(mother.sample()) : -1,
                JDTEBlocks.BIO_POD.get());
    }

    public static void registerItems(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? color(stack.get(JDTEDataComponents.ENTITY_SAMPLE.get())) : -1,
                JDTEBlocks.BIO_MOTHER_ROCK.get());
    }

    private static int color(@Nullable EntitySample sample) {
        if (sample != null && sample.type().equals(SHEEP)) {
            return sample.color().orElse(DyeColor.WHITE).getTextureDiffuseColor();
        }
        return sample != null && sample.type().equals(CHICKEN) ? 0xF0DCA7 : 0xA5CE86;
    }
}
