package com.jdte.setup;

import com.jdte.JDTE;
import com.jdte.common.integrations.ProductiveBeesBioFactoryIntegration;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class JDTECreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, JDTE.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_MODE_TABS.register(JDTE.MODID, () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.jdte"))
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> new ItemStack(JDTEItems.CAPACITY_UPGRADE.get()))
            .displayItems((parameters, output) -> {
                output.accept(JDTEItems.ENGINEERING_JOURNAL.get());
                output.accept(JDTEItems.ROCKMARROW_GOO.get());
                output.accept(JDTEItems.RAW_ROCKVEIN_IRON_CLUSTER.get());
                output.accept(JDTEItems.RAW_ROCKVEIN_IRON.get());
                output.accept(JDTEItems.ROCKVEIN_IRON_INGOT.get());
                output.accept(JDTEItems.ROCKVEIN_IRON_BLOCK.get());
                output.accept(JDTEItems.EMBERCALYX_GOO.get());
                output.accept(JDTEItems.RAW_ASHBLOOM_GOLD_CLUSTER.get());
                output.accept(JDTEItems.RAW_ASHBLOOM_GOLD.get());
                output.accept(JDTEItems.ASHBLOOM_GOLD_INGOT.get());
                output.accept(JDTEItems.ASHBLOOM_GOLD_BLOCK.get());
                output.accept(JDTEItems.STARPENDANT_GOO.get());
                output.accept(JDTEItems.RAW_STARPRISM_CLUSTER.get());
                output.accept(JDTEItems.RAW_STARPRISM.get());
                output.accept(JDTEItems.STARPRISM_INGOT.get());
                output.accept(JDTEItems.STARPRISM_BLOCK.get());
                output.accept(JDTEItems.DUSKTIDE_GOO.get());
                output.accept(JDTEItems.ROCKMARROW_SOIL.get());
                output.accept(JDTEItems.EMBERCALYX_SOIL.get());
                output.accept(JDTEItems.STARPENDANT_SOIL.get());
                output.accept(JDTEItems.DUSKTIDE_SOIL.get());
                output.accept(JDTEItems.RAW_TIDE_ETCHED_ALLOY_CLUSTER.get());
                output.accept(JDTEItems.RAW_TIDE_ETCHED_ALLOY.get());
                output.accept(JDTEItems.TIDE_ETCHED_ALLOY_INGOT.get());
                output.accept(JDTEItems.TIDE_ETCHED_ALLOY_BLOCK.get());
                output.accept(JDTEItems.RAW_FLINTVEIN_COAL_CLUSTER.get());
                output.accept(JDTEItems.FLINTVEIN_COAL.get());
                output.accept(JDTEItems.FLINTVEIN_COAL_BLOCK.get());
                output.accept(JDTEItems.RAW_SCARLET_EMBER_CLUSTER.get());
                output.accept(JDTEItems.SCARLET_EMBER.get());
                output.accept(JDTEItems.SCARLET_EMBER_BLOCK.get());
                output.accept(JDTEItems.RAW_STARCROWN_COAL_CLUSTER.get());
                output.accept(JDTEItems.STARCROWN_COAL.get());
                output.accept(JDTEItems.STARCROWN_COAL_BLOCK.get());
                output.accept(JDTEItems.RAW_DUSK_ECLIPSE_EMBER_CLUSTER.get());
                output.accept(JDTEItems.DUSK_ECLIPSE_EMBER.get());
                output.accept(JDTEItems.DUSK_ECLIPSE_EMBER_BLOCK.get());
                ItemStack ironMotherRock = new ItemStack(JDTEItems.MINERAL_MOTHER_ROCK.get());
                ironMotherRock.set(JDTEDataComponents.MINERAL_SOURCE.get(), ResourceLocation.withDefaultNamespace("iron_ore"));
                output.accept(ironMotherRock);
                output.accept(JDTEItems.BIO_MOTHER_ROCK.get());
                output.accept(JDTEItems.LIFE_GOO.get());
                output.accept(JDTEItems.TERRAIN_GOO.get());
                output.accept(JDTEItems.PARASITIC_GOO.get());
                output.accept(JDTEItems.GOO_CONTROLLER.get());
                output.accept(JDTEItems.GLOW_GOO.get());
                output.accept(JDTEItems.GOO_BRUSH.get());
                output.accept(JDTEItems.GLOW_GOO_BRUSH.get());
                output.accept(JDTEItems.GOO_TERMINAL.get());
                output.accept(JDTEItems.MORPH_GOO.get());
                output.accept(JDTEItems.PHASE_BLOCK.get());
                output.accept(JDTEItems.TIDE_GATE.get());
                output.accept(JDTEItems.PATTERN_GOO.get());
                output.accept(JDTEItems.PATTERN_RESTORE_GOO.get());
                output.accept(JDTEItems.BLOCK_SAMPLER.get());

                // Upgrade cards
                JDTEItems.upgrades().forEach(item -> output.accept(item.get()));
                output.accept(JDTEItems.LOOTING_UPGRADE.get());
                output.accept(JDTEItems.SHARPNESS_UPGRADE.get());
                output.accept(JDTEItems.ENERGY_BREWING_UPGRADE.get());
                output.accept(JDTEItems.ENERGY_OVERLOAD_UPGRADE.get());
                output.accept(JDTEItems.MIXING_UPGRADE.get());
                output.accept(JDTEItems.ULTIMATE_MIXING_PARALLEL_UPGRADE.get());
                output.accept(JDTEItems.AE_OUTPUT_UPGRADE.get());
                output.accept(JDTEItems.AE_EXTRACTION_UPGRADE.get());
                output.accept(JDTEItems.ENTITY_ACCELERATION_UPGRADE.get());
                output.accept(JDTEItems.EXTENDED_UPGRADE.get());
                output.accept(JDTEItems.UPGRADE_STORAGE.get());
                output.accept(JDTEItems.ADVANCED_UPGRADE_STORAGE.get());
        output.accept(JDTEItems.ECLIPSEALLOY_WRENCH.get());
        output.accept(JDTEItems.ADVANCED_MACHINE_SETTINGS_COPIER.get());
        output.accept(JDTEItems.TIME_FLUID_CATALYST.get());
        output.accept(JDTEItems.ULTIMATE_PORTAL_GUN.get());
        output.accept(JDTEItems.BIG_FLUID_TANK.get());
        output.accept(JDTEItems.TIME_MULTITOOL.get());
        output.accept(JDTEItems.REPAIR_TALISMAN.get());
        output.accept(JDTEItems.ULTIMATE_TIME_WAND.get());
        output.accept(JDTEItems.LARGE_POCKET_GENERATOR.get());
        output.accept(JDTEItems.LARGE_POTION_CANISTER.get());
        output.accept(JDTEItems.LARGE_FUEL_CANISTER.get());
        output.accept(JDTEItems.FACTORY_PACKAGE.get());
                output.accept(JDTEItems.MINERAL_SURVEY.get());
                output.accept(JDTEItems.CRAFTING_PATTERN.get());
                output.accept(JDTEItems.PLAYER_CLONE_MODULE.get());
                output.accept(JDTEItems.LIFE_SUPPORT_MODULE.get());
                output.accept(JDTEItems.RECOVERY_MODULE.get());
                output.accept(JDTEItems.HARVEST_MODULE.get());
                output.accept(JDTEItems.MEMORY_CHIP.get());
                output.accept(JDTEItems.CLONE_CHAMBER.get());
                output.accept(JDTEItems.CLONE_LIFE_SUPPORT.get());
                output.accept(JDTEItems.CONSCIOUSNESS_CORE.get());
                output.accept(JDTEItems.ADVANCED_CONSCIOUSNESS_CORE.get());

                // Time Accelerators
                output.accept(JDTEItems.BASIC_TIME_ACCELERATOR.get());
                output.accept(JDTEItems.ADVANCED_TIME_ACCELERATOR.get());
                output.accept(JDTEItems.EXTENDED_TIME_ACCELERATOR.get());
                output.accept(JDTEItems.ADVANCED_ENTITY_ACCELERATOR.get());
                output.accept(JDTEItems.EXTENDED_ENTITY_ACCELERATOR.get());

                // Time Freezers
                output.accept(JDTEItems.TIME_FREEZER.get());
                output.accept(JDTEItems.EXTENDED_TIME_FREEZER.get());

                // Extended Machines
                output.accept(JDTEItems.EXTENDED_CLICKER.get());
                output.accept(JDTEItems.EXTENDED_GENERATOR.get());
                output.accept(JDTEItems.EXTENDED_EXPERIENCE_HOLDER.get());
                output.accept(JDTEItems.EXTENDED_FLUID_GENERATOR.get());
                output.accept(JDTEItems.EXTENDED_ENERGY_TRANSMITTER.get());
                output.accept(JDTEItems.EXTENDED_BLOCK_BREAKER.get());
                output.accept(JDTEItems.EXTENDED_BLOCK_PLACER.get());
                output.accept(JDTEItems.EXTENDED_BLOCK_SWAPPER.get());
                output.accept(JDTEItems.EXTENDED_DROPPER.get());
                output.accept(JDTEItems.EXTENDED_SENSOR.get());
                output.accept(JDTEItems.EXTENDED_FLUID_COLLECTOR.get());
                output.accept(JDTEItems.EXTENDED_FLUID_PLACER.get());
                output.accept(JDTEItems.ADVANCED_ITEM_COLLECTOR.get());
                output.accept(JDTEItems.ENTITY_SUPPRESSOR.get());
                output.accept(JDTEItems.RANGE_BLOCKER.get());
                output.accept(JDTEItems.CHARGED_LIGHTNING_ROD.get());
                output.accept(JDTEItems.FACTORY_PACKER.get());

                // Glue Activators
                output.accept(JDTEItems.BASIC_GLUE_ACTIVATOR.get());
                output.accept(JDTEItems.ADVANCED_GLUE_ACTIVATOR.get());
                output.accept(JDTEItems.EXTENDED_GLUE_ACTIVATOR.get());

                // Gel Generators
                output.accept(JDTEItems.ADVANCED_GEL_GENERATOR.get());
                output.accept(JDTEItems.EXTENDED_GEL_GENERATOR.get());

                // Fluid Stabilizer
                output.accept(JDTEItems.BASIC_FLUID_STABILIZER.get());
                output.accept(JDTEItems.ADVANCED_FLUID_STABILIZER.get());
                output.accept(JDTEItems.EXTENDED_FLUID_STABILIZER.get());

                // Item Senders
                output.accept(JDTEItems.BASIC_ITEM_SENDER.get());
                output.accept(JDTEItems.ADVANCED_ITEM_SENDER.get());
                output.accept(JDTEItems.EXTENDED_ITEM_SENDER.get());

                // Fluid Senders
                output.accept(JDTEItems.BASIC_FLUID_SENDER.get());
                output.accept(JDTEItems.ADVANCED_FLUID_SENDER.get());
                output.accept(JDTEItems.EXTENDED_FLUID_SENDER.get());

                // Item Receivers
                output.accept(JDTEItems.BASIC_ITEM_RECEIVER.get());
                output.accept(JDTEItems.ADVANCED_ITEM_RECEIVER.get());
                output.accept(JDTEItems.EXTENDED_ITEM_RECEIVER.get());
                output.accept(JDTEItems.CRYSTAL_INCUBATOR.get());
                output.accept(JDTEItems.GREENHOUSE.get());
                output.accept(JDTEItems.LARGE_GREENHOUSE.get());
                output.accept(JDTEItems.LIFE_SYNTHESIS_VAT.get());
                output.accept(JDTEItems.BIO_FACTORY.get());
                output.accept(JDTEItems.LIFE_BREEDER.get());
                output.accept(JDTEItems.MINERAL_EXTRACTOR.get());
                output.accept(JDTEItems.LARGE_MINERAL_EXTRACTOR.get());
                if (JDTEConfig.COMMON.content.showFumoDolls.get()) {
                    output.accept(JDTEItems.XINGYE_FUMO.get());
                    output.accept(JDTEItems.CAINIAOYO_FUMO.get());
                    output.accept(JDTEItems.MAIQILIN_FUMO.get());
                }

                // Fluid Receivers
                output.accept(JDTEItems.BASIC_FLUID_RECEIVER.get());
                output.accept(JDTEItems.ADVANCED_FLUID_RECEIVER.get());
                output.accept(JDTEItems.EXTENDED_FLUID_RECEIVER.get());

                // Life Extractor
                output.accept(JDTEItems.ADVANCED_LIFE_EXTRACTOR.get());
                output.accept(JDTEItems.EXTENDED_LIFE_EXTRACTOR.get());
                output.accept(JDTEItems.LIFE_APPLE.get());
                output.accept(JDTEItems.WARM_LIGHT_TORCH.get());
                output.accept(JDTEFluids.LIFE_FLUID_BUCKET.get());
                for (var goo : com.jdte.common.fluid.GooFluid.values()) output.accept(goo.bucket.get());
                for (var fuel : JDTEFluids.FUELS) output.accept(fuel.bucket.get());

                // Bio Extractor
                output.accept(JDTEItems.ADVANCED_BIO_EXTRACTOR.get());
                output.accept(JDTEItems.EXTENDED_BIO_EXTRACTOR.get());

                // Infusion Machine
                output.accept(JDTEItems.ADVANCED_INFUSION_MACHINE.get());
                output.accept(JDTEItems.EXTENDED_INFUSION_MACHINE.get());
                output.accept(JDTEItems.ADVANCED_POTION_BREWER.get());

                // Bio Crusher
                output.accept(JDTEItems.ADVANCED_BIO_CRUSHER.get());
                output.accept(JDTEItems.EXTENDED_BIO_CRUSHER.get());
                output.accept(JDTEItems.LOOT_FABRICATOR.get());

                // Advanced Energy Transmitter
                output.accept(JDTEItems.ADVANCED_ENERGY_TRANSMITTER.get());
                output.accept(JDTEItems.CREATIVE_ENERGY_CELL.get());

                // Tiered Solar Panels
                output.accept(JDTEItems.CONCENTRATED_SOLAR_PANEL.get());
                output.accept(JDTEItems.SINGULARITY_SOLAR_PANEL.get());
                output.accept(JDTEItems.STELLAR_FUSION_SOLAR_PANEL.get());
                output.accept(JDTEItems.DIMENSIONAL_COLLAPSE_SOLAR_PANEL.get());
                output.accept(JDTEItems.CREATIVE_SOLAR_PANEL.get());

                // Fluid Mixer
                output.accept(JDTEItems.ADVANCED_FLUID_MIXER.get());
                output.accept(JDTEItems.EXTENDED_FLUID_MIXER.get());

                // Boss Essences
                output.accept(JDTEItems.WITHER_ESSENCE.get());
                output.accept(JDTEItems.WITHER_SPAWN_EGG.get());
                output.accept(JDTEItems.ENDER_DRAGON_SPAWN_EGG.get());
                output.accept(JDTEItems.ENDER_DRAGON_ESSENCE.get());
                output.accept(JDTEItems.ELDER_GUARDIAN_ESSENCE.get());

                if (ModList.get().isLoaded("productivebees")) {
                    ProductiveBeesBioFactoryIntegration.getLifeFluidBeeCreativeItems().forEach(output::accept);
                }
            })
            .build());
}
