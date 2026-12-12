package com.jdte.common.fluid;

import com.direwolf20.justdirethings.common.fluids.basefluids.RefinedFuel;
import com.jdte.JDTE;
import com.jdte.setup.JDTEFluids;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class FuelFluid {
    private final DeferredHolder<FluidType, Type> type;
    public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
    public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
    public final DeferredHolder<Block, LiquidBlock> block;
    public final DeferredHolder<Item, BucketItem> bucket;

    public FuelFluid(String id, int tint, int fePerMb) {
        type = JDTEFluids.FLUID_TYPES.register(id + "_type", () -> new Type(tint));
        // JDT accepts fuel by interface, so even a zero-value RefinedFuel would clog its tank.
        source = JDTEFluids.FLUIDS.register(id + "_source", () -> fePerMb == 0
                ? new BaseFlowingFluid.Source(properties()) : new RefinedSource(properties(), fePerMb));
        flowing = JDTEFluids.FLUIDS.register(id + "_flowing", () -> fePerMb == 0
                ? new BaseFlowingFluid.Flowing(properties()) : new RefinedFlowing(properties(), fePerMb));
        block = JDTEFluids.FLUID_BLOCKS.register(id + "_block", () ->
                new LiquidBlock(source.get(), Block.Properties.ofFullCopy(Blocks.WATER).noLootTable()));
        bucket = JDTEFluids.BUCKET_ITEMS.register(id + "_bucket", () ->
                new BucketItem(source.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    }

    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket);
    }

    private static final class RefinedSource extends BaseFlowingFluid.Source implements RefinedFuel {
        private final int energy;

        RefinedSource(BaseFlowingFluid.Properties properties, int energy) {
            super(properties);
            this.energy = energy;
        }

        @Override
        public int fePerMb() {
            return energy;
        }
    }

    private static final class RefinedFlowing extends BaseFlowingFluid.Flowing implements RefinedFuel {
        private final int energy;

        RefinedFlowing(BaseFlowingFluid.Properties properties, int energy) {
            super(properties);
            this.energy = energy;
        }

        @Override
        public int fePerMb() {
            return energy;
        }
    }

    public static final class Type extends FluidType {
        private final int tint;

        Type(int tint) {
            super(Properties.create().canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY));
            this.tint = tint;
        }

        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                private static final ResourceLocation STILL = JDTE.id("block/fuel_still");
                private static final ResourceLocation FLOW = ResourceLocation.withDefaultNamespace("block/water_flow");

                @Override public ResourceLocation getStillTexture() { return STILL; }
                @Override public ResourceLocation getFlowingTexture() { return FLOW; }
                @Override public int getTintColor() { return tint; }
            });
        }
    }
}
