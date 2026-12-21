package com.jdte.common.blockentities;

import com.jdte.JDTE;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

@EventBusSubscriber(modid = JDTE.MODID)
public final class GooFilterEvents {
    static volatile int generation;

    @SubscribeEvent public static void tagsUpdated(TagsUpdatedEvent event) {
        generation++;
    }
}
