package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.blockentities.GooControllerBE;
import com.jdte.common.blockentities.GooRoute;
import com.jdte.common.blockentities.GooWire;
import com.jdte.common.blockentities.GooFilter;
import com.jdte.common.blockentities.GooRoute.Distribution;
import com.jdte.common.blockentities.GooRoute.Port;
import com.jdte.common.blocks.GooCoating;
import com.jdte.common.integrations.SophisticatedGooIntegration;
import com.jdte.setup.JDTEBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class GooNetworkGameTests {
    @GameTest(template = "solar_empty")
    public static void signalModes(GameTestHelper helper) {
        var core = setup(helper);
        core.signal(GooControllerBE.Signal.HIGH);
        helper.assertTrue(!core.isActive(), "High mode ran without signal");
        helper.setBlock(CORE.west(), Blocks.REDSTONE_BLOCK);
        core.signal(GooControllerBE.Signal.HIGH);
        helper.assertTrue(core.isActive(), "High mode blocked");
        core.signal(GooControllerBE.Signal.LOW);
        helper.assertTrue(!core.isActive(), "Low mode ignored signal");
        core.signal(GooControllerBE.Signal.IGNORE);
        helper.assertTrue(core.isActive(), "Ignore mode blocked");
        core.signal(GooControllerBE.Signal.STOP);
        helper.assertTrue(!core.isActive(), "Stop mode ran");
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void directChemicalSelection(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        ChemicalTest.run(helper);
    }

    private static final class ChemicalTest {
        static void run(GameTestHelper helper) {
            helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
            var tank = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank"));
            var source = helper.absolutePos(CORE.east());
            var dest = helper.absolutePos(CORE.east(2));
            var level = helper.getLevel();
            for (var pos : List.of(source,dest)) {
                level.setBlockAndUpdate(pos,tank.defaultBlockState());
                level.getBlockEntity(pos).applyComponentsFromItemStack(new ItemStack(tank));
                GooCoating.paint(level.getChunkAt(pos),List.of(pos),false);
            }
            var a = ((mekanism.common.tile.TileEntityChemicalTank)level.getBlockEntity(source)).getChemicalTank();
            var b = ((mekanism.common.tile.TileEntityChemicalTank)level.getBlockEntity(dest)).getChemicalTank();
            var id=ResourceLocation.parse("mekanism:oxygen");
            a.setStack(new mekanism.api.chemical.ChemicalStack(mekanism.api.MekanismAPI.CHEMICAL_REGISTRY.getHolder(id).orElseThrow(),1000));
            var core = (GooControllerBE) helper.getBlockEntity(CORE);
            core.tick(level);
            var wrong = new GooWire(source,dest,GooRoute.Medium.CHEMICAL,null,null,
                    GooFilter.resource(ResourceLocation.parse("mekanism:hydrogen")));
            helper.assertTrue(core.wire(core.revision(), List.of(wrong),false),"Hydrogen filter rejected");
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(a.getStored()==1000 && b.isEmpty(),"Oxygen leaked");
                var row=core.rows().stream().filter(r -> r.pos().equals(source)).findFirst().orElseThrow();
                helper.assertTrue(row.profile().samples().stream().anyMatch(m -> m.id().equals(id)), "Oxygen not detected");
                var wire=new GooWire(source,dest,GooRoute.Medium.CHEMICAL,null,null,GooFilter.resource(id));
                helper.assertTrue(core.wire(core.revision(),List.of(wire),false),"Oxygen filter rejected");
            });
            helper.runAfterDelay(18, () -> {
                helper.assertTrue(a.isEmpty() && b.getStored()==1000,"Filtered oxygen not delivered");
                helper.succeed();
            });
        }
    }

    @GameTest(template = "solar_empty")
    public static void directFluidSelection(GameTestHelper helper) {
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        helper.setBlock(CORE.east(), JDTEBlocks.ADVANCED_FLUID_SENDER.get());
        helper.setBlock(CORE.east(2), JDTEBlocks.ADVANCED_FLUID_RECEIVER.get());
        var source = helper.absolutePos(CORE.east());
        var dest = helper.absolutePos(CORE.east(2));
        var level = helper.getLevel();
        for (var pos : List.of(source,dest)) GooCoating.paint(level.getChunkAt(pos),List.of(pos),false);
        var a = level.getCapability(Capabilities.FluidHandler.BLOCK,source,Direction.NORTH);
        var b = level.getCapability(Capabilities.FluidHandler.BLOCK,dest,Direction.NORTH);
        a.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        core.tick(level);
        var lava = new GooWire(source,dest,GooRoute.Medium.FLUID,null,null,
                GooFilter.resource(ResourceLocation.withDefaultNamespace("lava")));
        helper.assertTrue(core.wire(core.revision(),List.of(lava),false),"Reject lava rule");
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(a.getFluidInTank(0).getAmount()==1000 && b.getFluidInTank(0).isEmpty(),"Water leaked");
            var water = new GooWire(source,dest,GooRoute.Medium.FLUID,null,null,
                    GooFilter.resource(ResourceLocation.withDefaultNamespace("water")));
            helper.assertTrue(core.wire(core.revision(),List.of(water),false),"Reject water rule");
        });
        helper.runAfterDelay(18, () -> {
            helper.assertTrue(b.getFluidInTank(0).getAmount()==1000 && a.getFluidInTank(0).isEmpty(),"No water delivered");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void directMaterialSplit(GameTestHelper helper) {
        var core = setup(helper);
        var barrel = helper.absolutePos(CORE.east());
        var furnace = helper.absolutePos(CORE.east(3));
        var chest = helper.absolutePos(CORE.east(4));
        var ore = new GooWire(barrel, furnace, GooRoute.Medium.ITEM, null, Direction.UP,
                List.of(BuiltInRegistries.ITEM.getKey(Items.RAW_IRON)));
        var fuel = new GooWire(barrel, chest, GooRoute.Medium.ITEM, null, null,
                List.of(BuiltInRegistries.ITEM.getKey(Items.COAL), BuiltInRegistries.ITEM.getKey(Items.CHARCOAL)));
        var invalid = new GooWire(barrel, chest, GooRoute.Medium.ENERGY, null, null, List.of());
        helper.assertTrue(!core.wire(core.revision(), List.of(ore, invalid), false) && core.wires().isEmpty(), "Partial batch");
        helper.assertTrue(core.wire(core.revision(), List.of(ore, fuel), false), "Wire creation failed");
        var source = (Container) helper.getBlockEntity(CORE.east());
        source.setItem(0, new ItemStack(Items.COAL, 12));
        source.setItem(1, new ItemStack(Items.RAW_IRON, 9));
        source.setItem(2, new ItemStack(Items.STONE, 7));
        source.setItem(3, new ItemStack(Items.CHARCOAL, 4));
        helper.runAfterDelay(15, () -> {
            var target = (Container) helper.getBlockEntity(CORE.east(4));
            var smelter = (Container) helper.getBlockEntity(CORE.east(3));
            helper.assertTrue(target.countItem(Items.COAL) == 12 && target.countItem(Items.CHARCOAL) == 4
                    && smelter.countItem(Items.RAW_IRON) == 9 && source.countItem(Items.STONE) == 7, "Misrouted material");
            helper.assertTrue(core.wire(core.revision(), List.of(fuel), true) && core.wires().equals(List.of(ore)), "Wrong disconnect");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void mixedFilters(GameTestHelper helper) {
        var core = setup(helper);
        var oak = BuiltInRegistries.ITEM.getKey(Items.OAK_LOG);
        var logs = new GooFilter.Rule(GooFilter.Kind.TAG, oak, ResourceLocation.parse("minecraft:logs"));
        var mod = new GooFilter.Rule(GooFilter.Kind.MOD, oak, null);
        var blacklist = new GooFilter(true, List.of(mod));
        helper.assertTrue(!blacklist.accepts(Items.COAL) && blacklist.accepts(JDTEBlocks.GOO_CONTROLLER.get().asItem()), "Mod deny list");
        var full = GooFilter.exact(BuiltInRegistries.ITEM.keySet().stream().filter(id -> BuiltInRegistries.ITEM.get(id) != Items.AIR)
                .limit(36).toList());
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST.withRules(full), SECOND.withRules(blacklist));
        helper.assertTrue(route.valid() && route.equals(GooRoute.load(route.save())), "Full filter round trip");
        var old = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, GooRoute.OFF).save();
        old.getCompound("input").putString("item", oak.toString());
        helper.assertTrue(GooRoute.load(old).input().rules().accepts(Items.OAK_LOG)
                && !GooRoute.load(old).input().rules().accepts(Items.COAL), "Legacy port");
        var iron = new GooFilter.Rule(GooFilter.Kind.ITEM, BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT), null);
        set(helper, core, 1, GooRoute.OFF, FIRST.withRules(new GooFilter(true, List.of(iron))));
        set(helper, core, 4, FIRST.withRules(new GooFilter(false, List.of(logs, iron))), GooRoute.OFF);
        var source = (Container) helper.getBlockEntity(CORE.east());
        source.setItem(0, new ItemStack(Items.BIRCH_LOG, 16));
        source.setItem(1, new ItemStack(Items.IRON_INGOT, 3));
        source.setItem(2, new ItemStack(Items.STONE, 7));
        helper.runAfterDelay(15, () -> {
            var target = (Container) helper.getBlockEntity(CORE.east(4));
            helper.assertTrue(target.countItem(Items.BIRCH_LOG) == 16 && source.countItem(Items.IRON_INGOT) == 3
                    && source.countItem(Items.STONE) == 7, "Mixed filtering");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void removeAndRestoreNode(GameTestHelper helper) {
        var core = setup(helper);
        var pos = helper.absolutePos(CORE.east());
        var target = helper.absolutePos(CORE.east(4));
        var wire = new GooWire(pos, target, GooRoute.Medium.ITEM, null, null, List.of());
        helper.assertTrue(core.wire(core.revision(), List.of(wire), false), "Link failed");
        helper.assertTrue(core.toggleNodes(core.revision(), List.of(pos), false), "Remove failed");
        var barrel = (Container) helper.getBlockEntity(CORE.east());
        barrel.setItem(0, new ItemStack(Items.COAL, 16));
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(core.rows().size() == 2 && core.wires().isEmpty()
                    && barrel.countItem(Items.COAL) == 16, "Removed node still active");
            helper.assertTrue(core.toggleNodes(core.revision(), List.of(pos), true), "Restore failed");
        });
        helper.runAfterDelay(12, () -> {
            var chest = (Container) helper.getBlockEntity(CORE.east(4));
            helper.assertTrue(core.wires().equals(List.of(wire)) && chest.countItem(Items.COAL) == 16, "Link not restored");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void pasteNodeSettings(GameTestHelper helper) {
        var core = setup(helper);
        var barrel = helper.absolutePos(CORE.east());
        var furnace = helper.absolutePos(CORE.east(3));
        var chest = helper.absolutePos(CORE.east(4));
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, SECOND, Distribution.EVEN, 4, 2);
        helper.assertTrue(core.configure(core.revision(), List.of(barrel), route, false), "Source settings");
        var link = new GooWire(barrel, furnace, GooRoute.Medium.ITEM, null, Direction.UP,
                List.of(BuiltInRegistries.ITEM.getKey(Items.RAW_IRON)));
        helper.assertTrue(core.wire(core.revision(), List.of(link), false), "Source link");
        int expected = core.revision();
        helper.assertTrue(!core.pasteNodes(expected, barrel, List.of(chest), p -> !p.equals(furnace))
                && core.revision() == expected && core.wires().size() == 1, "Partial or unauthorized paste");
        helper.assertTrue(core.pasteNodes(expected, barrel, List.of(chest), p -> true), "Paste failed");
        helper.assertTrue(core.rows().stream().anyMatch(r -> r.pos().equals(chest) && r.route().equals(route))
                && core.wires().contains(new GooWire(chest, furnace, link.medium(), null, Direction.UP, link.filter())),
                "Lost settings or filter");
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void sharedWireFilter(GameTestHelper helper) {
        var core = setup(helper);
        var pos = helper.absolutePos(CORE.east());
        var furnace = helper.absolutePos(CORE.east(3));
        var chest = helper.absolutePos(CORE.east(4));
        var filter = GooFilter.exact(List.of(BuiltInRegistries.ITEM.getKey(Items.COAL)));
        var a = new GooWire(pos, furnace, GooRoute.Medium.ITEM, null, null, filter);
        var b = new GooWire(pos, chest, GooRoute.Medium.ITEM, null, null, filter);
        helper.assertTrue(core.wire(core.revision(), List.of(a, b), false, true), "Group failed");
        int id = core.wires().getFirst().group();
        helper.assertTrue(id > 0 && core.wires().getLast().group() == id, "Separate filters");
        var saved = core.saveWithoutMetadata(helper.getLevel().registryAccess());
        core.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(core.wires().getFirst().group() == id && core.wires().getLast().filter().equals(filter), "Reload");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(core.wire(core.revision(), List.of(a), true), "Branch deletion");
            helper.assertTrue(core.wires().size() == 1 && core.wires().getFirst().samePair(b), "Wrong branch");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void ejectedItems(GameTestHelper helper) {
        var core = setup(helper);
        var level = helper.getLevel();
        var pos = helper.absolutePos(CORE.east());
        var chest = (Container) helper.getBlockEntity(CORE.east(4));
        var wire = new GooWire(pos, helper.absolutePos(CORE.east(4)), GooRoute.Medium.ITEM,
                Direction.UP, null, List.of(BuiltInRegistries.ITEM.getKey(Items.OAK_PLANKS)));
        helper.assertTrue(core.wire(core.revision(), List.of(wire), false), "Missing ejection route");
        helper.runAfterDelay(5, () -> {
            core.tick(level);
            helper.assertTrue(core.ejectionTarget(level, pos, Direction.DOWN) == null, "Wrong exit");
            var port = core.ejectionTarget(level, pos, Direction.UP);
            helper.assertTrue(port != null, "No ejection port");
            var offered = new ItemStack(Items.OAK_PLANKS, 16);
            for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
            chest.setItem(0, new ItemStack(Items.OAK_PLANKS, 60));
            helper.assertTrue(port.insertItem(0, new ItemStack(Items.COAL), false).is(Items.COAL), "Ignored filter");
            port.insertItem(0, offered, true);
            helper.assertTrue(chest.countItem(Items.OAK_PLANKS) == 60, "Simulated insertion mutated stock");
            helper.assertTrue(port.insertItem(0, offered, false).getCount() == 12 && offered.getCount() == 16
                    && chest.countItem(Items.OAK_PLANKS) == 64, "Wrong ejection remainder");
            helper.assertTrue(port.insertItem(0, offered, false).getCount() == 16, "Full destination accepted items");
            chest.clearContent();
            core.signal(GooControllerBE.Signal.STOP);
            helper.assertTrue(port.insertItem(0, offered, false).getCount() == 16 && chest.isEmpty(), "Ignored redstone");
            core.signal(GooControllerBE.Signal.IGNORE);
            helper.assertTrue(core.wire(core.revision(), List.of(wire), true), "Failed to disconnect");
            helper.assertTrue(port.insertItem(0, offered, false).getCount() == 16 && chest.isEmpty(), "Stale route");
            helper.succeed();
        });
    }

    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final Port FIRST = new Port(1, null, null);
    private static final Port SECOND = new Port(2, null, null);

    private static GooControllerBE setup(GameTestHelper helper) {
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        helper.setBlock(CORE.east(), Blocks.BARREL);
        helper.setBlock(CORE.east(2), Blocks.STONE);
        helper.setBlock(CORE.east(3), Blocks.FURNACE);
        helper.setBlock(CORE.east(4), Blocks.CHEST);
        for (int i = 1; i <= 4; i++) {
            var pos = helper.absolutePos(CORE.east(i));
            GooCoating.paint(helper.getLevel().getChunkAt(pos), List.of(pos), false);
        }
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        core.tick(helper.getLevel());
        helper.assertTrue(core.rows().size() == 3 && core.size() == 5, "Expected three devices and a bridge");
        return core;
    }

    private static void set(GameTestHelper helper, GooControllerBE core, int offset, Port in, Port out) {
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, in, out);
        helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(offset))), route, false), "Rejected valid port");
    }

    @GameTest(template = "solar_empty")
    public static void maintainIngredients(GameTestHelper helper) {
        var core = setup(helper);
        var source = (Container) helper.getBlockEntity(CORE.east());
        var target = (Container) helper.getBlockEntity(CORE.east(4));
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        source.setItem(1, new ItemStack(Items.COAL, 64));
        source.setItem(2, new ItemStack(Items.STONE, 64));
        target.setItem(4, new ItemStack(Items.IRON_INGOT, 5));
        set(helper, core, 1, GooRoute.OFF, FIRST);
        var plan = new GooRoute.Stock(java.util.Map.of(BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT), 3,
                BuiltInRegistries.ITEM.getKey(Items.COAL), 2), 4);
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, GooRoute.OFF, Distribution.EVEN, 0, 0,
                GooRoute.CLOSED, GooRoute.CLOSED, GooRoute.CLOSED, plan);
        helper.assertTrue(route.equals(GooRoute.load(route.save())), "Lost recipe on reload");
        helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(4))), route, false), "Invalid plan");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(target.countItem(Items.IRON_INGOT) == 12 && target.countItem(Items.COAL) == 8, "Wrong ratio");
            target.setItem(4, ItemStack.EMPTY);
        });
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(target.countItem(Items.IRON_INGOT) == 12 && target.countItem(Items.COAL) == 8
                    && target.countItem(Items.STONE) == 0 && source.countItem(Items.COAL) == 56, "Bad restock");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void directStockAndHubSettings(GameTestHelper helper) {
        var core = setup(helper);
        var source = (Container) helper.getBlockEntity(CORE.east());
        var target = (Container) helper.getBlockEntity(CORE.east(4));
        var a = helper.absolutePos(CORE.east());
        var b = helper.absolutePos(CORE.east(4));
        var item = GooRoute.Medium.ITEM;
        helper.assertTrue(core.changeChannel(core.revision(), List.of(a, b), item, 1, 2), "Cannot create hub");
        helper.assertTrue(core.tune(core.revision(), List.of(a), GooControllerBE.Tune.DISTRIBUTION,
                Distribution.EVEN.ordinal()), "Cannot tune sender");
        var sender = core.rows().stream().filter(r -> r.pos().equals(a)).findFirst().orElseThrow().route();
        helper.assertTrue(sender.logistics() && sender.output().channel() == 2 && sender.distribution() == Distribution.EVEN,
                "Changing policy lost hub membership");
        helper.assertTrue(core.changeChannel(core.revision(), List.of(a, b), item, 1, 0), "Cannot detach hub");
        var coal = BuiltInRegistries.ITEM.getKey(Items.COAL);
        var iron = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        var stock = new GooRoute.Stock(java.util.Map.of(iron, 3, coal, 2), 4);
        helper.assertTrue(core.configure(core.revision(), List.of(b), GooRoute.DEFAULT.withStock(stock), false), "Stock rejected");
        var link = new GooWire(a, b, item, null, null, List.of(coal));
        helper.assertTrue(core.wire(core.revision(), List.of(link), false), "Direct link rejected");
        source.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        source.setItem(1, new ItemStack(Items.COAL, 64));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(target.countItem(Items.COAL) == 8 && target.countItem(Items.IRON_INGOT) == 0,
                    "Direct delivery must respect both filter and stock");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 180)
    public static void distributionPolicies(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        for (int i = 1; i <= 4; i++) {
            var pos = CORE.east(i);
            helper.setBlock(pos, Blocks.BARREL);
            var abs = helper.absolutePos(pos);
            GooCoating.paint(level.getChunkAt(abs), List.of(abs), false);
        }
        core.tick(level);
        var source = (Container) helper.getBlockEntity(CORE.east());
        var near = (Container) helper.getBlockEntity(CORE.east(2));
        var far = (Container) helper.getBlockEntity(CORE.east(3));
        var full = (Container) helper.getBlockEntity(CORE.east(4));
        for (int i = 0; i < full.getContainerSize(); i++) full.setItem(i, new ItemStack(Items.STONE, 64));
        for (int i = 2; i <= 4; i++) {
            var input = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, GooRoute.OFF, Distribution.ROUND_ROBIN, i, 5 - i);
            helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(i))), input, false), "Invalid rank");
        }
        var legacy = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, SECOND).save();
        legacy.remove("distribution");
        helper.assertTrue(GooRoute.load(legacy).distribution() == Distribution.ROUND_ROBIN, "Old routes lost round robin");
        for (var policy : Distribution.values()) {
            int start = 2 + policy.ordinal() * 20;
            helper.runAfterDelay(start, () -> {
                near.clearContent();
                far.clearContent();
                var route = new GooRoute(GooRoute.Mode.LOGISTICS, GooRoute.OFF, FIRST, policy, -5, 4);
                helper.assertTrue(route.equals(GooRoute.load(route.save())), "Route failed to round trip");
                helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east())), route, false), "Route rejected");
                source.setItem(0, new ItemStack(Items.COAL, 48));
                if (policy == Distribution.ROUND_ROBIN) source.setItem(1, new ItemStack(Items.COAL, 48));
                if (policy == Distribution.BALANCE) near.setItem(2, new ItemStack(Items.COAL, 20));
                if (policy == Distribution.NEAREST) {
                    for (int i = 0; i < 26; i++) near.setItem(i, new ItemStack(Items.STONE, 64));
                }
            });
            helper.runAfterDelay(start + 18, () -> {
                int a = near.countItem(Items.COAL);
                int b = far.countItem(Items.COAL);
                boolean correct = switch (policy) {
                    case ROUND_ROBIN -> a == 48 && b == 48;
                    case EVEN -> a == 24 && b == 24;
                    case BALANCE -> a == 34 && b == 34;
                    case NEAREST -> a == 48 && b == 0;
                    case ORDERED, PRIORITY -> a == 0 && b == 48;
                };
                helper.assertTrue(source.isEmpty() && correct,
                        policy + " totals " + a + "/" + b + " source=" + source.countItem(Items.COAL));
            });
        }
        helper.runAfterDelay(125, helper::succeed);
    }

    @GameTest(template = "solar_empty")
    public static void deviceLabelsSurviveReload(GameTestHelper helper) {
        var core = setup(helper);
        var first = helper.absolutePos(CORE.east());
        var last = helper.absolutePos(CORE.east(4));
        set(helper, core, 1, GooRoute.OFF, FIRST);
        int old = core.revision();
        helper.assertTrue(core.label(old, List.of(first), "  Ore  ", 4), "Rename rejected");
        helper.assertTrue(!core.label(old, List.of(first), "stale", 1), "Stale rename accepted");
        helper.assertTrue(!core.label(core.revision(), List.of(first, last), "shared", 3), "Shared rename accepted");
        helper.assertTrue(!core.label(core.revision(), List.of(first), "bad\nname", 1), "Control character accepted");
        helper.assertTrue(core.label(core.revision(), List.of(first, last), null, 16), "Bulk color rejected");
        var before = core.rows();
        helper.assertTrue(before.stream().map(row -> row.label().number()).distinct().count() == 3, "Duplicate codes");
        var registries = helper.getLevel().registryAccess();
        core.loadWithComponents(core.saveWithoutMetadata(registries), registries);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(before.equals(core.rows()), "Labels changed on reload");
            var row = core.rows().stream().filter(device -> device.pos().equals(first)).findFirst().orElseThrow();
            helper.assertTrue(row.label().alias().equals("Ore") && row.label().color() == 16
                    && row.route().output().equals(FIRST), "Bulk label edit changed routing or name");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void alternatingItemsReachDifferentTargets(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        for (int i = 0; i < 9; i++) {
            var relative = CORE.east(1 + i % 3).south(i / 3);
            helper.setBlock(relative, Blocks.BARREL);
            var pos = helper.absolutePos(relative);
            GooCoating.paint(level.getChunkAt(pos), List.of(pos), false);
        }
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        core.tick(level);
        var start = helper.absolutePos(CORE.east());
        var targets = core.rows().stream().map(GooControllerBE.Row::pos).filter(pos -> !pos.equals(start)).toList();
        var source = (Container) level.getBlockEntity(start);
        source.setItem(0, new ItemStack(Items.COAL));
        source.setItem(1, new ItemStack(Items.IRON_INGOT));
        // Only the second group accepts coal. A shared four-target cursor misses both items forever.
        for (int i = 0; i < targets.size(); i++) {
            var dest = (Container) level.getBlockEntity(targets.get(i));
            dest.setItem(0, new ItemStack(i < 4 ? Items.IRON_INGOT : Items.COAL, 63));
            for (int j = 1; j < dest.getContainerSize(); j++) dest.setItem(j, new ItemStack(Items.STONE, 64));
        }
        set(helper, core, 1, GooRoute.OFF, FIRST);
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, GooRoute.OFF);
        helper.assertTrue(core.configure(core.revision(), targets, route, false), "Cannot set up shared channel");
        helper.runAfterDelay(15, () -> {
            int total = 0;
            for (var pos : targets) total += ((Container) level.getBlockEntity(pos)).getItem(0).getCount();
            helper.assertTrue(source.isEmpty() && total == 8 * 63 + 2, "Alternating items starved or were lost");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void bulkBarrelExtractionIsScoped(GameTestHelper helper) {
        var id = ResourceLocation.parse("sophisticatedstorage:netherite_barrel");
        if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            helper.succeed();
            return;
        }
        helper.setBlock(CORE, BuiltInRegistries.BLOCK.get(id));
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE), Direction.DOWN);
        // Seed the oversized slot directly so the test needs no optional upgrade classes.
        var inventory = (IItemHandlerModifiable) handler;
        int count = 2_000_000_000;
        inventory.setStackInSlot(0, new ItemStack(Items.DIRT, count));
        var preview = SophisticatedGooIntegration.extract(inventory, 0, Integer.MAX_VALUE, true);
        helper.assertTrue(preview.getCount() == count && inventory.getStackInSlot(0).getCount() == count,
                "Bulk simulation truncated or modified the stored count");
        var part = SophisticatedGooIntegration.extract(inventory, 0, count - 200, false);
        helper.assertTrue(part.getCount() == count - 200 && inventory.getStackInSlot(0).getCount() == 200,
                "Partial bulk extraction did not respect target capacity");
        helper.assertTrue(inventory.extractItem(0, 200, false).getCount() == 64,
                "Goo extraction changed the limit for other automation");
        var rest = SophisticatedGooIntegration.extract(inventory, 0, Integer.MAX_VALUE, false);
        helper.assertTrue(rest.getCount() == 136 && inventory.getStackInSlot(0).isEmpty(), "Incorrect final batch");
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void externalBulkBins(GameTestHelper helper) {
        var id = ResourceLocation.parse("mekanism:ultimate_bin");
        if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        for (int i = 1; i <= 2; i++) {
            helper.setBlock(CORE.east(i), BuiltInRegistries.BLOCK.get(id));
            var pos = helper.absolutePos(CORE.east(i));
            GooCoating.paint(level.getChunkAt(pos), List.of(pos), false);
        }
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        core.tick(level);
        var source = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE.east()), Direction.DOWN);
        var target = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE.east(2)), Direction.DOWN);
        int count = Math.min(262144, source.getSlotLimit(0));
        helper.assertTrue(source.insertItem(0, new ItemStack(Items.DIRT, count), false).isEmpty(), "Unable to preload bin");
        set(helper, core, 1, GooRoute.OFF, FIRST);
        set(helper, core, 2, FIRST, GooRoute.OFF);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(source.getStackInSlot(0).isEmpty() && target.getStackInSlot(0).getCount() == count
                    && core.peakPerTick() == count, "External bin did not transfer in a single batch");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void manyItemsAndDedicatedFilters(GameTestHelper helper) {
        var core = setup(helper);
        var source = (Container) helper.getBlockEntity(CORE.east());
        var furnace = (Container) helper.getBlockEntity(CORE.east(3));
        var chest = (Container) helper.getBlockEntity(CORE.east(4));
        var items = List.of(Items.SAND, Items.COAL, Items.GOLD_INGOT, Items.DIAMOND, Items.IRON_INGOT,
                Items.GLOWSTONE, Items.OAK_LOG, Items.COPPER_BLOCK, Items.DIRT, Items.STICK, Items.APPLE,
                Items.GOLD_BLOCK, Items.STONE, Items.REDSTONE, Items.GRAVEL, Items.GLASS, Items.BONE,
                Items.PAPER, Items.STRING, Items.OBSIDIAN, Items.EMERALD, Items.SNOW_BLOCK, Items.EGG);
        for (int i = 0; i < items.size(); i++) source.setItem(i, new ItemStack(items.get(i), 16));
        set(helper, core, 1, GooRoute.OFF, FIRST);
        set(helper, core, 4, FIRST, GooRoute.OFF);
        set(helper, core, 3, new Port(1, Direction.UP, ResourceLocation.withDefaultNamespace("sand")), GooRoute.OFF);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(source.isEmpty() && furnace.getItem(0).getCount() == 16, "Dedicated input missed sand");
            for (int i = 1; i < items.size(); i++) {
                helper.assertTrue(chest.countItem(items.get(i)) == 16, "Missing item " + items.get(i));
            }
            helper.assertTrue(core.peakPerTick() > 64, "The router still moves only one stack per pulse");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void sidedFurnaceAndFilters(GameTestHelper helper) {
        var core = setup(helper);
        var barrel = (Container) helper.getBlockEntity(CORE.east());
        var furnace = (Container) helper.getBlockEntity(CORE.east(3));
        var chest = (Container) helper.getBlockEntity(CORE.east(4));
        barrel.setItem(0, new ItemStack(Items.COAL, 2));
        barrel.setItem(1, new ItemStack(Items.SAND, 7));
        furnace.setItem(2, new ItemStack(Items.GLASS, 11));
        set(helper, core, 1, GooRoute.OFF, FIRST);
        set(helper, core, 3, new Port(1, Direction.UP, ResourceLocation.withDefaultNamespace("sand")), new Port(2, Direction.DOWN, null));
        set(helper, core, 4, SECOND, GooRoute.OFF);
        var saved = core.saveWithoutMetadata(helper.getLevel().registryAccess());
        core.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.runAfterDelay(6, () -> helper.getLevel().invalidateCapabilities(helper.absolutePos(CORE.east(3))));
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(furnace.getItem(0).getCount() == 7 && barrel.getItem(0).getCount() == 2,
                    "Filter or top insertion failed after restoring routes " + core.rows() + " " + furnace.getItem(0));
            helper.assertTrue(chest.getItem(0).getCount() == 11 && furnace.getItem(2).isEmpty(), "Bottom extraction failed");
            set(helper, core, 3, new Port(1, Direction.WEST, null), GooRoute.OFF);
        });
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(furnace.getItem(1).is(Items.COAL) && barrel.isEmpty(), "Side fuel insertion failed");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void newGeneratorsInheritFuelRoute(GameTestHelper helper) {
        var level = helper.getLevel();
        var generator = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:generatort1"));
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        helper.setBlock(CORE.east(), Blocks.BARREL);
        helper.setBlock(CORE.east(2), generator);
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        for (int i = 1; i <= 2; i++) {
            var pos = helper.absolutePos(CORE.east(i));
            GooCoating.paint(level.getChunkAt(pos), List.of(pos), false);
        }
        core.tick(level);
        set(helper, core, 1, GooRoute.OFF, FIRST);
        var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, GooRoute.OFF);
        helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(2))), route, true), "Template rejected");
        var saved = core.saveWithoutMetadata(level.registryAccess());
        core.loadWithComponents(saved, level.registryAccess());
        helper.setBlock(CORE.east(3), generator);
        var next = helper.absolutePos(CORE.east(3));
        GooCoating.paint(level.getChunkAt(next), List.of(next), false);
        var source = (Container) helper.getBlockEntity(CORE.east());
        source.setItem(0, new ItemStack(Items.COAL, 4));
        source.setItem(1, new ItemStack(Items.COAL, 4));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(core.rows().stream().anyMatch(row -> row.pos().equals(next) && row.inherit() && row.route().equals(route)),
                    "New JDT machine missed saved template");
            for (int i = 2; i <= 3; i++) {
                var machine = (com.direwolf20.justdirethings.common.blockentities.GeneratorT1BE) helper.getBlockEntity(CORE.east(i));
                helper.assertTrue(machine.getEnergyStorage().getEnergyStored() > 0, "Generator received no fuel");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 160)
    public static void automaticFurnaceOutputKeepsInputs(GameTestHelper helper) {
        var core = setup(helper);
        var barrel = (Container) helper.getBlockEntity(CORE.east());
        var furnace = (Container) helper.getBlockEntity(CORE.east(3));
        var chest = (Container) helper.getBlockEntity(CORE.east(4));
        barrel.setItem(0, new ItemStack(Items.COAL, 4));
        barrel.setItem(1, new ItemStack(Items.SAND, 16));
        set(helper, core, 1, GooRoute.OFF, FIRST);
        var route = new GooRoute(GooRoute.Mode.COMBINED, FIRST, SECOND);
        helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(3))), route, false), "Combined mode rejected");
        set(helper, core, 4, SECOND, GooRoute.OFF);
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(chest.getItem(0).is(Items.GLASS) && chest.getItem(0).getCount() == 1
                    && furnace.getItem(0).getCount() == 15 && furnace.getItem(1).getCount() == 3,
                    "Automatic furnace output removed raw materials or fuel");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void acceleratedColonyRemainsConnectedInLogisticsMode(GameTestHelper helper) {
        helper.setBlock(CORE, JDTEBlocks.GOO_CONTROLLER.get());
        helper.setBlock(CORE.east(), Blocks.FURNACE);
        helper.setBlock(CORE.east(2), Blocks.FURNACE);
        helper.setBlock(CORE.east().above(), JDTEBlocks.PARASITIC_GOO.get());
        var core = (GooControllerBE) helper.getBlockEntity(CORE);
        var a = (Container) helper.getBlockEntity(CORE.east());
        var b = (Container) helper.getBlockEntity(CORE.east(2));
        for (var furnace : List.of(a, b)) {
            furnace.setItem(0, new ItemStack(Items.SAND, 16));
            furnace.setItem(1, new ItemStack(Items.COAL, 4));
        }
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(core.rows().size() == 2, "Colony missing from network");
            var selection = List.of(helper.absolutePos(CORE.east()), helper.absolutePos(CORE.east(2)));
            var route = new GooRoute(GooRoute.Mode.LOGISTICS, FIRST, SECOND);
            helper.assertTrue(core.configure(core.revision(), selection, route, false), "Batch rejected");
        });
        helper.runAfterDelay(48, () -> {
            helper.assertTrue(core.rows().size() == 2 && core.rows().stream().allMatch(row -> row.route().input().equals(FIRST)),
                    "Disabling acceleration disconnected the colony");
            var route = new GooRoute(GooRoute.Mode.COMBINED, FIRST, SECOND);
            helper.assertTrue(core.configure(core.revision(), List.of(helper.absolutePos(CORE.east(2))), route, false), "Combined mode rejected");
        });
        helper.runAfterDelay(92, () -> {
            var registries = helper.getLevel().registryAccess();
            int first = helper.getBlockEntity(CORE.east()).saveWithoutMetadata(registries).getInt("BurnTime");
            int second = helper.getBlockEntity(CORE.east(2)).saveWithoutMetadata(registries).getInt("BurnTime");
            helper.assertTrue(first - second >= 20 && first - second <= 27, "Expected one bonus tick after resuming, difference " + (first - second));
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void splitConflictAndBackpressure(GameTestHelper helper) {
        var core = setup(helper);
        var barrel = (Container) helper.getBlockEntity(CORE.east());
        var chest = (Container) helper.getBlockEntity(CORE.east(4));
        barrel.setItem(0, new ItemStack(Items.DIAMOND, 64));
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        chest.setItem(0, new ItemStack(Items.DIAMOND, 61));
        int old = core.revision();
        set(helper, core, 1, GooRoute.OFF, FIRST);
        set(helper, core, 4, FIRST, GooRoute.OFF);
        helper.assertTrue(!core.configure(old, List.of(helper.absolutePos(CORE.east())), GooRoute.DEFAULT, false), "Accepted stale update");
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(chest.getItem(0).getCount() == 64 && barrel.getItem(0).getCount() == 61, "Partial fill lost items");
            helper.setBlock(CORE.south(), JDTEBlocks.GOO_CONTROLLER.get());
            chest.clearContent();
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(core.status() == GooControllerBE.Status.CONFLICT && chest.isEmpty(), "Two controllers ran together");
            helper.setBlock(CORE.east(2), Blocks.AIR);
            helper.setBlock(CORE.south(), Blocks.AIR);
        });
        helper.runAfterDelay(32, () -> {
            helper.assertTrue(core.rows().size() == 1 && chest.isEmpty(), "Routed through a broken link");
            helper.succeed();
        });
    }
}
