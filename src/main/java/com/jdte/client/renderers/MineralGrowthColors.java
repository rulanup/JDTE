package com.jdte.client.renderers;

import net.neoforged.neoforge.client.model.data.ModelData;
import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public final class MineralGrowthColors {
    private static final Map<TextureAtlasSprite, Integer> SPRITE_COLORS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final int DEFAULT_CRYSTAL = 0xA5AEB0;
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
        if (source == null) {
            return tint == 0 ? 0x818588 : DEFAULT_CRYSTAL;
        }
        if (tint == 0) {
            return source.getPath().startsWith("deepslate_") ? 0x626575 : 0xAAAAA4;
        }
        return source.getNamespace().equals("minecraft") ? switch (source.getPath()) {
            case "copper_ore", "deepslate_copper_ore" -> 0xE2824F;
            case "coal_ore", "deepslate_coal_ore" -> 0x656371;
            case "iron_ore", "deepslate_iron_ore" -> 0xE2B393;
            case "gold_ore", "deepslate_gold_ore", "nether_gold_ore" -> 0xF6C249;
            case "redstone_ore", "deepslate_redstone_ore" -> 0xEA303B;
            case "lapis_ore", "deepslate_lapis_ore" -> 0x426ED5;
            case "diamond_ore", "deepslate_diamond_ore" -> 0x69E7D7;
            case "emerald_ore", "deepslate_emerald_ore" -> 0x40DA73;
            case "nether_quartz_ore" -> 0xE9D5C5;
            case "ancient_debris" -> 0x9D7566;
            default -> sampleOreColor(source);
        } : sampleOreColor(source);
    }

    private static int sampleOreColor(ResourceLocation source) {
        var block = BuiltInRegistries.BLOCK.getOptional(source).orElse(null);
        if (block == null) {
            return DEFAULT_CRYSTAL;
        }
        var sprite = Minecraft.getInstance().getBlockRenderer().getBlockModel(block.defaultBlockState()).getParticleIcon(ModelData.EMPTY);
        return SPRITE_COLORS.computeIfAbsent(sprite, MineralGrowthColors::averageOreColor);
    }

    private static int averageOreColor(TextureAtlasSprite sprite) {
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        long reds = 0;
        long greens = 0;
        long blues = 0;
        long total = 0;
        for (int y = 0; y < height; y += Math.max(1, height / 32)) {
            for (int x = 0; x < width; x += Math.max(1, width / 32)) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                if ((pixel >>> 24) < 128) {
                    continue;
                }
                int red = pixel & 255;
                int green = pixel >>> 8 & 255;
                int blue = pixel >>> 16 & 255;
                int brightness = Math.max(red, Math.max(green, blue));
                int saturation = brightness - Math.min(red, Math.min(green, blue));
                int weight = Math.max(1, saturation - 18) * brightness;
                reds += (long) red * weight;
                greens += (long) green * weight;
                blues += (long) blue * weight;
                total += weight;
            }
        }
        if (total == 0) {
            return DEFAULT_CRYSTAL;
        }
        return (int) (reds / total) << 16 | (int) (greens / total) << 8 | (int) (blues / total);
    }
}
