package com.jdte.gametest;

import com.jdte.JDTE;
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
                MachineGameTests::catalysis));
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
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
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
