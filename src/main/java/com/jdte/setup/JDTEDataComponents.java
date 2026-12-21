package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.items.CloneLaborModuleItem.Area;
import com.jdte.common.items.CraftingPatternData;
import com.jdte.common.items.EntitySample;
import com.jdte.common.minerals.MineralSurveyData;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class JDTEDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, JDTE.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BRUSH_LIGHT =
            DATA_COMPONENTS.register("brush_light", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, 15)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BRUSH_MODE =
            DATA_COMPONENTS.register("brush_mode", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, 2)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> GOO_TERMINAL_TARGET =
            DATA_COMPONENTS.register("goo_terminal_target", () -> DataComponentType.<net.minecraft.core.GlobalPos>builder()
                    .persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.core.GlobalPos>> COATING_START =
            DATA_COMPONENTS.register("coating_start", () -> DataComponentType.<net.minecraft.core.GlobalPos>builder()
                    .persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Area>> LABOR_AREA =
            DATA_COMPONENTS.register("labor_area", () -> DataComponentType.<Area>builder().persistent(Area.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Area.CODEC)).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> MINERAL_SOURCE =
            DATA_COMPONENTS.register("mineral_source", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EntitySample>> ENTITY_SAMPLE =
            DATA_COMPONENTS.register("entity_sample", () -> DataComponentType.<EntitySample>builder()
                    .persistent(EntitySample.CODEC).networkSynchronized(EntitySample.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<ResourceLocation>>> SURFACE_PALETTE =
            DATA_COMPONENTS.register("surface_palette", () -> DataComponentType.<List<ResourceLocation>>builder()
                    .persistent(ResourceLocation.CODEC.listOf(0, 12))
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list(12))).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> BIOME_SAMPLE =
            DATA_COMPONENTS.register("biome_sample", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> BUILDING_SAMPLE =
            DATA_COMPONENTS.register("building_sample", () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CraftingPatternData>> CRAFTING_PATTERN =
            DATA_COMPONENTS.register("crafting_pattern", () -> DataComponentType.<CraftingPatternData>builder()
                    .persistent(CraftingPatternData.CODEC).networkSynchronized(CraftingPatternData.STREAM_CODEC).build());

    // The component is shared across tiers. Binding and reads enforce the individual card's limit.
    private static final Codec<List<CraftingPatternData>> PATTERN_LIST = CraftingPatternData.CODEC.listOf();
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<CraftingPatternData>>> ESSENCE_CONVERSION_PATTERNS =
            DATA_COMPONENTS.register("essence_conversion_patterns", () -> DataComponentType.<List<CraftingPatternData>>builder()
                    .persistent(PATTERN_LIST)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(PATTERN_LIST))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> AE_EXTRACTION_ENABLED =
            DATA_COMPONENTS.register("ae_extraction_enabled", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MineralSurveyData>> MINERAL_SURVEY =
            DATA_COMPONENTS.register("mineral_survey", () -> DataComponentType.<MineralSurveyData>builder()
                    .persistent(MineralSurveyData.CODEC)
                    .networkSynchronized(MineralSurveyData.STREAM_CODEC)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TIME_MULTITOOL_SPEED_MODE =
            DATA_COMPONENTS.register("time_multitool_speed_mode", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ULTIMATE_TIME_WAND_MODE =
            DATA_COMPONENTS.register("ultimate_time_wand_mode", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> ULTIMATE_TIME_WAND_PENDING_FLUID =
            DATA_COMPONENTS.register("ultimate_time_wand_pending_fluid", () -> DataComponentType.<Double>builder()
                    .persistent(Codec.DOUBLE)
                    .networkSynchronized(ByteBufCodecs.DOUBLE)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ULTIMATE_TIME_WAND_ENTITY_ACCELERATION =
            DATA_COMPONENTS.register("ultimate_time_wand_entity_acceleration", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .cacheEncoding()
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ULTIMATE_TIME_WAND_ULTIMATE_OVERCLOCK =
            DATA_COMPONENTS.register("ultimate_time_wand_ultimate_overclock", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .cacheEncoding()
                    .build());

    /** 顶级传送枪手动坐标槽位标记（与收藏列表索引对齐；true = 使用手动坐标计费规则）。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Boolean>>> ULTIMATE_PORTAL_GUN_MANUAL_SLOTS =
            DATA_COMPONENTS.register("ultimate_portal_gun_manual_slots",
                    () -> DataComponentType.<List<Boolean>>builder()
                            .persistent(Codec.list(Codec.BOOL))
                            .networkSynchronized(ByteBufCodecs.BOOL.apply(ByteBufCodecs.collection(ArrayList::new)))
                            .cacheEncoding()
                            .build());

    /** 升级存储器存储内容组件。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> UPGRADE_STORAGE_CONTENTS =
            DATA_COMPONENTS.register("upgrade_storage_contents",
                    () -> DataComponentType.<ItemContainerContents>builder()
                            .persistent(ItemContainerContents.CODEC)
                            .networkSynchronized(ItemContainerContents.STREAM_CODEC)
                            .cacheEncoding()
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GOO_TIME =
            DATA_COMPONENTS.register("goo_time", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(1, 12000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GOO_LIFE =
            DATA_COMPONENTS.register("goo_life", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, Integer.MAX_VALUE)).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private JDTEDataComponents() {
    }
}
