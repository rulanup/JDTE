package com.jdte.gametest;

import net.neoforged.neoforge.network.connection.ConnectionType;
import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseMachineBlock;
import com.jdte.JDTE;
import com.jdte.common.blockentities.AdvancedBioExtractorBE;
import com.jdte.common.recipes.BioExtractorRecipe;
import com.jdte.common.recipes.BioFactoryOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import com.jdte.common.blockentities.ChargedLightningRodBE;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.TicketType;
import com.jdte.common.items.CraftingPatternData;
import com.jdte.common.items.EssenceConversionAnvilEvents;
import com.jdte.common.items.EssenceConversionUpgradeItem;
import com.jdte.setup.JDTEDataComponents;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import com.jdte.common.containers.CreativeEnergyCellContainer;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.common.upgrades.UpgradeCardInsertionHelper;
import com.jdte.common.upgrades.UpgradeSlot;
import com.jdte.common.upgrades.UpgradeType;
import com.jdte.common.blockentities.CatalysisGooBE;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.common.recipes.GelCatalysisRecipe;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import io.netty.buffer.Unpooled;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(JDTE.MODID)
public final class MachineGameTests {
    private MachineGameTests() {}

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        String fixture = System.getProperty("jdte.machineTestNamespace", JDTE.MODID) + ":solar_empty";
        return List.of(new TestFunction("machines", "machines.catalysis", fixture, 100, 0, true,
                MachineGameTests::catalysis),
                new TestFunction("machines", "machines.chicken", fixture, 100, 0, true, MachineGameTests::chicken),
                new TestFunction("machines", "machines.lightning", fixture, 200, 0, true, MachineGameTests::lightning),
                new TestFunction("machines", "machines.patterns", fixture, 100, 0, true, MachineGameTests::patterns),
                new TestFunction("machines", "machines.upgrades", fixture, 100, 0, true, MachineGameTests::upgrades));
    }

    private static void chicken(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        // Exercise both extremes of the real chicken recipe without relying on a lucky roll.
        class Extractor extends AdvancedBioExtractorBE {
            float chance;
            Extractor() { super(pos, JDTEBlocks.ADVANCED_BIO_EXTRACTOR.get().defaultBlockState()); }
            void run() { executeOneExtractCycle(helper.getLevel()); }
            @Override public BioExtractorRecipe findRecipe(LivingEntity target) {
                var recipe = super.findRecipe(target);
                return new BioExtractorRecipe(recipe.entityType(), recipe.outputFluid(), recipe.outputItems().stream()
                        .map(output -> new BioFactoryOutput(output.stack(), chance)).toList(), recipe.energy(), recipe.cooldown(), recipe.damage());
            }
        }
        var machine = new Extractor();
        machine.setLevel(level);
        machine.getEnergyStorage().setEnergy(10_000);
        var chicken = EntityType.CHICKEN.create(level);
        chicken.setPos(machine.getAABB(pos).getCenter());
        level.addFreshEntity(chicken);
        machine.run();
        helper.assertTrue(machine.getEnergyStored() == 10_000 && chicken.getPersistentData().contains(Extractor.COOLDOWN_KEY),
                "Empty roll should only start cooldown");
        chicken.getPersistentData().remove(Extractor.COOLDOWN_KEY);
        machine.chance = 1;
        machine.run();
        var outputs = machine.getMachineHandler();
        helper.assertTrue(outputs.getStackInSlot(0).is(Items.FEATHER) && outputs.getStackInSlot(0).getCount() == 2
                && outputs.getStackInSlot(1).is(Items.EGG) && machine.getEnergyStored() == 8_000, "Missing chicken products");
        chicken.discard();
        helper.succeed();
    }

    private static void lightning(GameTestHelper helper) {
        var level = helper.getLevel();
        var active = helper.absolutePos(new BlockPos(2, 1, 2));
        var weak = active.offset(256, 0, 0);
        var chunk = new ChunkPos(weak);
        var source = level.getChunkSource();
        source.addRegionTicket(TicketType.FORCED, chunk, 1, chunk);
        helper.succeedWhen(() -> {
            helper.assertTrue(level.shouldTickBlocksAt(weak) && !level.isPositionEntityTicking(weak), "Need block-only ticking");
            helper.assertTrue(level.isPositionEntityTicking(active), "Need an entity-ticking control");
            try {
                for (var pos : List.of(weak, active)) {
                    var rod = new ChargedLightningRodBE(pos, JDTEBlocks.CHARGED_LIGHTNING_ROD.get().defaultBlockState());
                    rod.setLevel(level);
                    rod.getEnergyStorage().setEnergy(20_000);
                    UpgradeHelper.getUpgradeHandler(rod).setStackInSlot(0, JDTEItems.THUNDERSTORM_UPGRADE.get().getDefaultInstance());
                    rod.tickServer();
                    helper.assertTrue(rod.getEnergyStored() == (pos.equals(weak) ? 20_000 : 10_000), "Incorrect strike charge at " + pos);
                }
            } finally {
                source.removeRegionTicket(TicketType.FORCED, chunk, 1, chunk);
            }
        });
    }

    private static void patterns(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        for (var upgrade : List.of(JDTEItems.ESSENCE_CONVERSION_UPGRADE.get(), JDTEItems.ADVANCED_ESSENCE_CONVERSION_UPGRADE.get(),
                JDTEItems.ULTIMATE_ESSENCE_CONVERSION_UPGRADE.get())) {
            ItemStack card = upgrade.getDefaultInstance();
            for (var item : List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.WHEAT)) {
                var pattern = CraftingPatternData.capture(level, java.util.Collections.nCopies(9, new ItemStack(item))).orElseThrow();
                var template = JDTEItems.CRAFTING_PATTERN.get().getDefaultInstance();
                template.set(JDTEDataComponents.CRAFTING_PATTERN, pattern);
                var event = new AnvilUpdateEvent(card, template, null, 0, player);
                EssenceConversionAnvilEvents.bindPattern(event);
                if (event.isCanceled()) break;
                card = event.getOutput();
            }
            var expected = EssenceConversionUpgradeItem.patterns(card);
            helper.assertTrue(expected.size() == Math.min(5, upgrade.patternLimit()), "Wrong anvil limit");
            var restored = ItemStack.parse(level.registryAccess(), card.save(level.registryAccess())).orElseThrow();
            helper.assertTrue(expected.equals(EssenceConversionUpgradeItem.patterns(restored)), "Lost patterns on save");
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
            try {
                ItemStack.STREAM_CODEC.encode(buf, card);
                helper.assertTrue(expected.equals(EssenceConversionUpgradeItem.patterns(ItemStack.STREAM_CODEC.decode(buf))),
                        "Lost patterns during sync");
            } finally {
                buf.release();
            }
        }
        helper.succeed();
    }

    private static void upgrades(GameTestHelper helper) {
        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (var entry : JDTEBlocks.BLOCKS.getEntries()) {
            if (!(entry.get() instanceof BaseMachineBlock block)) continue;
            if (!(block.newBlockEntity(pos, block.defaultBlockState()) instanceof BaseMachineBE machine)) continue;
            var handler = UpgradeHelper.getUpgradeHandler(machine);
            for (var upgrade : JDTEItems.upgrades()) {
                var type = upgrade.get().getType();
                boolean advertised = UpgradeHelper.isUpgradeCompatible(machine, type) && handler.hasRoomFor(type, -1);
                boolean accepted = handler.isItemValid(0, upgrade.get().getDefaultInstance());
                helper.assertTrue(advertised == accepted, entry.getId() + " disagrees on " + type);
                if (block == JDTEBlocks.CREATIVE_ENERGY_CELL.get()) {
                    helper.assertTrue(!accepted, "Creative cell accepted " + type);
                }
            }
            if (block == JDTEBlocks.EXTENDED_TIME_ACCELERATOR.get() || block == JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get()
                    || block == JDTEBlocks.ADVANCED_ENTITY_ACCELERATOR.get() || block == JDTEBlocks.ADVANCED_ITEM_RECEIVER.get()
                    || block == JDTEBlocks.ADVANCED_FLUID_RECEIVER.get()) {
                helper.assertTrue(!UpgradeHelper.isUpgradeCompatible(machine, UpgradeType.AE_OUTPUT), "No AE output on " + block);
            }
            if (block == JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get()) {
                helper.assertTrue(!UpgradeHelper.isUpgradeCompatible(machine, UpgradeType.FLUID)
                        && handler.isItemValid(0, JDTEItems.ENERGY_OVERLOAD_UPGRADE.get().getDefaultInstance()), "Transmitter upgrades");
            }
            if (block == JDTEBlocks.ADVANCED_ITEM_COLLECTOR.get() || block == JDTEBlocks.GREENHOUSE.get()) {
                helper.assertTrue(UpgradeHelper.isUpgradeCompatible(machine, UpgradeType.ADVANCED_AE_OUTPUT), "Missing AE output on " + block);
            }
        }
        var level = helper.getLevel();
        level.setBlockAndUpdate(pos, JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
        var menu = new CreativeEnergyCellContainer(1, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL).getInventory(), pos);
        helper.assertTrue(menu.slots.stream().noneMatch(UpgradeSlot.class::isInstance), "Cell still has upgrade slots");
        level.setBlockAndUpdate(pos, JDTEBlocks.CRYSTAL_INCUBATOR.get().defaultBlockState());
        var handler = UpgradeHelper.getUpgradeHandler((BaseMachineBE) level.getBlockEntity(pos));
        handler.setStackInSlot(0, JDTEItems.FORTUNE_UPGRADE.get().getDefaultInstance());
        handler.setStackInSlot(1, JDTEItems.AE_OUTPUT_UPGRADE.get().getDefaultInstance());
        helper.assertTrue(!handler.hasRoomFor(UpgradeType.PRECISION, -1)
                && !handler.hasRoomFor(UpgradeType.ADVANCED_AE_OUTPUT, -1), "Conflicting cards advertised");
        level.setBlockAndUpdate(pos, JDTEBlocks.ADVANCED_FLUID_MIXER.get().defaultBlockState());
        handler = UpgradeHelper.getUpgradeHandler((BaseMachineBE) level.getBlockEntity(pos));
        handler.setStackInSlot(0, JDTEItems.MIXING_UPGRADE.get().getDefaultInstance());
        helper.assertTrue(!handler.isItemValid(1, JDTEItems.ULTIMATE_MIXING_PARALLEL_UPGRADE.get().getDefaultInstance()),
                "Mixing cards must share one slot");
        handler.setStackInSlot(0, ItemStack.EMPTY);
        var ultimate = JDTEItems.ULTIMATE_MIXING_PARALLEL_UPGRADE.get().getDefaultInstance();
        helper.assertTrue(UpgradeCardInsertionHelper.insertAll(level, pos, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL),
                ultimate) == 1 && ultimate.isEmpty(), "Mixer rejected a valid parallel upgrade");
        helper.succeed();
    }

    private static void catalysis(GameTestHelper helper) {
        checkMachine(helper, JDTEBlocks.ADVANCED_ENERGY_TRANSMITTER.get(), 1000, false);
        checkMachine(helper, JDTEBlocks.EXTENDED_TIME_ACCELERATOR.get(), 100, true);
        helper.succeed();
    }

    private static void checkMachine(GameTestHelper helper, Block machine, int denominator, boolean card) {
        var level = helper.getLevel();
        var state = machine.defaultBlockState();
        var id = BuiltInRegistries.BLOCK.getKey(machine);
        helper.assertTrue(new ItemStack(Items.NETHERITE_PICKAXE).getDestroySpeed(state) > 1, "Wrong tool for " + id);
        for (int tier = 0; tier < 4; tier++) {
            helper.assertTrue(MineralCatalysisHelper.find(level, state, tier) == null, "Wrong goo tier for " + id);
        }
        var recipe = MineralCatalysisHelper.find(level, state, 4).value();
        helper.assertTrue(recipe.requiresWorld() && recipe.outcome().oneIn() == denominator, "Wrong odds for " + id);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        try {
            var codec = new GelCatalysisRecipe.Serializer().streamCodec();
            codec.encode(buffer, recipe);
            helper.assertTrue(codec.decode(buffer).equals(recipe), "Recipe sync failed for " + id);
        } finally {
            buffer.release();
        }

        var pos = helper.absolutePos(new BlockPos(2, 1, 2));
        for (boolean success : new boolean[]{false, true}) {
            level.setBlockAndUpdate(pos, state);
            // Use the actual recipe and both RNG outcomes without changing the world's random sequence.
            int seed = 0;
            while ((RandomSource.create(seed).nextInt(denominator) == 0) != success) seed++;
            var random = RandomSource.create(seed);
            helper.assertTrue(CatalysisGooBE.applyCatalysis(level, pos, Direction.UP, recipe, id, random), "No conversion");
            helper.assertTrue(!CatalysisGooBE.applyCatalysis(level, pos, Direction.UP, recipe, id, random), "Reused input");
            var result = level.getBlockState(pos);
            helper.assertTrue(success && !card ? result.is(JDTEBlocks.CREATIVE_ENERGY_CELL.get()) : result.isAir(),
                    "Incorrect block after infection of " + id);
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.5));
            helper.assertTrue(success && card ? drops.size() == 1 && drops.getFirst().getItem().is(JDTEItems.CREATIVE_UPGRADE.get())
                    && drops.getFirst().getItem().getCount() == 1 : drops.isEmpty(), "Incorrect drops for " + id);
        }
    }
}
