package com.jdte.client.jei;

import com.jdte.JDTE;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

public final class JeiIdHelper {
    private JeiIdHelper() {}

    // EMI skips both JEI plugins and category IDs from mods with an EMI entrypoint.
    // In combined installations JDTE's EMI plugin only registers screen exclusions.
    public static ResourceLocation displayId(String path) {
        var mods = ModList.get();
        String namespace = mods != null && mods.isLoaded("emi") ? "jdte_jei" : JDTE.MODID;
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
