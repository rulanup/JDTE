package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class RockmarrowGameTests {
    private static final BlockPos GOO = new BlockPos(1, 1, 1);
    private static final BlockPos SAMPLE = GOO.east();

    private RockmarrowGameTests() {
    }

    @GameTest(template = "solar_empty", timeoutTicks = 480)
    public static void rockmarrowCatalyzesFerricoreIntoSmeltableRockveinIron(GameTestHelper helper) {
        helper.setBlock(GOO, JDTEBlocks.ROCKMARROW_GOO.get());
        helper.setBlock(SAMPLE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("justdirethings:ferricore_block")));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get(), SAMPLE);
            var level = helper.getLevel();
            var pos = helper.absolutePos(SAMPLE);
            var drops = Block.getDrops(level.getBlockState(pos), level, pos, null, null,
                    new ItemStack(Items.STONE_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(JDTEItems.RAW_ROCKVEIN_IRON_CLUSTER.get()),
                    "Catalyzed cluster should be mined with a stone pickaxe");
            var input = new SingleRecipeInput(drops.getFirst());
            var result = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .orElseThrow().value().assemble(input, level.registryAccess());
            helper.assertTrue(result.is(JDTEItems.ROCKVEIN_IRON_INGOT.get()) && result.getCount() == 9,
                    "Smelting the cluster should return nine rockvein iron ingots");
            var sender = level.getRecipeManager().byKey(JDTE.id("basic_item_sender")).orElseThrow().value();
            helper.assertTrue(sender.getIngredients().stream().anyMatch(ingredient -> ingredient.test(result)),
                    "The basic item sender should use rockvein iron");
        });
    }
}
