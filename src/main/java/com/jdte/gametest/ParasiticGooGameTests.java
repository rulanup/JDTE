package com.jdte.gametest;

import com.direwolf20.justdirethings.common.blockentities.GeneratorT1BE;
import com.direwolf20.justdirethings.setup.Registration;
import com.jdte.JDTE;
import com.jdte.common.blockentities.BasicTimeAcceleratorBE;
import com.jdte.common.blockentities.ParasiticGooBE;
import com.jdte.common.manager.ExtendedTimeAccelerationManager;
import com.jdte.common.manager.GooLinkManager;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class ParasiticGooGameTests {
    private static final BlockPos HOST = new BlockPos(1, 1, 1);

    private static void coat(GameTestHelper helper, BlockPos host) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var item = JDTEItems.PARASITIC_GOO.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var pos = helper.absolutePos(host);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertBlockPresent(JDTEBlocks.PARASITIC_GOO.get(), host.above());
    }

    @GameTest(template = "solar_empty")
    public static void brushLinksSurfacesAndPreservesContainers(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var brush = JDTEItems.GOO_BRUSH.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        var start = helper.absolutePos(HOST);
        helper.setBlock(HOST, Blocks.STONE);
        helper.setBlock(HOST.east(), Blocks.GLASS);
        helper.setBlock(HOST.east(2), Blocks.BARREL);
        var barrel = (net.minecraft.world.Container) helper.getBlockEntity(HOST.east(2));
        barrel.setItem(0, new ItemStack(Items.IRON_INGOT, 17));
        for (var pos : java.util.List.of(start, start.east(2))) {
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            brush.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        }
        var graph = GooLinkManager.discover(level, start, state -> false);
        helper.assertTrue(graph.links().size() == 3 && graph.valid(level), "Coatings must form a face-connected path");
        helper.assertTrue(barrel == helper.getBlockEntity(HOST.east(2)) && barrel.getItem(0).getCount() == 17, "Container changed");
        helper.setBlock(HOST.east(), Blocks.STONE);
        helper.assertTrue(!graph.valid(level) && GooLinkManager.discover(level, start, state -> false).links().size() == 1,
                "Replacing a bridge must break the network");
        var goo = JDTEItems.PARASITIC_GOO.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, goo);
        var hit = new BlockHitResult(Vec3.atCenterOf(start.east()), Direction.UP, start.east(), false);
        goo.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(goo.isEmpty() && GooLinkManager.discover(level, start, state -> false).links().size() == 3,
                "Single goo application did not reconnect the network");
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void strokeAndAutoLinkAroundGap(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var brush = JDTEItems.GOO_BRUSH.get().getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        var start = helper.absolutePos(HOST);
        helper.setBlock(HOST, Blocks.BARREL);
        helper.setBlock(HOST.east(2), Blocks.CHEST);
        for (int i = 0; i <= 2; i++) helper.setBlock(HOST.south().east(i), Blocks.STONE);
        player.setShiftKeyDown(true);
        brush.use(level, player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        var hit = new BlockHitResult(Vec3.atCenterOf(start), Direction.UP, start, false);
        brush.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(GooLinkManager.discover(level, start, state -> false).links().size() == 1, "Stroke did not coat barrel");
        player.setShiftKeyDown(true);
        brush.use(level, player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        for (var point : java.util.List.of(start, start.east(2))) {
            var target = new BlockHitResult(Vec3.atCenterOf(point), Direction.UP, point, false);
            brush.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, target));
        }
        var links = GooLinkManager.discover(level, start, state -> false).links();
        helper.assertTrue(links.size() == 5 && links.contains(start.east(2)) && !links.contains(start.east()), "Auto link failed to detour");
        helper.succeed();
    }

    private static void fuel(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Blocks.FURNACE);
        var furnace = (AbstractFurnaceBlockEntity) helper.getBlockEntity(pos);
        furnace.setItem(0, new ItemStack(Items.SAND, 64));
        furnace.setItem(1, new ItemStack(Items.COAL, 64));
    }

    private static int burn(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess()).getShort("BurnTime");
    }

    @GameTest(template = "solar_empty", timeoutTicks = 180)
    public static void furnacesSpreadWithinRadiusAndPause(GameTestHelper helper) {
        for (int x = 0; x <= 5; x++) fuel(helper, HOST.east(x));
        helper.setBlock(HOST.south(), Blocks.BLAST_FURNACE);
        coat(helper, HOST);
        helper.startSequence().thenIdle(106).thenExecute(() -> {
            var goo = (ParasiticGooBE) helper.getBlockEntity(HOST.above());
            helper.assertTrue(goo.targetCount() == 5, "Only five furnaces fit in the anchored radius");
            helper.assertTrue(burn(helper, HOST) < burn(helper, HOST.east(4))
                    && burn(helper, HOST.east(4)) < burn(helper, HOST.east(5)), "Earlier hosts burn faster than the edge and control");
            helper.setBlock(HOST.above().above(), Blocks.REDSTONE_BLOCK);
        }).thenIdle(2).thenExecute(() -> {
            var goo = (ParasiticGooBE) helper.getBlockEntity(HOST.above());
            helper.assertTrue(goo.targetCount() == 0, "Redstone pauses the colony");
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty")
    public static void flowingAndSolidParasitesShareTicks(GameTestHelper helper) {
        fuel(helper, HOST);
        fuel(helper, HOST.east());
        fuel(helper, HOST.south(3));
        coat(helper, HOST);
        var kind = com.jdte.common.fluid.GooFluid.PARASITIC;
        var bucket = kind.bucket.get().getDefaultInstance();
        bucket.set(com.jdte.setup.JDTEDataComponents.GOO_TIME.get(), 18);
        var pos = HOST.east().above();
        for (var face : Direction.Plane.HORIZONTAL) {
            if (face != Direction.WEST) helper.setBlock(pos.relative(face), Blocks.STONE);
        }
        kind.bucket.get().emptyContents(null, helper.getLevel(), helper.absolutePos(pos), null, bucket);
        helper.runAfterDelay(12, () -> {
            int extra = burn(helper, HOST.south(3)) - burn(helper, HOST.east());
            helper.assertTrue(extra >= 9 && extra <= 13, "Fluid did not accelerate the second furnace");
        });
        helper.runAfterDelay(45, () -> {
            helper.assertBlockPresent(Blocks.AIR, pos);
            int extra = burn(helper, HOST.south(3)) - burn(helper, HOST);
            helper.assertTrue(extra >= 42 && extra <= 46, "Parasitic overlap stacked");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty")
    public static void overlappingCoatingsAddOnlyOneTick(GameTestHelper helper) {
        var level = helper.getLevel();
        fuel(helper, HOST);
        fuel(helper, HOST.east());
        fuel(helper, HOST.south(3));
        coat(helper, HOST);
        coat(helper, HOST.east());
        helper.runAfterDelay(35, () -> {
            int extra = burn(helper, HOST.south(3)) - burn(helper, HOST);
            helper.assertTrue(extra >= 32 && extra <= 36, "Overlapping colonies must add only one tick per real tick");
            var distant = helper.absolutePos(HOST).east(16000);
            helper.assertTrue(!level.hasChunkAt(distant) && !ExtendedTimeAccelerationManager.canHostGoo(level, distant)
                    && !level.hasChunkAt(distant), "Eligibility lookup must leave an unloaded chunk unloaded");
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 90)
    public static void generatorFamilySharesAcceleration(GameTestHelper helper) {
        var generator = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:generatort1"));
        BlockPos control = HOST.south(2);
        for (var p : new BlockPos[]{HOST, HOST.east(), control}) {
            helper.setBlock(p, p.equals(HOST.east()) ? JDTEBlocks.EXTENDED_GENERATOR.get() : generator);
            ((GeneratorT1BE) helper.getBlockEntity(p)).getMachineHandler().setStackInSlot(0, new ItemStack(Items.COAL, 8));
        }
        coat(helper, HOST);
        helper.runAfterDelay(45, () -> {
            var goo = (ParasiticGooBE) helper.getBlockEntity(HOST.above());
            helper.assertTrue(goo.targetCount() == 2, "Tagged JDT and JDTE generators should form one colony");
            int normal = ((GeneratorT1BE) helper.getBlockEntity(control)).getEnergyStorage().getEnergyStored();
            for (var p : new BlockPos[]{HOST, HOST.east()}) {
                helper.assertTrue(((GeneratorT1BE) helper.getBlockEntity(p)).getEnergyStorage().getEnergyStored() > normal,
                        "Coated generator must produce more FE than the control");
            }
            helper.succeed();
        });
    }

    @GameTest(template = "solar_empty", timeoutTicks = 90)
    public static void moddedMachinesStackWithTimeAcceleration(GameTestHelper helper) {
        if (ModList.get().isLoaded("mekanism")) MekanismCheck.run(helper);
        else helper.succeed();
    }

    private static final class MekanismCheck {
        static void run(GameTestHelper helper) {
            Block smelter = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:energized_smelter"));
            BlockPos control = HOST.south(3);
            helper.setBlock(HOST, smelter);
            helper.setBlock(control, smelter);
            coat(helper, HOST);
            helper.runAfterDelay(22, () -> {
                int active = ticks(helper, HOST);
                int normal = ticks(helper, control);
                helper.assertTrue(active > normal + 12, "Mekanism tile must actually receive extra ticks");
                var acceleratorPos = HOST.west();
                helper.setBlock(acceleratorPos, JDTEBlocks.BASIC_TIME_ACCELERATOR.get());
                var accelerator = (BasicTimeAcceleratorBE) helper.getBlockEntity(acceleratorPos);
                accelerator.areaAffectingData.area = new net.minecraft.world.phys.AABB(helper.absolutePos(HOST));
                accelerator.fluidTank.setFluid(new FluidStack(Registration.TIME_FLUID_SOURCE.get(), 1000));
                helper.runAfterDelay(4, () -> {
                    helper.assertTrue(ticks(helper, HOST) - active > 8, "Time accelerator and goo work on the same host");
                    helper.succeed();
                });
            });
        }

        private static int ticks(GameTestHelper helper, BlockPos pos) {
            return ((mekanism.common.tile.base.TileEntityMekanism) helper.getBlockEntity(pos)).ticker;
        }
    }
}
