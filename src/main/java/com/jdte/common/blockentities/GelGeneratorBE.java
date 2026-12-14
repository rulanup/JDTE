package com.jdte.common.blockentities;

import com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FilterableBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.FluidContainerData;
import com.direwolf20.justdirethings.common.blockentities.basebe.FluidMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.PoweredMachineBE;
import com.direwolf20.justdirethings.common.blockentities.basebe.PoweredMachineContainerData;
import com.direwolf20.justdirethings.common.blockentities.basebe.RedstoneControlledBE;
import com.direwolf20.justdirethings.common.blocks.baseblocks.BaseRawOre;
import com.direwolf20.justdirethings.common.capabilities.MachineEnergyStorage;
import com.direwolf20.justdirethings.common.containers.handlers.FilterBasicHandler;
import com.direwolf20.justdirethings.datagen.JustDireItemTags;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipe;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipeTag;
import com.direwolf20.justdirethings.setup.Registration;
import com.direwolf20.justdirethings.util.interfacehelpers.FilterData;
import com.direwolf20.justdirethings.util.interfacehelpers.RedstoneControlData;
import com.jdte.common.upgrades.JDTEFluidTank;
import com.jdte.common.upgrades.UpgradeableFluidTank;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEConfig;
import com.jdte.common.machines.MachineInventoryLayout;
import com.jdte.common.upgrades.UpgradeType;
import com.jdte.common.integrations.JustDynaThingsGooIntegration;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;

public abstract class GelGeneratorBE extends BaseMachineBE implements PoweredMachineBE, FilterableBE, RedstoneControlledBE, FluidMachineBE, BaseFilterMachine, CoalescedAcceleratedMachine {
    public static final int GEL_SLOT = 0;
    public static final int FOOD_SLOT = 1;
    public static final int INPUT_START_SLOT = 2;
    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_START_SLOT = INPUT_START_SLOT + INPUT_SLOTS;
    public static final int OUTPUT_SLOTS = 4;
    public static final int TOTAL_SLOTS = OUTPUT_START_SLOT + OUTPUT_SLOTS;
    private static final int OLD_TOTAL_SLOTS = 6;
    private static final int OLD_FOOD_SLOT = 4;
    private static final int OLD_OUTPUT_SLOT = 5;
    public static final int BASE_FLUID_CAPACITY = 4000; // 4 buckets
    public static final int BASE_ENERGY_CAPACITY = 100000;
    public static final int FLUID_CONVERSION_AMOUNT = 1000;
    public static final int STANDARD_ENERGY_COST = 1000;
    private static final int FORTUNE_ENERGY_PERCENT_PER_LEVEL = 5;
    private static final int FUEL_USES_PER_ITEM = 2;
    private static final String JUST_DYNA_THINGS_MOD_ID = "justdynathings";
    private static final Logger LOGGER = LogUtils.getLogger();

    public final MachineEnergyStorage energyStorage;
    public final PoweredMachineContainerData poweredMachineData;
    public final JDTEFluidTank fluidTank;
    public final JDTEFluidTank outputFluidTank;
    public final FluidContainerData fluidContainerData;
    public final ContainerData outputFluidContainerData;
    public final ContainerData gelGeneratorData;
    public FilterData filterData = new FilterData();
    public RedstoneControlData redstoneControlData = new RedstoneControlData();
    private int inputSlots;
    private int outputSlots;
    protected final ItemStackHandler itemHandler;
    protected final IItemHandler automationItemHandler;
    protected final IFluidHandler fluidHandler;
    protected int conversionProgress = 0;
    protected int fuelUsesRemaining = 0;
    protected boolean autoBalanceInputs = false;

