package com.jdte.common.fluid;

import com.jdte.common.manager.GooFlowManager;
import com.jdte.setup.JDTEDataComponents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class GooBucketItem extends BucketItem {
    private final GooFluid kind;

    public static void registerDispensers() {
        var behavior = new net.minecraft.core.dispenser.DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(net.minecraft.core.dispenser.BlockSource source, ItemStack stack) {
                var face = source.state().getValue(net.minecraft.world.level.block.DispenserBlock.FACING);
                var pos = source.pos().relative(face);
                if (((GooBucketItem) stack.getItem()).emptyContents(null, source.level(), pos, null, stack)) {
                    return new ItemStack(Items.BUCKET);
                }
                return super.execute(source, stack);
            }
        };
        for (var kind : GooFluid.values()) {
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(kind.bucket.get(), behavior);
        }
    }

    GooBucketItem(GooFluid kind) {
        super(kind.source.get(), new Properties().craftRemainder(Items.BUCKET).stacksTo(1));
        this.kind = kind;
    }

    @Override
    public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult hit,
                                 @Nullable ItemStack stack) {
        var before = level.getBlockState(pos);
        if (before.is(kind.block.get()) && before.getFluidState().isSource()) return false;
        if (!super.emptyContents(player, level, pos, hit, stack)) return false;
        if (level instanceof ServerLevel server && stack != null && level.getBlockState(pos).is(kind.block.get())) {
            GooFlowManager.initialize(server, pos, kind, stack);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var sample = stack.get(JDTEDataComponents.BUILDING_SAMPLE.get());
        if (sample != null) lines.add(com.jdte.common.items.BlockSampleItem.describe(sample));
        var biome = stack.get(JDTEDataComponents.BIOME_SAMPLE.get());
        if (biome != null) lines.add(Component.translatable(biome.toLanguageKey("biome")));
        if (kind == GooFluid.LIFE) {
            lines.add(Component.translatable("jdte.goo.life_reserve", stack.getOrDefault(JDTEDataComponents.GOO_LIFE.get(), 0)));
        }
        if (kind == GooFluid.PATTERN_RESTORE) lines.add(Component.translatable("jdte.goo.pattern_restore.help"));
        int remaining = stack.getOrDefault(JDTEDataComponents.GOO_TIME.get(), GooFluid.DURATION);
        lines.add(Component.translatable("jdte.goo.lifetime", (remaining + 19) / 20));
    }
}
