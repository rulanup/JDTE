package com.jdte.common.fluid;

import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEFluids;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.common.MutableDataComponentHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;

public enum GooFluid {
    PRIMOGEL(1, true, 0xff77d483),
    BLAZEBLOOM(2, true, 0xfff59741),
    VOIDSHIMMER(3, true, 0xff54d5e8),
    SHADOWPULSE(4, true, 0xff9053c1),
    ROCKMARROW(1, false, 0xffa6c499),
    EMBERCALYX(2, false, 0xffe26e41),
    STARPENDANT(3, false, 0xff749dfd),
    DUSKTIDE(4, false, 0xff6745a9),
    PATTERN(0, false, 0xffe7bc69),
    TERRAIN(0, false, 0xff91c755),
    LIFE(0, false, 0xfff34a7b),
    PARASITIC(0, false, 0xffbc77c7),
    GLOW(0, false, 0xffffce52),
    MORPH(com.jdte.common.recipes.GelCatalysisRecipe.MORPH, false, 0xff61ebda),
    PATTERN_RESTORE(0, false, 0xffd7eee8);

    public static final int DURATION = 12000;
    public final int tier;
    public final boolean jdt;
    public final DeferredHolder<FluidType, Type> type;
    public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
    public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
    public final DeferredHolder<Block, GooLiquidBlock> block;
    public final DeferredHolder<Item, GooBucketItem> bucket;

    GooFluid(int tier, boolean jdt, int tint) {
        this.tier = tier;
        this.jdt = jdt;
        String id = name().toLowerCase(Locale.ROOT) + "_goo_fluid";
        type = JDTEFluids.FLUID_TYPES.register(id + "_type", () -> new Type(this, tint));
        source = JDTEFluids.FLUIDS.register(id + "_source", () -> new BaseFlowingFluid.Source(properties()));
        flowing = JDTEFluids.FLUIDS.register(id + "_flowing", () -> new BaseFlowingFluid.Flowing(properties()));
        block = JDTEFluids.FLUID_BLOCKS.register(id + "_block", () -> new GooLiquidBlock(this));
        bucket = JDTEFluids.BUCKET_ITEMS.register(id + "_bucket", () -> new GooBucketItem(this));
    }

    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket).tickRate(5);
    }

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, GooFluid::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, entity, side) ->
                state.getFluidState().isSource() ? new com.jdte.common.manager.LifeFlowHandler(level, pos) : null, LIFE.block.get());
        for (var kind : values()) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new FluidBucketWrapper(stack) {
                @Override
                public FluidStack getFluid() {
                    var fluid = super.getFluid();
                    if (!fluid.isEmpty()) copyData(getContainer(), fluid);
                    return fluid;
                }
            }, kind.bucket.get());
        }
    }

    public static void copyData(DataComponentHolder from, MutableDataComponentHolder to) {
        copy(from, to, JDTEDataComponents.GOO_TIME.get());
        copy(from, to, JDTEDataComponents.GOO_LIFE.get());
        copy(from, to, JDTEDataComponents.BUILDING_SAMPLE.get());
        copy(from, to, JDTEDataComponents.BIOME_SAMPLE.get());
        copy(from, to, JDTEDataComponents.SURFACE_PALETTE.get());
    }

    private static <T> void copy(DataComponentHolder from, MutableDataComponentHolder to, DataComponentType<T> key) {
        T value = from.get(key);
        if (value != null) to.set(key, value);
    }

    public static final class Type extends FluidType {
        public final GooFluid kind;
        private final int tint;

        Type(GooFluid kind, int tint) {
            super(Properties.create().canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY));
            this.kind = kind;
            this.tint = tint;
        }

        @Override
        public ItemStack getBucket(FluidStack stack) {
            var result = super.getBucket(stack);
            copyData(stack, result);
            return result;
        }

        @Override
        public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
                public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
                public int getTintColor() { return tint; }
            });
        }
    }
}
