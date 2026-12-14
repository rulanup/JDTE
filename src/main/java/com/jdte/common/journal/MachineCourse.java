package com.jdte.common.journal;

import com.jdte.JDTE;
import com.jdte.common.blockentities.*;
import com.jdte.common.autoioconfig.AutoIoConfigHelper;
import com.jdte.common.content.JDTEContentControl;
import com.jdte.common.upgrades.UpgradeHelper;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEDataComponents;
import com.jdte.setup.JDTEFluids;
import com.jdte.setup.JDTEItems;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import static com.jdte.common.journal.MachineCourse.Task.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

/** IDs are an allowlist shared with the client. No block, item or NBT comes from a request. */
public record MachineCourse(String article, String id, Task task) {
    public enum Task { NETWORK, SURVEY, MIX, GROW, GEL, LOOT, CELL, SOLAR, STATION, FEED, SPECIMEN,
        INSTALL, WRENCH, HARVEST, LINK }
    public static final BlockPos POS = BrushClassroom.WALL;
    private static final Map<String, MachineCourse> COURSES = new LinkedHashMap<>();

    static {
        add("parasitic-goo", NETWORK, "goo_controller");
        add("mineral-extractor", SURVEY, "mineral_extractor large_mineral_extractor");
        add("fluid-mixer", MIX, "advanced_fluid_mixer extended_fluid_mixer");
        add("greenhouse", GROW, "greenhouse");
        add("large-greenhouse", HARVEST, "large_greenhouse");
        add("gel-generator", GEL, "extended_gel_generator");
        add("loot-fabricator", LOOT, "loot_fabricator");
        add("creative-energy-cell", CELL, "creative_energy_cell");
        add("solar-panels", SOLAR, "concentrated_solar_panel singularity_solar_panel stellar_fusion_solar_panel dimensional_collapse_solar_panel creative_solar_panel");
        add("player-clone", STATION, "clone_chamber clone_life_support");
        add("life-breeder", FEED, "life_breeder");
        add("bio-factory", SPECIMEN, "bio_factory");
        add("eclipsealloy-wrench", WRENCH, "advanced_item_collector");
        add("upgrades", INSTALL, "advanced_time_accelerator");
        if (net.neoforged.fml.ModList.get().isLoaded("ae2"))
            add("upgrades", LINK, "wireless_access_point");
    }

    private static void add(String article, Task task, String ids) {
        for (String id : ids.split(" ")) COURSES.put(id, new MachineCourse(article, id, task));
    }

    public static MachineCourse find(String id) { return COURSES.get(id); }
    public static Collection<MachineCourse> all() { return Collections.unmodifiableCollection(COURSES.values()); }
    public Block block() {
        return BuiltInRegistries.BLOCK.get(task == LINK ? ResourceLocation.fromNamespaceAndPath("ae2", id) : JDTE.id(id));
    }
    public boolean enabled() {
        return block().asItem() != Items.AIR && JDTEContentControl.current().isBlockEnabled(block());
    }

    public Item material(int index) {
        return switch (task) {
            case NETWORK -> Items.APPLE;
            case STATION -> JDTEFluids.LIFE_FLUID_BUCKET.get();
            case SURVEY -> JDTEItems.MINERAL_SURVEY.get();
            case MIX -> JDTEBlocks.GLOW_GOO.get().asItem();
            case GROW -> Items.WHEAT_SEEDS;
            case GEL -> index == 0 ? JDTEBlocks.ROCKMARROW_GOO.get().asItem() : index == 1 ? Items.SUGAR : Items.IRON_ORE;
            case LOOT -> Items.ZOMBIE_SPAWN_EGG;
            case SPECIMEN -> Items.COW_SPAWN_EGG;
            case FEED -> Items.WHEAT;
            case LINK -> JDTEItems.AE_OUTPUT_UPGRADE.get();
            case WRENCH -> JDTEItems.ECLIPSEALLOY_WRENCH.get();
            case INSTALL -> JDTEItems.RANGE_UPGRADE.get();
            default -> Items.AIR;
        };
    }

    public boolean card() { return task == INSTALL; }

    public int inputs() { return task == GEL ? 3 : material(0) == Items.AIR ? 0 : 1; }

    public static final BlockPos FIRST_CORNER = POS.east().north().below();
    public static final BlockPos SECOND_CORNER = POS.west().north(2).below();

