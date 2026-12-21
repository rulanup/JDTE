package com.jdte.gametest;

import com.direwolf20.justdirethings.common.entities.TimeWandEntity;
import com.direwolf20.justdirethings.setup.Registration;
import com.direwolf20.justdirethings.util.MiscTools;
import com.jdte.JDTE;
import com.jdte.common.blockentities.BasicTimeAcceleratorBE;
import com.jdte.common.blockentities.BioMotherRockBE;
import com.jdte.common.blockentities.MineralGrowthBE;
import com.jdte.common.blocks.BioPodBlock;
import com.jdte.common.blocks.MineralCrystalClusterBlock;
import com.jdte.common.items.EntitySample;
import com.jdte.common.items.UltimateTimeWandData;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTETags;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class MotherRockAccelerationGameTests {
    private static final BlockPos ROCK = new BlockPos(1, 1, 1);

    private MotherRockAccelerationGameTests() {
    }

    @GameTest(template = "solar_empty")
    public static void motherRocksShareBuddingTags(GameTestHelper helper) {
        var acceleratable = BlockTags.create(ResourceLocation.fromNamespaceAndPath("ae2", "growth_acceleratable"));
        for (var block : List.of(Blocks.BUDDING_AMETHYST, JDTEBlocks.MINERAL_MOTHER_ROCK.get(), JDTEBlocks.BIO_MOTHER_ROCK.get())) {
            var state = block.defaultBlockState();
            helper.assertTrue(state.is(Tags.Blocks.BUDDING_BLOCKS), block + " missing from the common budding tag");
            helper.assertTrue(state.is(JDTETags.CRYSTAL_INCUBATOR_BUDDING_BLOCKS), block + " missing from the incubator tag");
            if (ModList.get().isLoaded("ae2")) {
                helper.assertTrue(state.is(acceleratable), block + " missing from the AE2 growth accelerator tag");
            }
        }
        helper.succeed();
    }

    private static void placeMineralRock(GameTestHelper helper) {
        helper.setBlock(ROCK, JDTEBlocks.MINERAL_MOTHER_ROCK.get());
        var rock = (MineralGrowthBE) helper.getBlockEntity(ROCK);
        rock.setSource(ResourceLocation.withDefaultNamespace("deepslate_iron_ore"));
    }

    private static void assertMatureCrystal(GameTestHelper helper) {
        helper.assertBlockPresent(JDTEBlocks.MINERAL_CRYSTAL_CLUSTER.get(), ROCK.above());
        var crystal = helper.getBlockEntity(ROCK.above());
        helper.assertTrue(crystal.getBlockState().getValue(MineralCrystalClusterBlock.AGE)
                == MineralCrystalClusterBlock.MATURE_AGE, "The accelerated rock should grow a mature crystal");
        helper.assertTrue(!MiscTools.isValidTickAccelBlock(helper.getLevel(), crystal.getBlockState(), crystal),
                "The crystal shares the sample entity but does not grow by itself");
    }

    @GameTest(template = "solar_empty")
    public static void jdtWandGrowsMineralRock(GameTestHelper helper) {
        placeMineralRock(helper);
        var level = helper.getLevel();
        var pos = helper.absolutePos(ROCK);
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        var wand = Registration.TimeWand.get();
        helper.assertTrue(wand.spawnEntity(level, player, pos, new ItemStack(wand)), "JDT wand rejected the rock");
        var effect = level.getEntitiesOfClass(TimeWandEntity.class, new AABB(pos)).getFirst();
        // JDT samples random ticks with a 1/1365 chance per virtual tick.
        effect.setTickSpeed(15);
        helper.succeedWhen(() -> assertMatureCrystal(helper));
    }

    @GameTest(template = "solar_empty")
    public static void ultimateWandGrowsBioRock(GameTestHelper helper) {
        helper.setBlock(ROCK, JDTEBlocks.BIO_MOTHER_ROCK.get());
        var rock = (BioMotherRockBE) helper.getBlockEntity(ROCK);
        rock.imprint(new EntitySample(ResourceLocation.withDefaultNamespace("cow"), Optional.empty()));
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        var stack = JDTEItems.ULTIMATE_TIME_WAND.get().getDefaultInstance();
        stack.set(JDTEDataComponents.ULTIMATE_TIME_WAND_MODE.get(), UltimateTimeWandData.Mode.MAX.serializedName());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var pos = helper.absolutePos(ROCK);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        helper.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "Ultimate wand rejected the rock");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.BIO_POD.get(), ROCK.above());
            helper.assertTrue(helper.getBlockState(ROCK.above()).getValue(BioPodBlock.AGE) == BioPodBlock.MATURE_AGE,
                    "The accelerated rock should grow a mature pod");
        });
    }

    @GameTest(template = "solar_empty")
    public static void areaAcceleratorGrowsMineralRock(GameTestHelper helper) {
        placeMineralRock(helper);
        helper.setBlock(ROCK.west(), JDTEBlocks.BASIC_TIME_ACCELERATOR.get());
        var accelerator = (BasicTimeAcceleratorBE) helper.getBlockEntity(ROCK.west());
        accelerator.areaAffectingData.area = new AABB(helper.absolutePos(ROCK));
        accelerator.fluidTank.setFluid(new FluidStack(Registration.TIME_FLUID_SOURCE.get(), 1000));
        helper.succeedWhen(() -> assertMatureCrystal(helper));
    }
}
