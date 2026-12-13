package com.jdte.gametest;

import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import com.jdte.JDTE;
import com.jdte.common.blockentities.CatalysisGooBE;
import com.jdte.common.blockentities.ExtendedGelGeneratorBE;
import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.common.blocks.CatalysisGooBlock;
import com.jdte.common.blocks.MineralCrystalClusterBlock;
import com.jdte.common.minerals.MineralCatalysisHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTETags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class RockmarrowGameTests {
    private static final BlockPos GOO = new BlockPos(1, 1, 1);
    private static final BlockPos SAMPLE = GOO.east();

    private RockmarrowGameTests() {
    }

    @GameTest(template = "solar_empty")
    public static void connectedMorphSwitches(GameTestHelper helper) {
        var open = com.jdte.common.blocks.PhaseBlock.OPEN;
        var first = new BlockPos(2, 1, 2);
        var middle = first.east();
        var last = middle.above();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var block : List.of(JDTEBlocks.PHASE_BLOCK.get(), JDTEBlocks.TIDE_GATE.get())) {
            for (var pos : List.of(first, middle, last, first.south().above())) helper.setBlock(pos, block);
            helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
            helper.assertTrue(helper.getBlockState(last).getValue(open)
                    && !helper.getBlockState(first.south().above()).getValue(open), "Face connections only");
            helper.setBlock(last.above(), Blocks.REDSTONE_BLOCK);
            helper.setBlock(first.west(), Blocks.AIR);
            helper.assertTrue(helper.getBlockState(first).getValue(open), "Second power source ignored");
            helper.setBlock(last.above(), Blocks.AIR);
            helper.assertTrue(!helper.getBlockState(first).getValue(open), "Power loss");
            var p = helper.absolutePos(middle);
            var hit = new BlockHitResult(Vec3.atCenterOf(p), Direction.NORTH, p, false);
            helper.getBlockState(middle).useWithoutItem(helper.getLevel(), player, hit);
            helper.setBlock(first.north(), Blocks.STONE);
            helper.assertTrue(helper.getBlockState(last).getValue(open) && helper.getBlockState(first).getValue(open),
                    "Manual opening lost to neighbor change");
            helper.getBlockState(middle).useWithoutItem(helper.getLevel(), player, hit);
            helper.assertTrue(!helper.getBlockState(last).getValue(open), "Manual closing");
            helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
            helper.setBlock(middle, Blocks.AIR);
            helper.assertTrue(helper.getBlockState(first).getValue(open) && !helper.getBlockState(last).getValue(open), "Split");
            helper.setBlock(first.west(), Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 180)
    public static void morphGooMakesSwitchablePassage(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(SAMPLE);
        helper.setBlock(GOO, JDTEBlocks.MORPH_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(SAMPLE, Blocks.TINTED_GLASS);
        helper.setBlock(GOO.west(), Blocks.DIAMOND_ORE);
        helper.startSequence().thenWaitUntil(() -> helper.assertBlockPresent(JDTEBlocks.PHASE_BLOCK.get(), SAMPLE))
                .thenExecute(() -> {
                    helper.assertTrue(!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(), "Solid by default");
                    helper.assertTrue(((CatalysisGooBE) helper.getBlockEntity(GOO)).getRemainingTimeFor(Direction.WEST) < 0,
                            "Morph goo should not mineralize ores");
                    helper.setBlock(SAMPLE.above(), Blocks.REDSTONE_BLOCK);
                    helper.assertTrue(level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(), "Powered passage");
                    helper.setBlock(SAMPLE.above(), Blocks.AIR);
                    helper.assertTrue(!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(), "Closes on power loss");
                }).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 240)
    public static void tideGateControlsLavaAndModdedFlow(GameTestHelper h) {
        var level = h.getLevel();
        var gate = JDTEBlocks.TIDE_GATE.get();
        var fluids = List.of(Blocks.LAVA, com.jdte.common.fluid.GooFluid.GLOW.block.get());
        var closed = gate.defaultBlockState();
        for (var fluid : BuiltInRegistries.FLUID) {
            h.assertTrue(!closed.canBeReplaced(fluid) && !gate.canPlaceLiquid(null, level, h.absolutePos(GOO), closed, fluid),
                    "Closed gate accepts " + fluid);
        }
        for (int i = 0; i < 2; i++) {
            int z = 2 + 3 * i;
            for (int x = 0; x < 7; x++) {
                h.setBlock(x, 0, z, Blocks.STONE);
                h.setBlock(x, 1, z - 1, Blocks.STONE);
                h.setBlock(x, 1, z + 1, Blocks.STONE);
            }
            h.setBlock(0, 1, z, Blocks.STONE);
            h.setBlock(6, 1, z, Blocks.STONE);
            h.setBlock(2, 1, z, gate);
            h.setBlock(1, 1, z, fluids.get(i));
        }
        h.startSequence().thenIdle(42).thenExecute(() -> {
            for (int z : new int[]{2, 5}) {
                h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, z));
                h.setBlock(2, 2, z, Blocks.REDSTONE_BLOCK);
            }
        }).thenIdle(75).thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                int z = 2 + 3 * i;
                h.assertBlockPresent(gate, new BlockPos(2, 1, z));
                h.assertBlockPresent(fluids.get(i), new BlockPos(3, 1, z));
                h.assertTrue(!h.getBlockState(new BlockPos(3, 1, z)).getFluidState().isSource(), "Duplicated source");
                if (i == 1) {
                    var host = h.absolutePos(new BlockPos(3, 0, z));
                    h.assertTrue(com.jdte.common.blocks.GlowCoating.at(level.getChunkAt(host), host) == 15,
                            "Glow effect lost through open gate");
                    h.setBlock(1, 1, z, Blocks.AIR);
                } else h.setBlock(2, 2, z, Blocks.AIR);
            }
        }).thenIdle(90).thenExecute(() -> {
            var host = h.absolutePos(new BlockPos(3, 0, 5));
            h.assertTrue(com.jdte.common.blocks.GlowCoating.at(level.getChunkAt(host), host) == 0, "Orphan downstream light");
            for (int z : new int[]{2, 5}) {
                h.assertBlockPresent(gate, new BlockPos(2, 1, z));
                h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, z));
            }
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 340)
    public static void tideGatePassesFlowAndDrainsWithoutLosingFrame(GameTestHelper helper) {
        var level = helper.getLevel();
        var gate = new BlockPos(3, 1, 3);
        var power = gate.above();
        var source = gate.west(2);
        var inlet = gate.west();
        var outlet = gate.east();
        var pos = helper.absolutePos(gate);
        var portal = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:portal_fluid_block"));
        var flowing = portal.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 1);
        helper.assertTrue(MineralCatalysisHelper.find(level, flowing, 0) == null, "Only convert sources");
        for (int x = 0; x < 7; x++) {
            helper.setBlock(x, 0, 3, Blocks.STONE);
            helper.setBlock(x, 1, 2, Blocks.STONE);
            helper.setBlock(x, 1, 4, Blocks.STONE);
        }
        helper.setBlock(inlet, Blocks.STONE);
        helper.setBlock(outlet, Blocks.STONE);
        helper.setBlock(power, JDTEBlocks.MORPH_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(gate, portal);
        helper.startSequence().thenWaitUntil(() -> helper.assertBlockPresent(JDTEBlocks.TIDE_GATE.get(), gate))
                .thenExecute(() -> {
                    helper.setBlock(power, Blocks.AIR);
                    helper.setBlock(inlet, Blocks.AIR);
                    helper.setBlock(outlet, Blocks.AIR);
                    helper.setBlock(source, Blocks.WATER);
                }).thenIdle(24).thenExecute(() -> {
                    helper.assertTrue(!level.getFluidState(pos.west()).isEmpty() && level.getFluidState(pos).isEmpty()
                            && level.getFluidState(pos.east()).isEmpty(), "Closed gate stops water");
                    helper.assertTrue(level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(), "Players can cross");
                    helper.setBlock(power, Blocks.REDSTONE_BLOCK);
                }).thenIdle(22).thenExecute(() -> {
                    helper.assertTrue(!level.getFluidState(pos.east()).isEmpty() && !level.getFluidState(pos).isSource(),
                            "Open gate passes flowing water without making a source");
                    helper.setBlock(power, Blocks.AIR);
                }).thenIdle(30).thenExecute(() -> {
                    helper.assertTrue(level.getFluidState(pos).isEmpty() && level.getFluidState(pos.east()).isEmpty(),
                            "Downstream flow should dry up");
                    helper.setBlock(power, Blocks.REDSTONE_BLOCK);
                }).thenIdle(20).thenExecute(() -> {
                    helper.assertTrue(!level.getFluidState(pos.east()).isEmpty(), "Gate reopens");
                    helper.setBlock(source, Blocks.AIR);
                }).thenIdle(38).thenExecute(() -> {
                    helper.assertBlockPresent(JDTEBlocks.TIDE_GATE.get(), gate);
                    helper.assertTrue(level.getFluidState(pos).isEmpty(), "Gate dries when upstream is removed");
                }).thenSucceed();
    }

    @GameTest(template = "solar_empty")
    public static void mineralBlocksRoundTrip(GameTestHelper helper) {
        var level = helper.getLevel();
        for (String metal : List.of("rockvein_iron", "ashbloom_gold", "starprism", "tide_etched_alloy")) {
            var ingot = BuiltInRegistries.ITEM.get(ResourceLocation.parse("jdte:" + metal + "_ingot"));
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("jdte:" + metal + "_block"));
            var grid = CraftingInput.of(3, 3, java.util.Collections.nCopies(9, ingot.getDefaultInstance()));
            var packed = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow()
                    .value().assemble(grid, level.registryAccess());
            helper.assertTrue(packed.is(block.asItem()) && packed.getCount() == 1, metal + " packing");
            var single = CraftingInput.of(1, 1, List.of(packed));
            var unpacked = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, single, level).orElseThrow()
                    .value().assemble(single, level.registryAccess());
            helper.assertTrue(unpacked.is(ingot) && unpacked.getCount() == 9, metal + " unpacking");
            helper.assertTrue(MineralCatalysisHelper.find(level, block.defaultBlockState(), 4) == null,
                    metal + " storage should not count as ore");
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 120)
    public static void dormantGooRequiresFoodAndSpreadsOnSixFaces(GameTestHelper helper) {
        helper.setBlock(GOO, JDTEBlocks.ROCKMARROW_GOO.get());
        helper.setBlock(SAMPLE, Blocks.COAL_ORE);
        helper.setBlock(GOO.west(), Blocks.IRON_ORE);
        var goo = (CatalysisGooBE) helper.getBlockEntity(GOO);
        var level = helper.getLevel();
        var pos = helper.absolutePos(GOO);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        var food = new ItemStack(Items.SUGAR, 2);
        var wrongFood = new ItemStack(Items.BLAZE_POWDER);
        helper.startSequence().thenIdle(40).thenExecute(() -> {
            var state = level.getBlockState(pos);
            helper.assertTrue(!state.getValue(GooBlock_Base.ALIVE) && goo.getRemainingTimeFor(Direction.EAST) == -1,
                    "A dormant goo should leave adjacent ore alone");
            state.useItemOn(wrongFood, level, player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(wrongFood.getCount() == 1 && !level.getBlockState(pos).getValue(GooBlock_Base.ALIVE),
                    "Food from a different tier should leave the goo dormant");
            state.useItemOn(food, level, player, InteractionHand.MAIN_HAND, hit);
            level.getBlockState(pos).useItemOn(food, level, player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(food.getCount() == 1 && level.getBlockState(pos).getValue(GooBlock_Base.ALIVE),
                    "One valid food should revive the goo and a second feeding should leave it unchanged");
        }).thenWaitUntil(() -> {
            var data = goo.getUpdateTag(level.registryAccess()).getCompound("conversions");
            helper.assertTrue(data.contains("east") && data.contains("west")
                            && goo.getRemainingTimeFor(Direction.EAST) < goo.getCraftingDuration(Direction.EAST),
                    "Both faces should sync conversion progress for JDT's spread renderer");
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 480)
    public static void rockmarrowCatalyzesFerricoreIntoSmeltableRockveinIron(GameTestHelper helper) {
        placeActiveGoo(helper);
        helper.setBlock(SAMPLE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:ferricore_block")));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get(), SAMPLE);
            var level = helper.getLevel();
            var pos = helper.absolutePos(SAMPLE);
            var drops = Block.getDrops(level.getBlockState(pos), level, pos, null, null,
                    new ItemStack(Items.STONE_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(JDTEItems.RAW_ROCKVEIN_IRON.get()),
                    "Catalyzed cluster should be mined with a stone pickaxe");
            var input = new SingleRecipeInput(drops.getFirst());
            var result = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .orElseThrow().value().assemble(input, level.registryAccess());
            helper.assertTrue(result.is(JDTEItems.ROCKVEIN_IRON_INGOT.get()) && result.getCount() == 1,
                    "Smelting raw iron should return one rockvein iron ingot");
            var sender = level.getRecipeManager().byKey(JDTE.id("basic_item_sender")).orElseThrow().value();
            helper.assertTrue(sender.getIngredients().stream().anyMatch(ingredient -> ingredient.test(result)),
                    "The basic item sender should use rockvein iron");
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 600)
    public static void embercalyxProducesAshbloomGold(GameTestHelper helper) {
        verifyTier(helper, JDTEBlocks.EMBERCALYX_GOO.get(), "blazegold_block",
                JDTEBlocks.RAW_ASHBLOOM_GOLD_CLUSTER.get(), new ItemStack(JDTEItems.ASHBLOOM_GOLD_INGOT.get()),
                JDTEItems.ROCKVEIN_IRON_INGOT.get().getDefaultInstance(), "advanced_item_sender", Blocks.GOLD_ORE);
    }

    @GameTest(template = "solar_empty", timeoutTicks = 700)
    public static void starpendantProducesStarprismAndCultivatesDiamond(GameTestHelper helper) {
        verifyTier(helper, JDTEBlocks.STARPENDANT_GOO.get(), "celestigem_block",
                JDTEBlocks.RAW_STARPRISM_CLUSTER.get(), new ItemStack(JDTEItems.STARPRISM_INGOT.get()),
                JDTEItems.ASHBLOOM_GOLD_INGOT.get().getDefaultInstance(), "extended_item_sender",
                Blocks.DEEPSLATE_DIAMOND_ORE);
    }

    @GameTest(template = "solar_empty", timeoutTicks = 800)
    public static void dusktideProducesTideEtchedAlloy(GameTestHelper helper) {
        verifyTier(helper, JDTEBlocks.DUSKTIDE_GOO.get(), "eclipsealloy_block",
                JDTEBlocks.RAW_TIDE_ETCHED_ALLOY_CLUSTER.get(), new ItemStack(JDTEItems.TIDE_ETCHED_ALLOY_INGOT.get()),
                JDTEItems.STARPRISM_INGOT.get().getDefaultInstance(), "ultimate_capacity_upgrade",
                Blocks.ANCIENT_DEBRIS);
    }

    @GameTest(template = "solar_empty", timeoutTicks = 2700)
    public static void dusktideCultivatesModdedOsmium(GameTestHelper helper) {
        var level = helper.getLevel();
        var osmium = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("mekanism:osmium_ore"));
        if (osmium.isEmpty()) {
            helper.succeed();
            return;
        }
        Block ore = osmium.orElseThrow();
        helper.assertTrue(MineralCatalysisHelper.find(level, ore.defaultBlockState(), 3) == null,
                "Starpendant Goo should leave undeclared modded ore to Dusktide Goo");
        helper.assertTrue(MineralCatalysisHelper.find(level, Blocks.GRAVEL.defaultBlockState(), 4) == null,
                "Vanilla gravel features should not be treated as ores");
        helper.setBlock(GOO, JDTEBlocks.DUSKTIDE_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(SAMPLE, ore);
        for (Direction side : Direction.values()) {
            if (side != Direction.WEST && side != Direction.UP) {
                helper.setBlock(SAMPLE.relative(side), Blocks.STONE);
            }
        }
        BlockPos crystalPos = SAMPLE.above();
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), SAMPLE);
            var growing = level.getBlockState(helper.absolutePos(SAMPLE));
            for (int trial = 0; trial < 80; trial++) growing.randomTick(level, helper.absolutePos(SAMPLE), level.random);
            helper.assertBlockPresent(JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get(), crystalPos);
            var growth = (MineralGrowthBE) helper.getBlockEntity(crystalPos);
            var state = growth.getBlockState();
            helper.assertTrue(growth.sourceBlock() == ore && state.getValue(MineralCrystalClusterBlock.AGE) == 2,
                    "A mature modded crystal should keep its ore source");
            var pickaxe = Items.DIAMOND_PICKAXE.getDefaultInstance();
            pickaxe.enchant(level.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
            var drops = Block.getDrops(state, level, growth.getBlockPos(), growth, null, pickaxe);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ore.asItem()),
                    "Silk Touch should recover the actual Mekanism ore");
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 720)
    public static void higherGooRaisesLowerGooAndRunsInExtendedGenerator(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(GOO, JDTEBlocks.EMBERCALYX_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(SAMPLE, JDTEBlocks.ROCKMARROW_GOO.get());
        var machinePos = GOO.above();
        helper.setBlock(machinePos, JDTEBlocks.EXTENDED_GEL_GENERATOR.get());
        var machine = (ExtendedGelGeneratorBE) helper.getBlockEntity(machinePos);
        var slots = machine.getMachineHandler();
        helper.assertTrue(slots.insertItem(0, JDTEItems.EMBERCALYX_GOO.get().getDefaultInstance(), false).isEmpty(), "Extended gel slot accepts mineral goo");
        slots.setStackInSlot(1, new ItemStack(Items.NETHER_WART, 64));
        slots.setStackInSlot(2, new ItemStack(Blocks.GOLD_ORE));
        machine.getEnergyStorage().receiveEnergy(100000, false);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.EMBERCALYX_GOO.get(), SAMPLE);
            for (int i = machine.outputStart(); i < slots.getSlots(); i++) {
                var stack = slots.getStackInSlot(i);
                if (stack.is(JDTEBlocks.MINERAL_MOTHER_ROCK.get().asItem())
                        && ResourceLocation.withDefaultNamespace("gold_ore").equals(stack.get(JDTEDataComponents.MINERAL_SOURCE.get()))) return;
            }
            helper.fail("The extended generator should produce an imprinted gold mother rock");
        });
    }

    private static void verifyTier(GameTestHelper helper, CatalysisGooBlock goo, String jdtBlock, Block cluster,
                                   ItemStack ingot, ItemStack previousIngot, String machine, Block ore) {
        var level = helper.getLevel();
        BlockPos orePos = GOO.west();
        helper.setBlock(GOO, goo.defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
        helper.setBlock(SAMPLE, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("justdirethings", jdtBlock)));
        helper.setBlock(orePos, ore);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(cluster, SAMPLE);
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), orePos);
            var mother = (MineralGrowthBE) helper.getBlockEntity(orePos);
            helper.assertTrue(mother.sourceBlock() == ore, "Ore conversion should retain the original ore");
            var pos = helper.absolutePos(SAMPLE);
            var drops = Block.getDrops(level.getBlockState(pos), level, pos, null, null, Items.IRON_PICKAXE.getDefaultInstance());
            helper.assertTrue(drops.size() == 1 && BuiltInRegistries.ITEM.getKey(drops.getFirst().getItem()).getPath().equals(BuiltInRegistries.BLOCK.getKey(cluster).getPath().replace("_cluster", "")) && drops.getFirst().getCount() >= 3 && drops.getFirst().getCount() <= 4, "Mine the fixed cluster");
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, new SingleRecipeInput(drops.getFirst()), level)
                    .orElseThrow().value();
            var result = recipe.getResultItem(level.registryAccess());
            helper.assertTrue(result.is(ingot.getItem()) && result.getCount() == 1, "Each raw mineral should smelt into one ingot");
            var gooId = BuiltInRegistries.BLOCK.getKey(goo);
            var gooRecipe = level.getRecipeManager().byKey(gooId).orElseThrow().value();
            helper.assertTrue(gooRecipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(previousIngot)),
                    "This tier should use ingots produced by the previous tier");
            var machineRecipe = level.getRecipeManager().byKey(JDTE.id(machine)).orElseThrow().value();
            helper.assertTrue(machineRecipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(ingot)),
                    "This tier's ingots should be used in the matching machine or upgrade");
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 1000)
    public static void motherRockGrowsOreAndPreservesItsSample(GameTestHelper helper) {
        BlockPos crystalPos = SAMPLE.above();
        placeActiveGoo(helper);
        helper.setBlock(SAMPLE, Blocks.DEEPSLATE_IRON_ORE);
        for (Direction side : Direction.values()) {
            if (side != Direction.WEST && side != Direction.UP) {
                helper.setBlock(SAMPLE.relative(side), Blocks.STONE);
            }
        }
        var level = helper.getLevel();
        BlockPos motherWorldPos = helper.absolutePos(SAMPLE);
        BlockPos crystalWorldPos = helper.absolutePos(crystalPos);
        ResourceLocation expectedSource = BuiltInRegistries.BLOCK.getKey(Blocks.DEEPSLATE_IRON_ORE);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), SAMPLE);
            var growing = level.getBlockState(helper.absolutePos(SAMPLE));
            for (int trial = 0; trial < 80; trial++) growing.randomTick(level, helper.absolutePos(SAMPLE), level.random);
            helper.assertBlockPresent(JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get(), crystalPos);
            var state = level.getBlockState(crystalWorldPos);
            helper.assertTrue(state.getValue(MineralCrystalClusterBlock.AGE) == MineralCrystalClusterBlock.MATURE_AGE,
                    "The exposed face should grow a mature crystal");
        }).thenExecute(() -> {
            var mother = (MineralGrowthBE) helper.getBlockEntity(SAMPLE);
            var crystal = (MineralGrowthBE) helper.getBlockEntity(crystalPos);
            var motherState = mother.getBlockState();
            var crystalState = crystal.getBlockState();
            helper.assertTrue(motherState.is(JDTETags.CRYSTAL_INCUBATOR_BUDDING_BLOCKS)
                            && crystalState.is(JDTETags.CRYSTAL_INCUBATOR_HARVESTABLE_CRYSTALS),
                    "The incubator should recognize both mineral growth blocks");
            helper.assertTrue(expectedSource.equals(mother.source()) && expectedSource.equals(crystal.source()),
                    "The mother and its crystal should record the original deepslate ore");

            var stonePickaxe = new ItemStack(Items.STONE_PICKAXE);
            var oreDrops = Block.getDrops(crystalState, level, crystalWorldPos, crystal, null, stonePickaxe);
            helper.assertTrue(oreDrops.size() == 1 && oreDrops.getFirst().is(Items.RAW_IRON),
                    "A mature iron crystal should drop raw iron");
            var silkPickaxe = new ItemStack(Items.IRON_PICKAXE);
            silkPickaxe.enchant(level.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
            var silkDrops = Block.getDrops(crystalState, level, crystalWorldPos, crystal, null, silkPickaxe);
            helper.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(Items.DEEPSLATE_IRON_ORE),
                    "Silk Touch should preserve the source ore variant");

            var motherTag = mother.saveWithFullMetadata(level.registryAccess());
            var restored = (MineralGrowthBE) BlockEntity.loadStatic(motherWorldPos, motherState, motherTag, level.registryAccess());
            helper.assertTrue(restored != null && expectedSource.equals(restored.source()),
                    "The mother rock should restore the sample from its saved data");
            var motherDrops = Block.getDrops(motherState, level, motherWorldPos, mother, null, stonePickaxe);
            helper.assertTrue(motherDrops.size() == 1
                            && expectedSource.equals(motherDrops.getFirst().get(JDTEDataComponents.MINERAL_SOURCE.get())),
                    "Mining the mother rock should preserve its sample on the item");

            helper.setBlock(crystalPos, Blocks.AIR);
            for (int trial = 0; trial < 2000 && level.isEmptyBlock(crystalWorldPos); trial++)
                motherState.randomTick(level, motherWorldPos, level.random);
            helper.assertBlockPresent(JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get(), crystalPos);
            var bud = (MineralGrowthBE) helper.getBlockEntity(crystalPos);
            var budDrops = Block.getDrops(bud.getBlockState(), level, crystalWorldPos, bud, null, stonePickaxe);
            helper.assertTrue(budDrops.isEmpty(), "A new bud should not produce ore");
            var budState = bud.getBlockState();
            for (int trial = 0; trial < 2000 && level.getBlockState(crystalWorldPos).getValue(MineralCrystalClusterBlock.AGE) == 0; trial++)
                motherState.randomTick(level, motherWorldPos, level.random);
            var growing = level.getBlockState(crystalWorldPos);
            helper.assertTrue(growing.getValue(MineralCrystalClusterBlock.AGE) == 1
                            && growing.getValue(MineralCrystalClusterBlock.FACING) == Direction.UP
                            && growing.getShape(level, crystalWorldPos).bounds().maxY
                            > budState.getShape(level, crystalWorldPos).bounds().maxY,
                    "The middle stage should keep its attachment face and grow a larger mineral cluster");

            helper.setBlock(SAMPLE, Blocks.AIR);
            ItemStack motherStack = motherDrops.getFirst();
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, motherStack);
            BlockPos support = motherWorldPos.below();
            var hit = new BlockHitResult(Vec3.atCenterOf(support).add(0, 0.5, 0),
                    Direction.UP, support, false);
            motherStack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertBlockPresent(JDTEBlocks.MINERAL_MOTHER_ROCK.get(), SAMPLE);
            var replacedMother = (MineralGrowthBE) helper.getBlockEntity(SAMPLE);
            helper.assertTrue(expectedSource.equals(replacedMother.source()),
                    "Placing the harvested mother rock should restore its sample");
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 140)
    public static void removingCatalysisRecipeCancelsInFlightConversion(GameTestHelper helper) {
        placeActiveGoo(helper);
        helper.setBlock(SAMPLE, Blocks.IRON_ORE);
        var level = helper.getLevel();
        var goo = (CatalysisGooBE) helper.getBlockEntity(GOO);
        helper.startSequence().thenWaitUntil(() -> {
            var work = goo.saveWithoutMetadata(level.registryAccess()).getCompound("conversions");
            helper.assertTrue(work.contains("east") && Math.floorMod(level.getGameTime() + goo.getBlockPos().asLong(), 20) == 0,
                    "The iron conversion should be active at a gel tick");
        }).thenExecute(() -> {
            var recipes = level.getRecipeManager();
            var previous = List.copyOf(recipes.getRecipes());
            try {
                ResourceLocation removedRecipe = JDTE.id("gel_catalysis/iron_ore");
                recipes.replaceRecipes(previous.stream()
                        .filter(holder -> !holder.id().equals(removedRecipe))
                        .toList());
                goo.tick(level);
                var work = goo.saveWithoutMetadata(level.registryAccess()).getCompound("conversions");
                helper.assertTrue(!work.contains("east"), "A removed recipe must clear active progress");
                helper.assertBlockPresent(Blocks.IRON_ORE, SAMPLE);
            } finally {
                recipes.replaceRecipes(previous);
            }
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty")
    public static void missingMineralSourcePersistsAndStaysInactive(GameTestHelper helper) {
        helper.setBlock(GOO, JDTEBlocks.MINERAL_MOTHER_ROCK.get());
        var level = helper.getLevel();
        var worldPos = helper.absolutePos(GOO);
        var mother = (MineralGrowthBE) helper.getBlockEntity(GOO);
        var missing = ResourceLocation.parse("missing_ore_mod:old_ore");
        mother.setSource(missing);
        var state = mother.getBlockState();
        state.randomTick(level, worldPos, level.random);
        for (Direction side : Direction.values()) {
            helper.assertBlockNotPresent(JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get(), GOO.relative(side));
        }
        var tag = mother.saveWithFullMetadata(level.registryAccess());
        var restored = (MineralGrowthBE) BlockEntity.loadStatic(worldPos, state, tag, level.registryAccess());
        helper.assertTrue(restored != null && missing.equals(restored.source()) && restored.sourceBlock() == null,
                "An unavailable ore should retain its registry ID across saving and loading");
        helper.succeed();
    }

    private static void placeActiveGoo(GameTestHelper helper) {
        helper.setBlock(GOO, JDTEBlocks.ROCKMARROW_GOO.get().defaultBlockState().setValue(GooBlock_Base.ALIVE, true));
    }
}