    public void build(ServerLevel level) {
        for (int x=-6; x<=6; x++) for (int z=-7; z<=5; z++) {
            var floor = x == 0 && z == 0 ? Blocks.WAXED_CUT_COPPER
                    : Math.abs(x) == 3 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.SMOOTH_STONE;
            level.setBlock(POS.offset(x,-1,z), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        if (task == HARVEST) {
            level.setBlockAndUpdate(POS.west(2), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(POS.east(2), Blocks.BARREL.defaultBlockState());
            if (level.getBlockEntity(POS.west(2)) instanceof net.minecraft.world.Container input)
                input.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 8));
        }
        if (task == WRENCH) {
            level.setBlockAndUpdate(FIRST_CORNER, Blocks.GOLD_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(SECOND_CORNER, Blocks.EMERALD_BLOCK.defaultBlockState());
        }
        if (task == NETWORK) {
            for (var pos : List.of(POS.east(),POS.west())) {
                level.setBlockAndUpdate(pos,Blocks.BARREL.defaultBlockState());
                com.jdte.common.blocks.GooCoating.paint(level.getChunkAt(pos),List.of(pos),false);
            }
        }
        if (task == CELL) level.setBlockAndUpdate(POS.east(), JDTEBlocks.MINERAL_EXTRACTOR.get().defaultBlockState());

    }

    public void equip(ServerPlayer player) {
        var inventory = player.getInventory();
        inventory.clearContent();
        inventory.selected = 0;
        inventory.setItem(1, new ItemStack(block()));
        for (int i=0; i<inputs(); i++) inventory.setItem(2+i, new ItemStack(material(i), task == FEED ? 2 : 1));
        player.inventoryMenu.broadcastFullState();
        player.connection.send(new ClientboundSetCarriedItemPacket(0));
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    /** Recreate the initial machine using its placement hooks, never copy a live menu or player NBT. */
    public void prepareCheckpoint(ServerPlayer player) {
        var inv = player.getInventory();
        inv.selected = 1;
        try {
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(POS),
                    net.minecraft.core.Direction.UP,POS.below(),false);
            inv.getSelected().useOn(new net.minecraft.world.item.context.UseOnContext(
                    player,net.minecraft.world.InteractionHand.MAIN_HAND,hit));
            if (!player.serverLevel().getBlockState(POS).is(block())) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "jdte.journal.live.retry_place"),false);
            }
        } finally {
            inv.selected = 0;
            player.inventoryMenu.broadcastFullState();
            player.connection.send(new ClientboundSetCarriedItemPacket(0));
        }
    }

    /** Scene supplies are loaded once, after normal multiblock placement. */
    public void supply(ServerLevel level) {
        var machine = level.getBlockEntity(POS);
        if (task != LINK && task != NETWORK && task != SOLAR && task != CELL && block() != JDTEBlocks.CLONE_CHAMBER.get() && !card()) {
            var power = task == HARVEST ? POS.above(2) : id.startsWith("large_") ? POS.east(2) : POS.east();
            level.setBlockAndUpdate(power, JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
        }
        if (machine instanceof LifeBreederBE breeder) {
            breeder.getFluidTank().fill(new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), 8000), EXECUTE);
            breeder.setAreaSettings(1, 1, 1, 2, 0, 0, true);
            for (int z : new int[]{-1, 1}) {
                var cow = net.minecraft.world.entity.EntityType.COW.create(level);
                if (cow == null) continue;
                var pen = POS.east(2).south(z);
                cow.moveTo(pen.getX()+.5, pen.getY(), pen.getZ()+.5, 90, 0);
                cow.setNoAi(true);
                level.addFreshEntity(cow);
            }
        }
        if (machine instanceof FluidMixerBE mixer)
            mixer.inputTankA.fill(fluid("polymorphic",1000), EXECUTE);
        if (machine instanceof GreenhouseBE greenhouse) greenhouse.getFluidTank().fill(fluid("time",8000), EXECUTE);
        if (machine instanceof LargeGreenhouseBE greenhouse) greenhouse.getFluidTank().fill(fluid("time",8000), EXECUTE);
        if (machine instanceof LootFabricatorBE loot) {
            loot.lifeFluidTank.fill(new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(),8000), EXECUTE);
            loot.timeFluidTank.fill(fluid("time",8000), EXECUTE);
        }
    }

    private static FluidStack fluid(String name, int amount) {
        return new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath(
                "justdirethings", name + "_fluid_source")), amount);
    }

    private static boolean contains(IItemHandler handler, int from, Item expected) {
        if (handler == null) return false;
        for (int i=from; i<handler.getSlots(); i++) {
            var stack = handler.getStackInSlot(i);
            if (!stack.isEmpty() && (expected == null || stack.is(expected))) return true;
        }
        return false;
    }

    public boolean filtered(ServerLevel level) {
        return level.getBlockEntity(POS) instanceof GooControllerBE controller
                && controller.wires().stream().anyMatch(w -> w.from().equals(POS.east()) && w.to().equals(POS.west())
                && w.filter().exactOnly() && w.filter().rules().size() == 1 && w.filter().accepts(Items.APPLE));
    }

    public void stock(ServerLevel level) {
        if (level.getBlockEntity(POS.east()) instanceof net.minecraft.world.Container source) {
            source.setItem(0,new ItemStack(Items.APPLE,8));
            source.setItem(1,new ItemStack(Items.COBBLESTONE,8));
            source.setChanged();
        }
    }

    public boolean matches(ServerPlayer player) {
        var be = player.serverLevel().getBlockEntity(POS);
        if (be == null || !be.getBlockState().is(block())) return false;
        if (task == LINK) {
            for (var stack : player.getInventory().items) {
                if (stack.is(material(0)) && com.jdte.common.integrations.ae2.AEOutputNetwork.isLinked(stack)) return true;
            }
            return false;
        }
        if (card() && be instanceof com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE base)
            return contains(UpgradeHelper.getUpgradeHandler(base),0,material(0));
        return switch (be) {
            case AdvancedItemCollectorBE collector -> {
                var area = collector.getAreaAffectingData();
                yield area.xRadius == 1 && area.yRadius == 0 && area.zRadius == .5
                        && area.xOffset == 0 && area.yOffset == -1 && area.zOffset == -2;
            }
            case GooControllerBE core -> filtered(player.serverLevel())
                    && player.serverLevel().getBlockEntity(POS.east()) instanceof net.minecraft.world.Container source
                    && player.serverLevel().getBlockEntity(POS.west()) instanceof net.minecraft.world.Container destination
                    && source.countItem(Items.COBBLESTONE) == 8 && destination.countItem(Items.APPLE) == 8
                    && destination.countItem(Items.COBBLESTONE) == 0;
            case MineralExtractorBE extractor -> extractor.getMachineHandler().getStackInSlot(0).has(JDTEDataComponents.MINERAL_SURVEY.get())
                    && extractor.isSurveySource() && contains(extractor.getMachineHandler(),extractor.outputStartSlot(),null);
            case FluidMixerBE mixer -> mixer.outputTank.getFluidAmount() >= 1000 &&
                    mixer.outputTank.getFluid().is(BuiltInRegistries.FLUID.get(JDTE.id("glow_goo_fluid_source")));
            case GreenhouseBE farm -> contains(farm.getMachineHandler(),GreenhouseBE.OUTPUT_START_SLOT,null);
            case LargeGreenhouseBE farm -> AutoIoConfigHelper.getInputMask(farm) == (1 << 2)
                    && AutoIoConfigHelper.getOutputMask(farm) == (1 << 3)
                    && farm.getMachineHandler().getStackInSlot(0).is(Items.WHEAT_SEEDS)
                    && player.serverLevel().getBlockEntity(POS.east(2)) instanceof net.minecraft.world.Container barrel
                    && barrel.countItem(Items.WHEAT) > 0;
            case GelGeneratorBE gel -> contains(gel.getMachineHandler(),gel.outputStart(),JDTEBlocks.MINERAL_MOTHER_ROCK.get().asItem());
            case LootFabricatorBE loot -> contains(loot.getMachineHandler(),LootFabricatorBE.INPUT_SLOTS,null);
            case CreativeEnergyCellBE cell -> cell.isInstantTransfer() && cell.isIgnoreTransferLimit();
            case SolarPanelBE solar -> solar.canGenerate();
            case CloneStationBE station -> station.tank.getFluidAmount() >= 1000
                    && (block() == JDTEBlocks.CLONE_CHAMBER.get() || station.energy.getEnergyStored() > 0);
            case BioFactoryBE factory -> factory.getMachineHandler().getStackInSlot(0).is(material(0));
            case LifeBreederBE breeder -> breeder.getMode() == LifeBreederBE.Mode.BREED_ONLY
                    && !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class,
                    breeder.getAABB(POS), cow -> cow.isAlive() && cow.isBaby()).isEmpty();
            case AdvancedPotionBrewerBE brewer -> brewer.getFuel() > 0 || brewer.getMachineHandler().getStackInSlot(4).is(Items.BLAZE_POWDER);
            default -> false;
        };
    }
}
