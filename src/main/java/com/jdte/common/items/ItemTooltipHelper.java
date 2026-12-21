package com.jdte.common.items;

import com.direwolf20.justdirethings.util.TooltipHelpers;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

public final class ItemTooltipHelper {
    private ItemTooltipHelper() {}

    /** Check before resolving recipes or building lists. A JDT superclass may already show the hint. */
    public static boolean details(ItemStack stack, List<Component> lines) {
        if (FMLEnvironment.dist == Dist.CLIENT && Client.shiftDown()) return true;
        for (var line : lines) {
            if (line.getContents() instanceof TranslatableContents text
                    && text.getKey().equals("justdirethings.shiftmoreinfo")) return false;
        }
        TooltipHelpers.appendShiftForInfo(stack, lines);
        return false;
    }

    private static final class Client {
        static boolean shiftDown() {
            return net.minecraft.client.Minecraft.getInstance() != null
                    && net.minecraft.client.gui.screens.Screen.hasShiftDown();
        }
    }
}
