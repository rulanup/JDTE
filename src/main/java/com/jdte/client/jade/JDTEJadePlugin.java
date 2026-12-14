package com.jdte.client.jade;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import com.jdte.JDTE;
import com.jdte.common.blockentities.BioCrusherBE;
import com.jdte.common.blockentities.AdvancedEnergyTransmitterBE;
import com.jdte.common.blockentities.GreenhouseBE;
import com.jdte.common.blockentities.LargeGreenhouseBE;
import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blockentities.SampledStairsBE;
import com.jdte.common.blocks.BioPodBlock;
import com.jdte.common.blocks.MineralCrystalClusterBlock;
import com.jdte.common.blocks.SampledStairsBlock;
import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.common.blockentities.PatternGooBE;
import com.jdte.common.blockentities.TerrainGooBE;
import com.jdte.common.blockentities.MineralExtractorBE;
import com.jdte.common.blockentities.SolarPanelBE;
import com.jdte.common.blocks.AdvancedEnergyTransmitterBlock;
import com.jdte.common.blocks.GreenhouseBlock;
import com.jdte.common.blocks.LargeGreenhouseBlock;
import com.jdte.common.blocks.LargeGreenhousePartBlock;
import com.jdte.common.blocks.LargeMineralExtractorBlock;
import com.jdte.common.blocks.LargeMineralExtractorPartBlock;
import com.jdte.common.blocks.BioMotherRockBlock;
import com.jdte.common.blocks.MineralMotherRockBlock;
import com.jdte.common.blocks.PatternGooBlock;
import com.jdte.common.blocks.TerrainGooBlock;
import com.jdte.common.blocks.MineralExtractorBlock;
import com.jdte.common.blocks.SolarPanelBlock;
import com.jdte.common.integrations.ae2.AdvancedEnergyTransmitterEnergySource;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.items.EssenceConversionUpgradeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.ui.IElementHelper;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.FluidView;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@WailaPlugin(JDTE.MODID)
public class JDTEJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = JDTE.id("installed_upgrades");
    private static final ResourceLocation TRANSMITTER_STATUS_UID = JDTE.id("advanced_energy_transmitter_status");
    private static final ResourceLocation MINERAL_EXTRACTOR_STATUS_UID = JDTE.id("mineral_extractor_status");
    private static final ResourceLocation GREENHOUSE_STATUS_UID = JDTE.id("greenhouse_status");
    private static final ResourceLocation SOLAR_PANEL_STATUS_UID = JDTE.id("solar_panel_status");
    private static final ResourceLocation SAMPLE_DATA_UID = JDTE.id("sample_data");
    private static final String TAG_SOLAR_ACTIVE = "jdte_solar_active";
    private static final String TAG_SOLAR_CREATIVE = "jdte_solar_creative";
    private static final String TAG_SOLAR_BASE = "jdte_solar_base";
    private static final String TAG_SOLAR_GENERATION = "jdte_solar_generation";
    private static final String TAG_SOLAR_STORED = "jdte_solar_stored";
    private static final String TAG_SOLAR_CAPACITY = "jdte_solar_capacity";
    private static final SolarPanelStatusProvider SOLAR_PANEL_STATUS_PROVIDER =
            new SolarPanelStatusProvider();
    private static final String TAG_UPGRADES = "jdte_upgrades";
    private static final String TAG_CONVERSION_PATTERNS = "jdte_conversion_pattern_status";
    private static final String TAG_ME_STATUS = "jdte_me_status";
    private static final String TAG_PLAYER_BOUND = "jdte_player_bound";
    private static final String TAG_PLAYER_ONLINE = "jdte_player_online";
    private static final String TAG_PLAYER_NAME = "jdte_player_name";
    private static final String TAG_EXTRACTOR_STATE = "jdte_extractor_state";
    private static final String TAG_EXTRACTOR_SURVEY = "jdte_extractor_survey";
    private static final String TAG_EXTRACTOR_MINERALS = "jdte_extractor_minerals";
    private static final String TAG_EXTRACTOR_MULTIPLIER = "jdte_extractor_multiplier";
    private static final String TAG_EXTRACTOR_MAX_MULTIPLIER = "jdte_extractor_max_multiplier";
    private static final String TAG_GREENHOUSE_ULTIMATE_CAPACITY_WARNING = "jdte_greenhouse_ultimate_capacity_warning";
    private static final UpgradeProvider UPGRADE_PROVIDER = new UpgradeProvider();
    private static final TransmitterStatusProvider TRANSMITTER_STATUS_PROVIDER =
            new TransmitterStatusProvider();
    private static final MineralExtractorStatusProvider MINERAL_EXTRACTOR_STATUS_PROVIDER =
            new MineralExtractorStatusProvider();
    private static final GreenhouseStatusProvider GREENHOUSE_STATUS_PROVIDER =
            new GreenhouseStatusProvider();
    private static final SampleDataProvider SAMPLE_DATA_PROVIDER = new SampleDataProvider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(UPGRADE_PROVIDER, BaseMachineBE.class);
        registration.registerBlockDataProvider(SOLAR_PANEL_STATUS_PROVIDER, SolarPanelBE.class);
        registration.registerBlockDataProvider(UPGRADE_PROVIDER, LargeGreenhousePartBlock.class);
        registration.registerBlockDataProvider(UPGRADE_PROVIDER, LargeMineralExtractorPartBlock.class);
        registration.registerBlockDataProvider(
                TRANSMITTER_STATUS_PROVIDER, AdvancedEnergyTransmitterBE.class);
        registration.registerBlockDataProvider(
                MINERAL_EXTRACTOR_STATUS_PROVIDER, MineralExtractorBE.class);
        registration.registerBlockDataProvider(
                MINERAL_EXTRACTOR_STATUS_PROVIDER, LargeMineralExtractorPartBlock.class);
        registration.registerBlockDataProvider(
                GREENHOUSE_STATUS_PROVIDER, GreenhouseBE.class);
        registration.registerBlockDataProvider(
                GREENHOUSE_STATUS_PROVIDER, LargeGreenhouseBE.class);
        registration.registerBlockDataProvider(
                GREENHOUSE_STATUS_PROVIDER, LargeGreenhousePartBlock.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, TerrainGooBE.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, BioPodBlock.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, SampledStairsBE.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, PatternGooBE.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, BioMotherRockBE.class);
        registration.registerBlockDataProvider(SAMPLE_DATA_PROVIDER, MineralGrowthBE.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(UPGRADE_PROVIDER, BaseMachineBlock.class);
        registration.registerBlockComponent(SOLAR_PANEL_STATUS_PROVIDER, SolarPanelBlock.class);
        registration.registerBlockComponent(UPGRADE_PROVIDER, LargeGreenhousePartBlock.class);
        registration.registerBlockComponent(UPGRADE_PROVIDER, LargeMineralExtractorPartBlock.class);
        registration.registerBlockComponent(
                TRANSMITTER_STATUS_PROVIDER, AdvancedEnergyTransmitterBlock.class);
        registration.registerBlockComponent(
                MINERAL_EXTRACTOR_STATUS_PROVIDER, MineralExtractorBlock.class);
        registration.registerBlockComponent(
                MINERAL_EXTRACTOR_STATUS_PROVIDER, LargeMineralExtractorBlock.class);
        registration.registerBlockComponent(
                MINERAL_EXTRACTOR_STATUS_PROVIDER, LargeMineralExtractorPartBlock.class);
        registration.registerBlockComponent(
                GREENHOUSE_STATUS_PROVIDER, GreenhouseBlock.class);
        registration.registerBlockComponent(
                GREENHOUSE_STATUS_PROVIDER, LargeGreenhouseBlock.class);
        registration.registerBlockComponent(
                GREENHOUSE_STATUS_PROVIDER, LargeGreenhousePartBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, TerrainGooBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, BioPodBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, SampledStairsBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, MineralCrystalClusterBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, PatternGooBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, BioMotherRockBlock.class);
        registration.registerBlockComponent(SAMPLE_DATA_PROVIDER, MineralMotherRockBlock.class);
    }

    private static final class SampleDataProvider implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        private static final String TYPE = "jdte_sample_type";
        private static final String VALUE = "jdte_sample_value";
        private static final String DETAIL = "jdte_sample_detail";

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            var blockEntity = accessor.getBlockEntity();
            if (accessor.getBlock() instanceof BioPodBlock) {
                var support = accessor.getPosition().relative(accessor.getBlockState().getValue(BioPodBlock.FACING).getOpposite());
                if (!accessor.getLevel().hasChunkAt(support)) return;
                blockEntity = accessor.getLevel().getBlockEntity(support);
            }
            if (blockEntity instanceof TerrainGooBE terrain) {
                data.putString(TYPE, "terrain");
                var biome = terrain.biomeSample();
                data.putString(VALUE, biome == null ? "" : biome.toString());
                data.putInt(DETAIL, terrain.paletteSize());
                data.putInt("jdte_progress", terrain.progressPercent());
            } else if (blockEntity instanceof SampledStairsBE stairs) {
                data.putString(TYPE, "pattern");
                if (stairs.sample() != null) data.putString(VALUE, stairs.sample().toString());
            } else if (blockEntity instanceof PatternGooBE pattern && !accessor.getBlockState().is(com.jdte.setup.JDTEBlocks.PATTERN_RESTORE_GOO.get())) {
                data.putString(TYPE, "pattern");
                data.putString(VALUE, pattern.sample() == null ? "" : pattern.sample().toString());
            } else if (blockEntity instanceof BioMotherRockBE bio && bio.sample() != null) {
                data.putString(TYPE, "bio");
                data.putString(VALUE, bio.sample().type().toString());
                data.putString(DETAIL, bio.sample().color().map(color -> color.getName()).orElse(""));
            } else if (blockEntity instanceof MineralGrowthBE mineral && mineral.source() != null) {
                data.putString(TYPE, "mineral");
                data.putString(VALUE, mineral.source().toString());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            String type = data.getString(TYPE);
            String value = data.getString(VALUE);
            if (type.isEmpty()) return;
            var id = ResourceLocation.tryParse(value);
            if (id == null || id.getPath().isBlank()) {
                tooltip.add(Component.translatable("jade.jdte.sample." + type, Component.translatable("jdte.jade.not_saved")));
                return;
            }
            Component sample = switch (type) {
                case "terrain" -> Component.translatableWithFallback(id.toLanguageKey("biome"),value);
                case "bio" -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                        .map(entity -> entity.getDescription()).orElse(Component.literal(value));
                case "mineral", "pattern" -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(id)
                        .<Component>map(block -> block.getName()).orElse(Component.literal(value));
                default -> null;
            };
            if (sample == null) return;
            if (type.equals("bio") && !data.getString(DETAIL).isBlank())
                sample = sample.copy().append(" · ").append(Component.translatable("block.minecraft." + data.getString(DETAIL) + "_wool"));
            tooltip.add(Component.translatable("jade.jdte.sample." + type, sample));
            if (type.equals("terrain")) {
                int count = data.getInt(DETAIL);
                if (count > 0) tooltip.add(Component.translatable("jade.jdte.sample.palette", count));
                tooltip.add(Component.translatable("jdte.jade.terrain_progress", data.getInt("jdte_progress")));
            }
            if (accessor.getPlayer().isShiftKeyDown())
                tooltip.add(Component.literal(value).withStyle(net.minecraft.ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() { return SAMPLE_DATA_UID; }
    }

    private static class SolarPanelStatusProvider
            implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof SolarPanelBE panel)) return;
            boolean creative = panel.tier().creative();
            data.putBoolean(TAG_SOLAR_ACTIVE, panel.canGenerate());
            data.putBoolean(TAG_SOLAR_CREATIVE, creative);
            data.putLong(TAG_SOLAR_BASE, creative ? Long.MAX_VALUE : panel.baseGeneration());
            data.putLong(TAG_SOLAR_GENERATION, creative ? Long.MAX_VALUE : panel.currentGeneration());
            data.putInt(TAG_SOLAR_STORED, panel.getEnergyStorage().getEnergyStored());
            data.putInt(TAG_SOLAR_CAPACITY, panel.getEnergyStorage().getMaxEnergyStored());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.getBoolean(TAG_SOLAR_CREATIVE)) {
                tooltip.add(Component.translatable("jade.jdte.solar_panel.infinite")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                return;
            }
            tooltip.add(Component.translatable("jade.jdte.solar_panel.base_generation",
                    data.getLong(TAG_SOLAR_BASE)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("jade.jdte.solar_panel.generation",
                    data.getLong(TAG_SOLAR_GENERATION)).withStyle(
                    data.getBoolean(TAG_SOLAR_ACTIVE) ? ChatFormatting.GREEN : ChatFormatting.RED));
            tooltip.add(Component.translatable("jade.jdte.solar_panel.storage",
                    data.getInt(TAG_SOLAR_STORED), data.getInt(TAG_SOLAR_CAPACITY))
                    .withStyle(ChatFormatting.GRAY));
            if (!data.getBoolean(TAG_SOLAR_ACTIVE)) {
                tooltip.add(Component.translatable("jade.jdte.solar_panel.inactive",
                        Component.translatable("jade.jdte.solar_panel.reason.no_sun")).withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return SOLAR_PANEL_STATUS_UID;
        }
    }

    private static class MineralExtractorStatusProvider
            implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            MineralExtractorBE extractor = accessor.getBlockEntity() instanceof MineralExtractorBE direct
                    ? direct
                    : accessor.getBlock() instanceof LargeMineralExtractorPartBlock part
                    ? part.getController(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState())
                    : null;
            if (extractor == null) return;
            data.putInt(TAG_EXTRACTOR_STATE, extractor.getMachineState().ordinal());
            data.putBoolean(TAG_EXTRACTOR_SURVEY, extractor.isSurveySource());
            data.putInt(TAG_EXTRACTOR_MINERALS, extractor.getMachineData().get(11));
            data.putInt(TAG_EXTRACTOR_MULTIPLIER, extractor.getMultiplier());
            data.putInt(TAG_EXTRACTOR_MAX_MULTIPLIER, extractor.getMaxSelectableMultiplier());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            MineralExtractorBE.State[] states = MineralExtractorBE.State.values();
            MineralExtractorBE.State state = states[Math.floorMod(data.getInt(TAG_EXTRACTOR_STATE), states.length)];
            ChatFormatting stateColor = state == MineralExtractorBE.State.RUNNING
                    ? ChatFormatting.GREEN
                    : state == MineralExtractorBE.State.IDLE ? ChatFormatting.GRAY : ChatFormatting.RED;
            tooltip.add(Component.translatable("jdte.screen.mineral_extractor.state."
                    + state.name().toLowerCase(Locale.ROOT)).withStyle(stateColor));
            tooltip.add(Component.translatable(data.getBoolean(TAG_EXTRACTOR_SURVEY)
                    ? "jdte.screen.mineral_extractor.source.survey"
                    : "jdte.screen.mineral_extractor.source.local").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("jdte.screen.mineral_extractor.minerals",
                    data.getInt(TAG_EXTRACTOR_MINERALS)).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("jade.jdte.mineral_extractor.speed",
                    data.getInt(TAG_EXTRACTOR_MULTIPLIER), data.getInt(TAG_EXTRACTOR_MAX_MULTIPLIER))
                    .withStyle(ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return MINERAL_EXTRACTOR_STATUS_UID;
        }
    }

    private static class TransmitterStatusProvider
            implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof AdvancedEnergyTransmitterBE transmitter)) {
                return;
            }
            data.putInt(TAG_ME_STATUS, transmitter.getEnergyNetworkStatus().ordinal());
            data.putBoolean(TAG_PLAYER_BOUND, transmitter.hasBoundPlayer());
            data.putBoolean(TAG_PLAYER_ONLINE, transmitter.isBoundPlayerOnline());
            data.putString(TAG_PLAYER_NAME, transmitter.getBoundPlayerName());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            AdvancedEnergyTransmitterEnergySource.Status[] statuses =
                    AdvancedEnergyTransmitterEnergySource.Status.values();
            int ordinal = Math.floorMod(data.getInt(TAG_ME_STATUS), statuses.length);
            AdvancedEnergyTransmitterEnergySource.Status status = statuses[ordinal];
            String meKey = switch (status) {
                case ONLINE -> "jdte.screen.energy_transmitter.me_online_direct";
                case OFFLINE -> "jdte.screen.energy_transmitter.me_offline";
                case UNAVAILABLE -> "jdte.screen.energy_transmitter.me_unavailable";
            };
            ChatFormatting meColor = status == AdvancedEnergyTransmitterEnergySource.Status.ONLINE
                    ? ChatFormatting.GREEN
                    : status == AdvancedEnergyTransmitterEnergySource.Status.OFFLINE
                    ? ChatFormatting.RED : ChatFormatting.GRAY;
            tooltip.add(Component.translatable(meKey).withStyle(meColor));

            if (!data.getBoolean(TAG_PLAYER_BOUND)) {
                tooltip.add(Component.translatable("jdte.screen.energy_transmitter.player_unbound")
                        .withStyle(ChatFormatting.GRAY));
                return;
            }
            boolean online = data.getBoolean(TAG_PLAYER_ONLINE);
            tooltip.add(Component.translatable(online
                            ? "jdte.screen.energy_transmitter.player_online"
                            : "jdte.screen.energy_transmitter.player_offline",
                    data.getString(TAG_PLAYER_NAME)).withStyle(
                    online ? ChatFormatting.GREEN : ChatFormatting.RED));
        }

        @Override
        public ResourceLocation getUid() {
            return TRANSMITTER_STATUS_UID;
        }
    }

    private static class UpgradeProvider implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BaseMachineBE machine = resolveMachine(accessor);
            if (machine == null) {
                return;
            }

            List<ItemStack> upgrades = new ArrayList<>();
            collect(upgrades, UpgradeHelper.getUpgradeHandler(machine));
            if (machine instanceof BioCrusherBE crusher) {
                collect(upgrades, crusher.getLootingHandler());
                collect(upgrades, crusher.getSharpnessHandler());
            }
            if (upgrades.isEmpty()) {
                return;
            }

            ListTag serialized = new ListTag();
            ListTag patternStatuses = new ListTag();
            for (ItemStack upgrade : upgrades) {
                serialized.add(upgrade.save(accessor.getLevel().registryAccess()));
                CompoundTag statuses = new CompoundTag();
                var patterns = EssenceConversionUpgradeItem.patterns(upgrade);
                for (int index = 0; index < patterns.size(); index++) {
                    statuses.putBoolean(Integer.toString(index), patterns.get(index).resolve(accessor.getLevel()).isPresent());
                }
                patternStatuses.add(statuses);
            }
            data.put(TAG_UPGRADES, serialized);
            data.put(TAG_CONVERSION_PATTERNS, patternStatuses);
        }

        private static BaseMachineBE resolveMachine(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof BaseMachineBE machine) {
                return machine;
            }
            if (accessor.getBlock() instanceof LargeGreenhousePartBlock greenhousePart) {
                return greenhousePart.getController(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
            }
            if (accessor.getBlock() instanceof LargeMineralExtractorPartBlock extractorPart) {
                return extractorPart.getController(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
            }
            return null;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            ListTag serialized = accessor.getServerData().getList(TAG_UPGRADES, Tag.TAG_COMPOUND);
            if (serialized.isEmpty()) {
                return;
            }

            tooltip.add(Component.translatable("jade.jdte.installed_upgrades").withStyle(ChatFormatting.GRAY));
            IElementHelper elements = IElementHelper.get();
            ListTag patternStatuses = accessor.getServerData().getList(TAG_CONVERSION_PATTERNS, Tag.TAG_COMPOUND);
            for (int index = 0; index < serialized.size(); index++) {
                ItemStack upgrade = ItemStack.parseOptional(
                        accessor.getLevel().registryAccess(), serialized.getCompound(index));
                if (upgrade.isEmpty()) {
                    continue;
                }
                Component label = Component.literal(" ")
                        .append(upgrade.getHoverName())
                        .append(Component.literal(" x" + upgrade.getCount()).withStyle(ChatFormatting.GRAY));
                tooltip.add(List.of(elements.smallItem(upgrade.copyWithCount(1)), elements.text(label)));
                if (upgrade.getItem() instanceof EssenceConversionUpgradeItem item) {
                    var patterns = EssenceConversionUpgradeItem.patterns(upgrade);
                    tooltip.add(Component.translatable("jdte.tooltip.essence_conversion.patterns", patterns.size(), item.patternLimit())
                            .withStyle(ChatFormatting.AQUA));
                    CompoundTag statuses = index < patternStatuses.size() ? patternStatuses.getCompound(index) : new CompoundTag();
                    int maxDisplay = Math.min(patterns.size(), 6);
                    for (int patternIndex = 0; patternIndex < maxDisplay; patternIndex++) {
                        var pattern = patterns.get(patternIndex);
                        boolean valid = statuses.getBoolean(Integer.toString(patternIndex));
                        Component patternLabel = Component.translatable("jdte.jade.essence_conversion.pattern",
                                patternIndex + 1, pattern.result().getHoverName(), pattern.result().getCount(),
                                Component.translatable(valid ? "jdte.jade.essence_conversion.valid" : "jdte.jade.essence_conversion.invalid"))
                                .withStyle(valid ? ChatFormatting.GREEN : ChatFormatting.RED);
                        tooltip.add(List.of(elements.smallItem(pattern.result()), elements.text(patternLabel)));
                    }
                    if (patterns.size() > maxDisplay) {
                        tooltip.add(Component.translatable("jdte.tooltip.essence_conversion.more", patterns.size() - maxDisplay)
                                .withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        private static void collect(List<ItemStack> upgrades, IItemHandler handler) {
            if (handler == null) return;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack existing = upgrades.stream()
                        .filter(candidate -> ItemStack.isSameItemSameComponents(candidate, stack))
                        .findFirst()
                        .orElse(null);
                if (existing == null) {
                    upgrades.add(stack.copy());
                } else {
                    existing.grow(stack.getCount());
                }
            }
        }
    }

    private static class GreenhouseStatusProvider
            implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BaseMachineBE machine = resolveGreenhouse(accessor);
            if (machine == null) {
                return;
            }

            boolean ultimateOverclock = UpgradeHelper.hasUltimateOverclock(machine);
            boolean ultimateCapacity = UpgradeHelper.hasUltimateCapacity(machine);
            boolean creative = UpgradeHelper.hasCreativeUpgrade(machine);
            if (ultimateOverclock && !ultimateCapacity && !creative) {
                data.putBoolean(TAG_GREENHOUSE_ULTIMATE_CAPACITY_WARNING, true);
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.getBoolean(TAG_GREENHOUSE_ULTIMATE_CAPACITY_WARNING)) {
                tooltip.add(Component.translatable("jade.jdte.greenhouse.ultimate_capacity_warning")
                        .withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return GREENHOUSE_STATUS_UID;
        }

        private static BaseMachineBE resolveGreenhouse(BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof GreenhouseBE greenhouse) {
                return greenhouse;
            }
            if (accessor.getBlockEntity() instanceof LargeGreenhouseBE largeGreenhouse) {
                return largeGreenhouse;
            }
            if (accessor.getBlock() instanceof LargeGreenhousePartBlock part) {
                return part.getController(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
            }
            return null;
        }
    }
}