    protected GelGeneratorBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        inputSlots = JDTEConfig.COMMON.gelGeneratorInputSlots.get();
        outputSlots = JDTEConfig.COMMON.gelGeneratorOutputSlots.get();
        MACHINE_SLOTS = outputStart() + outputSlots;
        energyStorage = new MachineEnergyStorage(getMaxEnergy());
        poweredMachineData = new PoweredMachineContainerData(this);
        fluidTank = new UpgradeableFluidTank(this::getMaxMB, f -> true);
        outputFluidTank = new UpgradeableFluidTank(this::getMaxMB, f -> true);
        fluidContainerData = new FluidContainerData(this);
        outputFluidContainerData = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> BuiltInRegistries.FLUID.getId(outputFluidTank.getFluid().getFluid());
                    case 1 -> outputFluidTank.getFluidAmount() & 0xFFFF;
                    case 2 -> outputFluidTank.getFluidAmount() >> 16;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        gelGeneratorData = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> conversionProgress;
                    case 1 -> getConversionProgressMax();
                    case 2 -> autoBalanceInputs ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                if (index == 0) {
                    conversionProgress = value;
                } else if (index == 2) {
                    autoBalanceInputs = value != 0;
                }
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        fluidHandler = new IFluidHandler() {
            @Override
            public int getTanks() {
                return 2;
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return tank == 0 ? fluidTank.getFluid() : outputFluidTank.getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return tank == 0 ? fluidTank.getCapacity() : outputFluidTank.getCapacity();
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return tank == 0 && fluidTank.isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return fluidTank.fill(resource, action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                if (resource.isEmpty() || !outputFluidTank.getFluid().is(resource.getFluid())) {
                    return FluidStack.EMPTY;
                }
                return outputFluidTank.drain(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return outputFluidTank.drain(maxDrain, action);
            }
        };
        itemHandler = new ItemStackHandler(MACHINE_SLOTS) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                try {
                    if (slot == GEL_SLOT) {
                        return machineGelTier(stack) > 0;
                    }
                    if (slot == FOOD_SLOT) {
                        return isValidGelFood(stack, itemHandler.getStackInSlot(GEL_SLOT));
                    }
                    if (isOutputIndex(slot)) {
                        return false;
                    }
                    if (isInputIndex(slot)) {
                        return isValidInputItem(stack);
                    }
                    return false;
                } catch (Throwable e) {
                    LOGGER.warn("[JDTE] GelGenerator isItemValid failed slot={}: {}", slot, e.toString());
                    return false;
                }
            }
        };
        automationItemHandler = new IItemHandler() {
            @Override
            public int getSlots() {
                return itemHandler.getSlots();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return itemHandler.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return itemHandler.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return isOutputIndex(slot) ? itemHandler.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return itemHandler.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return itemHandler.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public ItemStackHandler getMachineHandler() {
        return itemHandler;
    }

    @Override
    public void tickServer() {
        super.tickServer();
        UpgradeHelper.syncCapacities(this);
        if (autoBalanceInputs) {
            balanceInputSlots();
        }
        if (isActiveRedstone()) {
            processConversion();
        } else if (conversionProgress != 0) {
            conversionProgress = 0;
            setChanged();
        }
    }

    protected int accumulatedAcceleratedTicks = 0;

    @Override
    public void accumulateAcceleratedTicks(int ticks) {
        if (ticks > 0) {
            accumulatedAcceleratedTicks = (int) Math.min(Integer.MAX_VALUE, (long) accumulatedAcceleratedTicks + ticks);
        }
    }

    @Override
    public void flushAcceleratedTicks() {
        int ticks = accumulatedAcceleratedTicks;
        accumulatedAcceleratedTicks = 0;
        if (ticks <= 0 || !isActiveRedstone() || !canRun()) {
            return;
        }
        processAcceleratedConversion(ticks);
    }

    protected void processAcceleratedConversion(int ticks) {
        int maxProgress = Math.max(1, getConversionProgressMax());
        long totalProgress = (long) conversionProgress + ticks;
        long cycles = totalProgress / maxProgress;
        conversionProgress = (int) (totalProgress % maxProgress);
        if (cycles <= 0) {
            setChanged();
            return;
        }

        int maxCycles = (int) Math.min(cycles, 256);
        for (int i = 0; i < maxCycles; i++) {
            if (!executeOneConversionCycle()) {
                break;
            }
        }
        setChanged();
    }

    protected void processConversion() {
        ItemStack gelStack = itemHandler.getStackInSlot(GEL_SLOT);
        ItemStack foodStack = itemHandler.getStackInSlot(FOOD_SLOT);
        int gelTier;
        JustDynaThingsGooIntegration.GooType dynaGooType;
        try {
            gelTier = machineGelTier(gelStack);
            dynaGooType = getDynaGooType(gelStack);
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator JustDynaThings check failed: {}", e.toString());
            resetProgress();
            return;
        }
        boolean freeOperation = UpgradeHelper.hasCreativeUpgrade(this)
                || dynaGooType == JustDynaThingsGooIntegration.GooType.CREATIVE;
        if (gelTier <= 0 || (!freeOperation
                && dynaGooType == JustDynaThingsGooIntegration.GooType.NONE
                && !hasFuel(foodStack, gelStack))) {
            resetProgress();
            return;
        }

        if (!hasConvertibleWork(gelTier)) {
            resetProgress();
            return;
        }

        int operationEnergyCost;
        int gooEnergyCost;
        try {
            operationEnergyCost = freeOperation ? 0 : getStandardEnergyCost();
            gooEnergyCost = freeOperation ? 0 : getDynaGooEnergyCost(gelStack);
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator energy cost check failed: {}", e.toString());
            resetProgress();
            return;
        }
        long requiredEnergy = (long) operationEnergyCost + gooEnergyCost;
        if (requiredEnergy > 0) {
            if (requiredEnergy > Integer.MAX_VALUE || !hasEnoughPower((int) requiredEnergy)) {
                resetProgress();
                return;
            }
            if (gooEnergyCost > 0) {
                extractEnergy(gooEnergyCost, false);
            }
        }

        conversionProgress++;
        if (conversionProgress < getConversionProgressMax()) {
            setChanged();
            return;
        }

        executeOneConversionCycle();
        conversionProgress = 0;
        setChanged();
    }

    private boolean executeOneConversionCycle() {
        ItemStack gelStack = itemHandler.getStackInSlot(GEL_SLOT);
        ItemStack foodStack = itemHandler.getStackInSlot(FOOD_SLOT);
        int gelTier;
        JustDynaThingsGooIntegration.GooType dynaGooType;
        try {
            gelTier = machineGelTier(gelStack);
            dynaGooType = getDynaGooType(gelStack);
        } catch (Throwable e) {
            return false;
        }
        boolean freeOperation = UpgradeHelper.hasCreativeUpgrade(this)
                || dynaGooType == JustDynaThingsGooIntegration.GooType.CREATIVE;
        if (gelTier <= 0 || (!freeOperation
                && dynaGooType == JustDynaThingsGooIntegration.GooType.NONE
                && !hasFuel(foodStack, gelStack))) {
            return false;
        }

        if (!hasConvertibleWork(gelTier)) {
            return false;
        }

        int operationEnergyCost;
        int gooEnergyCost;
        try {
            operationEnergyCost = freeOperation ? 0 : getStandardEnergyCost();
            gooEnergyCost = freeOperation ? 0 : getDynaGooEnergyCost(gelStack);
        } catch (Throwable e) {
            return false;
        }
        long requiredEnergy = (long) operationEnergyCost + gooEnergyCost;
        if (requiredEnergy > 0) {
            if (requiredEnergy > Integer.MAX_VALUE || !hasEnoughPower((int) requiredEnergy)) {
                return false;
            }
            if (gooEnergyCost > 0) {
                extractEnergy(gooEnergyCost, false);
            }
        }

        int itemConversions = 0;
        boolean fluidConverted = false;
        try {
            itemConversions = convertInputs(gelTier);
            fluidConverted = convertFluid(gelTier);
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator conversion failed tier={}: {}", gelTier, e.toString());
            return false;
        }
        if (itemConversions > 0 || fluidConverted) {
            if (operationEnergyCost > 0) {
                extractEnergy(operationEnergyCost, false);
            }
            if (!freeOperation && dynaGooType == JustDynaThingsGooIntegration.GooType.NONE) {
                consumeFuel();
            }
            return true;
        }
        return false;
    }

    private boolean hasFuel(ItemStack foodStack, ItemStack gelStack) {
        return UpgradeHelper.hasCreativeUpgrade(this) || fuelUsesRemaining > 0 || (!foodStack.isEmpty() && isValidGelFood(foodStack, gelStack));
    }

    private void consumeFuel() {
        if (fuelUsesRemaining > 0) {
            fuelUsesRemaining--;
            return;
        }

        ItemStack foodStack = itemHandler.getStackInSlot(FOOD_SLOT);
        if (!foodStack.isEmpty()) {
            foodStack.shrink(1);
            itemHandler.setStackInSlot(FOOD_SLOT, foodStack);
            fuelUsesRemaining = JDTEConfig.COMMON.gelGeneratorFuelUsesPerItem.get() - 1;
        }
    }

    private boolean hasConvertibleWork(int gelTier) {
        return hasConvertibleInput(gelTier) || canConvertFluid(gelTier);
    }

    private boolean hasConvertibleInput(int gelTier) {
        for (int i = 0; i < inputSlots; i++) {
            int inputSlot = INPUT_START_SLOT + i;
            ItemConversion conversion = findItemConversion(itemHandler.getStackInSlot(inputSlot), gelTier);
            if (!conversion.isEmpty() && findOutputSlot(i, conversion.output()) >= 0) {
                return true;
            }
        }
        return false;
    }

    private int convertInputs(int gelTier) {
        int conversions = 0;
        for (int i = 0; i < inputSlots; i++) {
            if (convertInput(INPUT_START_SLOT + i, gelTier)) {
                conversions++;
            }
        }
        return conversions;
    }

    private void balanceInputSlots() {
        ItemStack template = ItemStack.EMPTY;
        int total = 0;
        for (int i = 0; i < inputSlots; i++) {
            ItemStack stack = itemHandler.getStackInSlot(INPUT_START_SLOT + i);
            if (stack.isEmpty()) {
                continue;
            }
            if (template.isEmpty()) {
                template = stack.copyWithCount(1);
            } else if (!ItemStack.isSameItemSameComponents(template, stack)) {
                return;
            }
            total += stack.getCount();
        }

        if (template.isEmpty()) {
            return;
        }

        int base = total / inputSlots;
        int remainder = total % inputSlots;
        boolean changed = false;
        for (int i = 0; i < inputSlots; i++) {
            int targetCount = base + (i < remainder ? 1 : 0);
            int slot = INPUT_START_SLOT + i;
            ItemStack current = itemHandler.getStackInSlot(slot);
            if (targetCount <= 0) {
                if (!current.isEmpty()) {
                    itemHandler.setStackInSlot(slot, ItemStack.EMPTY);
                    changed = true;
                }
                continue;
            }

            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, template) || current.getCount() != targetCount) {
                itemHandler.setStackInSlot(slot, template.copyWithCount(targetCount));
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private boolean convertInput(int inputSlot, int gelTier) {
        ItemStack inputStack = itemHandler.getStackInSlot(inputSlot);
        ItemConversion conversion = findItemConversion(inputStack, gelTier);
        if (conversion.isEmpty()) return false;

        ItemStack result = applyFortune(conversion);

        int outputSlot = findOutputSlot(inputSlot - INPUT_START_SLOT, result);
        if (outputSlot < 0) return false;

        inputStack.shrink(1);
        itemHandler.setStackInSlot(inputSlot, inputStack);
        insertOutput(outputSlot, result);
        return true;
    }

    private int findOutputSlot(int input, ItemStack result) {
        int preferred = input % outputSlots;
        // The original four paired lanes retain their individual backpressure.
        int candidates = inputSlots == outputSlots ? 1 : outputSlots;
        for (int i = 0; i < candidates; i++) {
            int slot = outputStart() + (preferred + i) % outputSlots;
            if (canOutputToSlot(slot, result)) return slot;
        }
        return -1;
    }

    private boolean canOutputToSlot(int slot, ItemStack result) {
        ItemStack outputStack = itemHandler.getStackInSlot(slot);
        return outputStack.isEmpty() && result.getCount() <= result.getMaxStackSize()
                || (ItemStack.isSameItemSameComponents(outputStack, result) && outputStack.getCount() + result.getCount() <= outputStack.getMaxStackSize());
    }

    private void insertOutput(int slot, ItemStack result) {
        ItemStack outputStack = itemHandler.getStackInSlot(slot);
        if (outputStack.isEmpty()) {
            itemHandler.setStackInSlot(slot, result.copy());
            return;
        }
        outputStack.grow(result.getCount());
        itemHandler.setStackInSlot(slot, outputStack);
    }

    protected ItemConversion findItemConversion(ItemStack inputStack, int gelTier) {
        if (level == null || inputStack.isEmpty() || !(inputStack.getItem() instanceof BlockItem blockItem)) {
            return ItemConversion.EMPTY;
        }

        BlockState inputState = blockItem.getBlock().defaultBlockState();
        for (RecipeHolder<GooSpreadRecipe> recipe : level.getRecipeManager().getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE.get())) {
            GooSpreadRecipe value = recipe.value();
            if (value.getTierRequirement() <= gelTier && value.getInput().equals(inputState)) {
                return createItemConversion(value.getOutput());
            }
        }
        for (RecipeHolder<GooSpreadRecipeTag> recipe : level.getRecipeManager().getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE_TAG.get())) {
            GooSpreadRecipeTag value = recipe.value();
            if (value.getTierRequirement() <= gelTier && inputState.is(value.getInput().getTag())) {
                return createItemConversion(value.getOutput());
            }
        }

        return ItemConversion.EMPTY;
    }

    private ItemConversion createItemConversion(BlockState outputState) {
        ItemStack output = getOutputItemForState(outputState);
        return output.isEmpty()
                ? ItemConversion.EMPTY
                : new ItemConversion(output, outputState.getBlock() instanceof BaseRawOre);
    }

    private ItemStack applyFortune(ItemConversion conversion) {
        ItemStack output = conversion.output().copy();
        int fortuneLevel = UpgradeHelper.countUpgrades(this, UpgradeType.FORTUNE);
        if (!conversion.fortuneAffected() || fortuneLevel <= 0 || level == null) {
            return output;
        }

        int bonus = Math.max(0, level.getRandom().nextInt(fortuneLevel + 2) - 1);
        output.setCount(output.getCount() * (bonus + 1));
        return output;
    }

    public static ItemStack getOutputItemForState(BlockState outputState) {
        if (outputState.is(JDTEBlocks.RAW_ROCKVEIN_IRON_CLUSTER.get())) return new ItemStack(JDTEItems.RAW_ROCKVEIN_IRON.get());
        if (outputState.is(JDTEBlocks.RAW_ASHBLOOM_GOLD_CLUSTER.get())) return new ItemStack(JDTEItems.RAW_ASHBLOOM_GOLD.get());
        if (outputState.is(JDTEBlocks.RAW_STARPRISM_CLUSTER.get())) return new ItemStack(JDTEItems.RAW_STARPRISM.get());
        if (outputState.is(JDTEBlocks.RAW_TIDE_ETCHED_ALLOY_CLUSTER.get())) return new ItemStack(JDTEItems.RAW_TIDE_ETCHED_ALLOY.get());
        if (outputState.is(JDTEBlocks.RAW_FLINTVEIN_COAL_CLUSTER.get())) return new ItemStack(JDTEItems.FLINTVEIN_COAL.get(), 3);
        if (outputState.is(JDTEBlocks.RAW_SCARLET_EMBER_CLUSTER.get())) return new ItemStack(JDTEItems.SCARLET_EMBER.get(), 3);
        if (outputState.is(JDTEBlocks.RAW_STARCROWN_COAL_CLUSTER.get())) return new ItemStack(JDTEItems.STARCROWN_COAL.get(), 3);
        if (outputState.is(JDTEBlocks.RAW_DUSK_ECLIPSE_EMBER_CLUSTER.get())) return new ItemStack(JDTEItems.DUSK_ECLIPSE_EMBER.get(), 3);
        if (outputState.is(Registration.RawFerricoreOre.get())) return new ItemStack(Registration.RawFerricore.get());
        if (outputState.is(Registration.RawBlazegoldOre.get())) return new ItemStack(Registration.RawBlazegold.get());
        if (outputState.is(Registration.RawCelestigemOre.get())) return new ItemStack(Registration.Celestigem.get());
        if (outputState.is(Registration.RawEclipseAlloyOre.get())) return new ItemStack(Registration.RawEclipseAlloy.get());
        if (outputState.is(Registration.RawCoal_T1.get())) return new ItemStack(Registration.Coal_T1.get());
        if (outputState.is(Registration.RawCoal_T2.get())) return new ItemStack(Registration.Coal_T2.get());
        if (outputState.is(Registration.RawCoal_T3.get())) return new ItemStack(Registration.Coal_T3.get());
        if (outputState.is(Registration.RawCoal_T4.get())) return new ItemStack(Registration.Coal_T4.get());

        ItemStack output = new ItemStack(outputState.getBlock().asItem());
        return output.is(Items.AIR) ? ItemStack.EMPTY : output;
    }

    private boolean canConvertFluid(int gelTier) {
        FluidStack result = findFluidConversionResult(gelTier);
        return !result.isEmpty() && outputFluidTank.fill(result, IFluidHandler.FluidAction.SIMULATE) == result.getAmount();
    }

    private boolean convertFluid(int gelTier) {
        FluidStack result = findFluidConversionResult(gelTier);
        if (result.isEmpty() || outputFluidTank.fill(result, IFluidHandler.FluidAction.SIMULATE) != result.getAmount()) {
            return false;
        }

        FluidStack drained = fluidTank.drain(JDTEConfig.COMMON.gelGeneratorFluidConversionAmount.get(), IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() < JDTEConfig.COMMON.gelGeneratorFluidConversionAmount.get()) {
            if (!drained.isEmpty()) {
                fluidTank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            }
            return false;
        }

        outputFluidTank.fill(result, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    protected FluidStack findFluidConversionResult(int gelTier) {
        if (level == null || fluidTank.getFluidAmount() < JDTEConfig.COMMON.gelGeneratorFluidConversionAmount.get()) {
            return FluidStack.EMPTY;
        }

        FluidStack inputStack = fluidTank.getFluid();
        for (RecipeHolder<GooSpreadRecipe> recipe : level.getRecipeManager().getAllRecipesFor(Registration.GOO_SPREAD_RECIPE_TYPE.get())) {
            GooSpreadRecipe value = recipe.value();
            if (value.getTierRequirement() <= gelTier && isInputFluid(value.getInput(), inputStack)) {
                return getOutputFluid(value.getOutput());
            }
        }
        return FluidStack.EMPTY;
    }

    private boolean isInputFluid(BlockState inputState, FluidStack inputStack) {
        return inputState.getBlock() instanceof LiquidBlock && inputState.getFluidState().is(inputStack.getFluid());
    }

    protected FluidStack getOutputFluid(BlockState outputState) {
        if (!(outputState.getBlock() instanceof LiquidBlock liquidBlock)) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(liquidBlock.fluid, JDTEConfig.COMMON.gelGeneratorFluidConversionAmount.get());
    }

    private boolean hasConversionForAnyTier(ItemStack stack) {
        for (int tier = 1; tier <= 4; tier++) {
            if (!findItemConversion(stack, tier).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    protected boolean isValidInputItem(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) {
            return false;
        }
        if (level == null) {
            return true;
        }
        int gelTier = machineGelTier(itemHandler.getStackInSlot(GEL_SLOT));
        return gelTier > 0 ? !findItemConversion(stack, gelTier).isEmpty() : hasConversionForAnyTier(stack);
    }

    public int inputSlots() { return inputSlots; }
    public int outputSlots() { return outputSlots; }
    public int outputStart() { return INPUT_START_SLOT + inputSlots; }

    public boolean isInputIndex(int slot) { return slot >= INPUT_START_SLOT && slot < outputStart(); }
    public boolean isOutputIndex(int slot) { return slot >= outputStart() && slot < MACHINE_SLOTS; }

    public void setClientLayout(int inputs, int totalSlots) {
        int outputs = totalSlots - INPUT_START_SLOT - inputs;
        if (inputs < 1 || inputs > 27 || outputs < 1 || outputs > 27) return;
        if (inputs == inputSlots && outputs == outputSlots) return;
        inputSlots = inputs;
        outputSlots = outputs;
        MACHINE_SLOTS = totalSlots;
        itemHandler.setSize(totalSlots);
    }

    public static boolean isInputSlot(int slot) {
        return slot >= INPUT_START_SLOT && slot < INPUT_START_SLOT + INPUT_SLOTS;
    }

    public static boolean isOutputSlot(int slot) {
        return slot >= OUTPUT_START_SLOT && slot < OUTPUT_START_SLOT + OUTPUT_SLOTS;
    }

    protected int machineGelTier(ItemStack stack) {
        return getGelTier(stack);
    }

    public static boolean isValidGel(ItemStack stack) {
        try {
            return getGelTier(stack) > 0;
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator isValidGel failed: {}", e.toString());
            return false;
        }
    }

    public static int getGelTier(ItemStack stack) {
        try {
            if (stack.is(Registration.GooBlock_Tier4_ITEM.get())) return 4;
            if (stack.is(Registration.GooBlock_Tier3_ITEM.get())) return 3;
            if (stack.is(Registration.GooBlock_Tier2_ITEM.get())) return 2;
            if (stack.is(Registration.GooBlock_Tier1_ITEM.get())) return 1;
            return isJustDynaThingsLoaded() ? JustDynaThingsGooIntegration.getTier(stack) : 0;
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator getGelTier failed: {}", e.toString());
            return 0;
        }
    }

    private static JustDynaThingsGooIntegration.GooType getDynaGooType(ItemStack stack) {
        try {
            return isJustDynaThingsLoaded()
                    ? JustDynaThingsGooIntegration.getType(stack)
                    : JustDynaThingsGooIntegration.GooType.NONE;
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator getDynaGooType failed: {}", e.toString());
            return JustDynaThingsGooIntegration.GooType.NONE;
        }
    }

    private static int getDynaGooEnergyCost(ItemStack stack) {
        try {
            return isJustDynaThingsLoaded() ? JustDynaThingsGooIntegration.getEnergyCostPerTick(stack) : 0;
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator getDynaGooEnergyCost failed: {}", e.toString());
            return 0;
        }
    }

    private static boolean isJustDynaThingsLoaded() {
        return ModList.get().isLoaded(JUST_DYNA_THINGS_MOD_ID);
    }

    public static boolean isValidGelFood(ItemStack foodStack, ItemStack gelStack) {
        try {
            if (getDynaGooType(gelStack) != JustDynaThingsGooIntegration.GooType.NONE) {
                return false;
            }
            if (gelStack.getItem() instanceof BlockItem blockItem
                    && blockItem.getBlock() instanceof com.jdte.common.blocks.CatalysisGooBlock goo) {
                return goo.validRevivalItem(foodStack);
            }
            int tier = getGelTier(gelStack);
            if (tier <= 0) {
                return isAnyGelFood(foodStack);
            }
            return isValidGelFoodForTier(foodStack, tier);
        } catch (Throwable e) {
            LOGGER.warn("[JDTE] GelGenerator isValidGelFood failed: {}", e.toString());
            return false;
        }
    }

    private static boolean isAnyGelFood(ItemStack foodStack) {
        return isValidGelFoodForTier(foodStack, 1)
                || isValidGelFoodForTier(foodStack, 2)
                || isValidGelFoodForTier(foodStack, 3)
                || isValidGelFoodForTier(foodStack, 4);
    }

    private static boolean isValidGelFoodForTier(ItemStack foodStack, int tier) {
        return switch (tier) {
            case 1 -> foodStack.is(JustDireItemTags.GOO_REVIVE_TIER_1);
            case 2 -> foodStack.is(JustDireItemTags.GOO_REVIVE_TIER_2);
            case 3 -> foodStack.is(JustDireItemTags.GOO_REVIVE_TIER_3);
            case 4 -> foodStack.is(JustDireItemTags.GOO_REVIVE_TIER_4);
            default -> false;
        };
    }

    private void resetProgress() {
        if (conversionProgress != 0) {
            conversionProgress = 0;
            setChanged();
        }
    }

    public int getConversionProgress() {
        return conversionProgress;
    }

    public int getConversionProgressMax() {
        return Math.max(1, getEffectiveTickSpeed(tickSpeed));
    }

    public ContainerData getGelGeneratorData() {
        return gelGeneratorData;
    }

    public boolean isAutoBalanceInputs() {
        return autoBalanceInputs;
    }

    public void setAutoBalanceInputs(boolean autoBalanceInputs) {
        this.autoBalanceInputs = autoBalanceInputs;
        markDirtyClient();
    }

    public ContainerData getOutputFluidContainerData() {
        return outputFluidContainerData;
    }

    public JDTEFluidTank getOutputFluidTank() {
        return outputFluidTank;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public int getEffectiveTickSpeed(int original) {
        if (UpgradeHelper.hasUltimateOverclock(this) || UpgradeHelper.hasCreativeUpgrade(this)) return 1;
        if (UpgradeHelper.countUpgrades(this, com.jdte.common.upgrades.UpgradeType.OVERCLOCK) > 0) return Math.max(1, original / 2);
        if (UpgradeHelper.countUpgrades(this, com.jdte.common.upgrades.UpgradeType.UNDERCLOCK) > 0) return original * 2;
        return original;
    }

    @Override
    public int getMaxEnergy() {
        return UpgradeHelper.adjustEnergyCapacity(this, JDTEConfig.COMMON.gelGeneratorEnergyCapacity.get());
    }

    @Override
    public ContainerData getContainerData() {
        return poweredMachineData;
    }

    @Override
    public MachineEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public int getStandardEnergyCost() {
        int adjustedCost = UpgradeHelper.adjustEnergyCost(this, JDTEConfig.COMMON.gelGeneratorEnergyCost.get());
        int fortuneLevel = UpgradeHelper.countUpgrades(this, UpgradeType.FORTUNE);
        long scaledCost = (long) adjustedCost * (100L + (long) fortuneLevel * FORTUNE_ENERGY_PERCENT_PER_LEVEL);
        return (int) Math.min(Integer.MAX_VALUE, (scaledCost + 99L) / 100L);
    }

    protected record ItemConversion(ItemStack output, boolean fortuneAffected) {
        protected static final ItemConversion EMPTY = new ItemConversion(ItemStack.EMPTY, false);

        private boolean isEmpty() {
            return output.isEmpty();
        }
    }

    @Override
    public int getMaxMB() {
        return UpgradeHelper.adjustFluidCapacity(this, JDTEConfig.COMMON.gelGeneratorFluidCapacity.get());
    }

    @Override
    public JDTEFluidTank getFluidTank() {
        return fluidTank;
    }

    @Override
    public FluidContainerData getFluidContainerData() {
        return fluidContainerData;
    }

    @Override
    public FilterBasicHandler getFilterHandler() {
        return getData(Registration.HANDLER_BASIC_FILTER);
    }

    @Override
    public FilterData getFilterData() {
        return filterData;
    }

    @Override
    public RedstoneControlData getRedstoneControlData() {
        return redstoneControlData;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    public IItemHandler getAutomationItemHandler() {
        return automationItemHandler;
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        var inventory = itemHandler.serializeNBT(provider);
        inventory.putInt("InputSlots", inputSlots);
        tag.put("inventory", inventory);
        tag.put("fluidTank", fluidTank.serializeNBT(provider));
        tag.put("outputFluidTank", outputFluidTank.serializeNBT(provider));
        tag.putInt("energy", energyStorage.getEnergyStored());
        tag.putInt("conversionProgress", conversionProgress);
        tag.putInt("fuelUsesRemaining", fuelUsesRemaining);
        tag.putBoolean("autoBalanceInputs", autoBalanceInputs);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("inventory")) {
            loadInventory(tag.getCompound("inventory"), provider);
        }
        if (tag.contains("fluidTank")) {
            fluidTank.deserializeNBT(provider, tag.getCompound("fluidTank"));
        }
        if (tag.contains("outputFluidTank")) {
            outputFluidTank.deserializeNBT(provider, tag.getCompound("outputFluidTank"));
        }
        if (tag.contains("energy")) {
            energyStorage.setEnergy(tag.getInt("energy"));
        }
        if (tag.contains("conversionProgress")) {
            conversionProgress = tag.getInt("conversionProgress");
        }
        if (tag.contains("fuelUsesRemaining")) {
            fuelUsesRemaining = tag.getInt("fuelUsesRemaining");
        }
        if (tag.contains("autoBalanceInputs")) {
            autoBalanceInputs = tag.getBoolean("autoBalanceInputs");
        }
    }

    private void loadInventory(CompoundTag inventoryTag, HolderLookup.Provider provider) {
        ItemStackHandler loaded = new ItemStackHandler(TOTAL_SLOTS);
        loaded.deserializeNBT(provider, inventoryTag);

        boolean legacy = !inventoryTag.contains("InputSlots") && loaded.getSlots() == OLD_TOTAL_SLOTS;
        int inputStart = legacy ? 0 : INPUT_START_SLOT;
        int oldInputs = inventoryTag.contains("InputSlots") ? inventoryTag.getInt("InputSlots") : INPUT_SLOTS;
        oldInputs = Math.clamp(oldInputs, 1, Math.max(1, loaded.getSlots() - inputStart - 1));
        int oldOutputStart = legacy ? OLD_OUTPUT_SLOT : inputStart + oldInputs;
        int oldOutputs = Math.max(0, loaded.getSlots() - oldOutputStart);
        boolean client = level != null && level.isClientSide();
        inputSlots = client ? oldInputs : MachineInventoryLayout.retainedSlots(loaded, inputStart, oldInputs,
                JDTEConfig.COMMON.gelGeneratorInputSlots.get());
        outputSlots = client ? Math.max(1, oldOutputs) : MachineInventoryLayout.retainedSlots(loaded, oldOutputStart, oldOutputs,
                JDTEConfig.COMMON.gelGeneratorOutputSlots.get());
        MACHINE_SLOTS = outputStart() + outputSlots;
        itemHandler.setSize(MACHINE_SLOTS);
        if (!legacy) itemHandler.setStackInSlot(GEL_SLOT, loaded.getStackInSlot(GEL_SLOT));
        itemHandler.setStackInSlot(FOOD_SLOT, loaded.getStackInSlot(legacy ? OLD_FOOD_SLOT : FOOD_SLOT));
        for (int i = 0; i < Math.min(oldInputs, inputSlots); i++) {
            itemHandler.setStackInSlot(INPUT_START_SLOT + i, loaded.getStackInSlot(inputStart + i));
        }
        for (int i = 0; i < Math.min(oldOutputs, outputSlots); i++) {
            itemHandler.setStackInSlot(outputStart() + i, loaded.getStackInSlot(oldOutputStart + i));
        }
    }
}
