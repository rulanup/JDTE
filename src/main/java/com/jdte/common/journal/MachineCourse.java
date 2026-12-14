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
        INSTALL, WRENCH, HARVEST, LINK, SEND, RECEIVE, POUR, DRAW, WAKE, STABILIZE, INFUSE, VAT, BREW, FERRICORE,
        MILK, CRUSH, EXTRACT, SMELT, AGE, CRYSTAL, SUPPRESS, SILENCE, FREEZE, ROD, CHARGE, COLLECT,
        BREAK, PLACE_BLOCK, SWAP, CLICK, EJECT, SENSE, PUMP, SPRING, BURN, FUEL, ORBS, PACK }
    public static final BlockPos POS = BrushClassroom.WALL;
    private static final Map<String, MachineCourse> COURSES = new LinkedHashMap<>();

    static {
        add("extended-machines", BREAK, "extended_block_breaker");
        add("extended-machines", PLACE_BLOCK, "extended_block_placer");
        add("extended-machines", SWAP, "extended_block_swapper");
        add("extended-machines", CLICK, "extended_clicker");
        add("extended-machines", EJECT, "extended_dropper");
        add("extended-machines", SENSE, "extended_sensor");
        add("extended-machines", PUMP, "extended_fluid_collector");
        add("extended-machines", SPRING, "extended_fluid_placer");
        add("extended-machines", BURN, "extended_generator");
        add("extended-machines", FUEL, "extended_fluid_generator");
        add("extended-machines", ORBS, "extended_experience_holder");
        add("factory-packer", PACK, "factory_packer");
        add("bio-extractor", MILK, "advanced_bio_extractor extended_bio_extractor");
        add("bio-crusher", CRUSH, "advanced_bio_crusher extended_bio_crusher");
        add("life-extractor", EXTRACT, "advanced_life_extractor extended_life_extractor");
        add("time-accelerator", SMELT, "basic_time_accelerator accelerate_furnace extended_time_accelerator");
        add("entity-accelerator", AGE, "advanced_entity_accelerator extended_entity_accelerator");
        add("crystal-incubator", CRYSTAL, "crystal_incubator");
        add("entity-suppressor", SUPPRESS, "entity_suppressor");
        add("range-blocker", SILENCE, "range_blocker");
        add("time-freezer", FREEZE, "time_freezer extended_time_freezer");
        add("charged-lightning-rod", ROD, "charged_lightning_rod");
        add("advanced-energy-transmitter", CHARGE, "advanced_energy_transmitter");
        add("extended-machines", CHARGE, "extended_energy_transmitter");
        add("advanced-item-collector", COLLECT, "collect_drops");
        family(SEND, "item_sender");
        family(RECEIVE, "item_receiver");
        family(POUR, "fluid_sender");
        family(DRAW, "fluid_receiver");
        family(WAKE, "glue_activator");
        family(STABILIZE, "fluid_stabilizer");
        add("infusion-machine", INFUSE, "advanced_infusion_machine extended_infusion_machine");
        add("life-synthesis-vat", VAT, "life_synthesis_vat");
        add("advanced-potion-brewer", BREW, "advanced_potion_brewer");
        add("gel-generator", FERRICORE, "advanced_gel_generator");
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

    private static void family(Task task, String name) {
        add(name.replace('_','-'),task,"basic_"+name+" advanced_"+name+" extended_"+name);
    }

    private static void add(String article, Task task, String ids) {
        for (String id : ids.split(" ")) COURSES.put(id, new MachineCourse(article, id, task));
    }

    public static MachineCourse find(String id) { return COURSES.get(id); }
    public static Collection<MachineCourse> all() { return Collections.unmodifiableCollection(COURSES.values()); }
    // Keep the original installation and wrench replay IDs separate from the new production lessons.
    public String machineId() {
        return switch (id) {
            case "accelerate_furnace" -> "advanced_time_accelerator";
            case "collect_drops" -> "advanced_item_collector";
            default -> id;
        };
    }

    public boolean teaches(String item) {
        return switch (task) {
            case LINK -> item.equals("ae_output_upgrade") || item.equals("advanced_ae_output_upgrade");
            case WRENCH -> item.equals("eclipsealloy_wrench");
            case INSTALL -> item.equals("range_upgrade");
            default -> machineId().equals(item);
        };
    }

    public Block block() {
        return BuiltInRegistries.BLOCK.get(task == LINK ? ResourceLocation.fromNamespaceAndPath("ae2", id) : JDTE.id(machineId()));
    }
    public boolean enabled() {
        return block().asItem() != Items.AIR && JDTEContentControl.current().isBlockEnabled(block());
    }

    public Item material(int index) {
        return switch (task) {
            case MILK -> Items.COW_SPAWN_EGG;
            case SMELT, AGE, CRYSTAL -> fluid("time",1000).getFluid().getBucket();
            case BREAK -> Items.IRON_PICKAXE;
            case PLACE_BLOCK -> Items.COBBLESTONE;
            case CLICK -> Items.IRON_AXE;
            case EJECT -> Items.APPLE;
            case SENSE -> Items.GOLD_BLOCK;
            case BURN -> Items.COAL;
            case FUEL -> BuiltInRegistries.ITEM.get(JDTE.id("flintvein_fuel_bucket"));
            case COLLECT, SWAP -> Items.REDSTONE_BLOCK;
            case NETWORK, SEND, INFUSE -> Items.APPLE;
            case POUR, DRAW, SPRING -> Items.WATER_BUCKET;
            case WAKE -> Items.SUGAR;
            case STABILIZE -> JDTEItems.TIME_FLUID_CATALYST.get();
            case VAT -> Items.WHEAT;
            case BREW -> index == 0 ? Items.BLAZE_POWDER : index == 1 ? Items.NETHER_WART : Items.POTION;
            case FERRICORE -> index == 0 ? com.direwolf20.justdirethings.setup.Registration.GooBlock_Tier1_ITEM.get()
                    : index == 1 ? Items.SUGAR : Items.IRON_BLOCK;
            case STATION -> JDTEFluids.LIFE_FLUID_BUCKET.get();
            case SURVEY -> JDTEItems.MINERAL_SURVEY.get();
            case MIX -> JDTEBlocks.GLOW_GOO.get().asItem();
            case GROW -> Items.WHEAT_SEEDS;
            case GEL -> index == 0 ? JDTEBlocks.ROCKMARROW_GOO.get().asItem() : index == 1 ? Items.SUGAR : Items.IRON_ORE;
            case LOOT -> Items.ZOMBIE_SPAWN_EGG;
            case SPECIMEN -> index == 0 ? Items.COW_SPAWN_EGG : Items.WHEAT;
            case FEED -> Items.WHEAT;
            case LINK -> JDTEItems.AE_OUTPUT_UPGRADE.get();
            case WRENCH, PACK -> JDTEItems.ECLIPSEALLOY_WRENCH.get();
            case INSTALL -> JDTEItems.RANGE_UPGRADE.get();
            default -> Items.AIR;
        };
    }

    public boolean usesWrench() { return task == WRENCH || task == PACK; }

    public boolean card() { return task == INSTALL; }

    public int inputs() {
        return switch (task) {
            case GEL, FERRICORE, BREW -> 3;
            case SPECIMEN -> 2;
            default -> material(0) == Items.AIR ? 0 : 1;
        };
    }

    public boolean inputSlot(int index, int slot) {
        return switch (task) {
            case GEL, FERRICORE, SPECIMEN -> slot == index;
            case BREW -> slot == (index == 0 ? 4 : index == 1 ? 3 : 0);
            default -> true;
        };
    }


    public static final BlockPos FIRST_CORNER = POS.east().north().below();
    public static final BlockPos SECOND_CORNER = POS.west().north(2).below();

    public void build(ServerLevel level) {
        for (int x=-6; x<=6; x++) for (int z=-7; z<=5; z++) {
            var floor = x == 0 && z == 0 ? Blocks.WAXED_CUT_COPPER
                    : Math.abs(x) == 3 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : Blocks.SMOOTH_STONE;
            level.setBlock(POS.offset(x,-1,z), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        switch (task) {
            case CLICK -> level.setBlockAndUpdate(POS.west(), Blocks.OAK_LOG.defaultBlockState());
            case BREAK -> level.setBlockAndUpdate(POS.west(), Blocks.IRON_ORE.defaultBlockState());
            case SPRING, PUMP -> level.setBlockAndUpdate(POS.west().below(),
                    (task == SPRING ? Blocks.AIR : Blocks.WATER).defaultBlockState());
            case SENSE -> level.setBlockAndUpdate(POS.above(), Blocks.REDSTONE_LAMP.defaultBlockState());
            case SWAP -> {
                level.setBlockAndUpdate(POS.west(4),block().defaultBlockState());
                level.setBlockAndUpdate(POS.west(4).above(),JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
                level.setBlockAndUpdate(POS.west(2),Blocks.EMERALD_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(POS.east(2),Blocks.GOLD_BLOCK.defaultBlockState());
            }
            default -> {}
        }
        if (task == COLLECT) {
            var pos = POS.west();
            level.setBlockAndUpdate(pos, Blocks.DROPPER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.DropperBlock.FACING, net.minecraft.core.Direction.NORTH));
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container dropper)
                dropper.setItem(0,new ItemStack(Items.APPLE));
        }
        if (task == SMELT) {
            level.setBlockAndUpdate(POS.west(), Blocks.FURNACE.defaultBlockState());
            if (level.getBlockEntity(POS.west()) instanceof net.minecraft.world.Container furnace) {
                furnace.setItem(0, new ItemStack(Items.RAW_IRON, 3));
                furnace.setItem(1, new ItemStack(Items.COAL));
            }
        }
        if (task == CHARGE) level.setBlockAndUpdate(POS.west(2), JDTEBlocks.MINERAL_EXTRACTOR.get().defaultBlockState());
        if (task == CRYSTAL) {
            level.setBlockAndUpdate(POS.west(), Blocks.BUDDING_AMETHYST.defaultBlockState());
            level.setBlockAndUpdate(POS.west().above(), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        if (task == SEND || task == RECEIVE) {
            level.setBlockAndUpdate(POS.west(),Blocks.BARREL.defaultBlockState());
            if (task == RECEIVE && level.getBlockEntity(POS.west()) instanceof net.minecraft.world.Container source)
                source.setItem(0,new ItemStack(Items.APPLE,8));
        }
        if (task == POUR || task == DRAW) {
            var partner = task == POUR ? JDTEBlocks.ADVANCED_FLUID_RECEIVER.get() : JDTEBlocks.ADVANCED_FLUID_SENDER.get();
            level.setBlockAndUpdate(POS.west(),partner.defaultBlockState());
        }
        if (task == WAKE) level.setBlockAndUpdate(POS.west(),JDTEBlocks.ROCKMARROW_GOO.get().defaultBlockState()
                .setValue(com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base.ALIVE,false));
        if (task == STABILIZE) level.setBlockAndUpdate(POS.west().below(),Blocks.WATER.defaultBlockState());
        if (task == HARVEST) {
            level.setBlockAndUpdate(POS.west(2), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(POS.east(2), Blocks.BARREL.defaultBlockState());
            if (level.getBlockEntity(POS.west(2)) instanceof net.minecraft.world.Container input)
                input.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 8));
        }
        if (usesWrench()) {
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
        for (int i=0; i<inputs(); i++) {
            var stack = new ItemStack(material(i),task == FEED ? 2 : task == SEND || task == VAT ? 8 : 1);
            if (stack.is(Items.POTION)) stack.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                    new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.WATER));
            inventory.setItem(2+i, stack);
        }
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
        if (task != LINK && task != NETWORK && task != SOLAR && task != CELL && task != BURN && task != FUEL && block() != JDTEBlocks.CLONE_CHAMBER.get() && !card()) {
            var power = task == CHARGE ? POS.relative(machine.getBlockState().getValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING))
                    : task == HARVEST || task == VAT ? POS.above(2) : id.startsWith("large_") ? POS.east(2) : POS.east();
            level.setBlockAndUpdate(power, JDTEBlocks.CREATIVE_ENERGY_CELL.get().defaultBlockState());
        }
        if (machine instanceof com.direwolf20.justdirethings.common.blockentities.basebe.AreaAffectingBE area
                && switch (task) { case WAKE, STABILIZE, SEND, RECEIVE, POUR, DRAW -> true; default -> false; })
            area.setAreaSettings(0,0,0,-1,task == STABILIZE ? -1 : 0,0,true);
        if (machine instanceof com.direwolf20.justdirethings.common.blockentities.basebe.AreaAffectingBE area) {
            switch (task) {
                case SWAP -> {
                    area.setAreaSettings(0,0,0,2,0,0,true);
                    if (level.getBlockEntity(POS.west(4)) instanceof ExtendedBlockSwapperBE partner
                            && machine instanceof ExtendedBlockSwapperBE swapper) {
                        partner.setAreaSettings(0,0,0,2,0,0,true);
                        swapper.handleConnection(partner.getGlobalPos());
                    }
                }
                case ORBS -> {
                    var pit = POS.west(2).below();
                    level.setBlockAndUpdate(pit, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pit.below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(pit.above(), Blocks.GLASS.defaultBlockState());
                    area.setAreaSettings(0,0,0,-2,-1,0,true);
                    net.minecraft.world.entity.ExperienceOrb.award(level,Vec3.atCenterOf(pit),7);
                }
                case PUMP, SPRING -> area.setAreaSettings(0,0,0,-1,-1,0,true);
                case BREAK, CLICK, EJECT, PLACE_BLOCK, SENSE, SMELT, CRYSTAL -> area.setAreaSettings(0,0,0,-1,0,0,true);
                case CHARGE -> area.setAreaSettings(0,0,0,-2,0,0,true);
                case MILK, CRUSH, EXTRACT, AGE -> area.setAreaSettings(1,1,1,-2,0,0,true);
                case COLLECT -> {
                    level.setBlockAndUpdate(POS.below(), Blocks.BARREL.defaultBlockState());
                    area.setAreaSettings(2,2,2,0,0,-2,true);
                }
                default -> {}
            }
        }
        if (machine instanceof AdvancedEntityAcceleratorBE accelerator) accelerator.setMultiplier(16);
        if (task == AGE || task == EXTRACT || task == CRUSH) {
            var calf = net.minecraft.world.entity.EntityType.COW.create(level);
            if (calf != null) {
                calf.moveTo(Vec3.atBottomCenterOf(POS.west(2)));
                if (task == AGE) calf.setAge(-800);
                calf.setNoAi(true);
                level.addFreshEntity(calf);
            }
        }
        if (machine instanceof InfusionMachineBE infuser)
            infuser.getFluidTank().fill(new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(),1000),EXECUTE);
        if (machine instanceof AdvancedPotionBrewerBE brewer) brewer.getTimeFluidTank().fill(fluid("time",8000),EXECUTE);
        if (machine instanceof BioFactoryBE factory) {
            factory.getTimeFluidTank().fill(fluid("time",8000),EXECUTE);
            factory.setMultiplier(8);
        }
        if (machine instanceof LifeSynthesisVatBE vat) {
            vat.getNutrientTank().fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,8000),EXECUTE);
            vat.getTimeFluidTank().fill(fluid("time",8000),EXECUTE);
            vat.setMultiplier(8);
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
        var level = player.serverLevel();
        if (task == PACK && be instanceof FactoryPackerBE packer) {
            return packer.getAABB(POS).equals(net.minecraft.world.phys.AABB.encapsulatingFullBlocks(FIRST_CORNER,SECOND_CORNER));
        }
        if (task == COLLECT) return level.getBlockEntity(POS.below()) instanceof net.minecraft.world.Container barrel
                && barrel.countItem(Items.APPLE) > 0;
        if (task == CHARGE) return level.getBlockEntity(POS.west(2)) instanceof MineralExtractorBE target
                && target.getEnergyStorage().getEnergyStored() > 0;
        return switch (be) {
            case ExtendedBlockBreakerBE breaker -> level.isEmptyBlock(POS.west()) && breaker.getTool().is(Items.IRON_PICKAXE);
            case ExtendedBlockPlacerBE placer -> level.getBlockState(POS.west()).is(Blocks.COBBLESTONE);
            case ExtendedClickerBE clicker -> level.getBlockState(POS.west()).is(Blocks.STRIPPED_OAK_LOG);
            case ExtendedBlockSwapperBE swapper -> level.getBlockState(POS.west(2)).is(Blocks.GOLD_BLOCK)
                    && level.getBlockState(POS.east(2)).is(Blocks.EMERALD_BLOCK);
            case ExtendedDropperBE dropper -> !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(POS.west()).inflate(2), item -> item.getItem().is(Items.APPLE)).isEmpty();
            case ExtendedSensorBE sensor -> sensor.emitRedstone && level.getBlockState(POS.west()).is(Blocks.GOLD_BLOCK);
            case ExtendedFluidCollectorBE pump -> pump.getFluidTank().getFluidAmount() >= 1000;
            case ExtendedFluidPlacerBE placer -> level.getFluidState(POS.west().below()).isSource();
            case ExtendedGeneratorBE generator -> generator.getEnergyStorage().getEnergyStored() > 0;
            case ExtendedFluidGeneratorBE generator -> generator.getEnergyStorage().getEnergyStored() > 0;
            case ExtendedExperienceHolderBE holder -> holder.collectExp && holder.exp > 0;
            case BioExtractorBE extractor -> extractor.getFluidTank().getFluidAmount() >= 1000;
            case LifeExtractorBE extractor -> !extractor.getFluidTank().isEmpty();
            case BioCrusherBE crusher -> !crusher.getFluidTank().isEmpty();
            case EntitySuppressorBE suppressor -> suppressor.getMode() == EntitySuppressorBE.Mode.BLOCK_ENTITY;
            case RangeBlockerBE blocker -> blocker.getMode() == RangeBlockerBE.Mode.SILENCE;
            case TimeFreezerBE freezer -> !freezer.isWeatherFreezeEnabled() && freezer.isTimeFreezeEnabled();
            case ChargedLightningRodBE rod -> !rod.isLightningSoundEnabled() && rod.isLightningRenderEnabled();
            case CrystalIncubatorBE incubator -> contains(incubator.getMachineHandler(),0,Items.AMETHYST_SHARD);
            case TimeAcceleratorBE accelerator -> level.getBlockEntity(POS.west()) instanceof net.minecraft.world.Container furnace
                    && furnace.countItem(Items.IRON_INGOT) == 3 && !accelerator.getFluidTank().isEmpty();
            case AdvancedEntityAcceleratorBE accelerator -> !level.getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class,
                    accelerator.getAABB(POS), cow -> cow.isAlive() && !cow.isBaby()).isEmpty();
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
            case ItemSenderBE sender -> player.serverLevel().getBlockEntity(POS.west()) instanceof net.minecraft.world.Container out
                    && out.countItem(Items.APPLE) == 8 && !contains(sender.getMachineHandler(),0,Items.APPLE);
            case ItemReceiverBE receiver -> contains(receiver.getMachineHandler(),0,Items.APPLE)
                    && player.serverLevel().getBlockEntity(POS.west()) instanceof net.minecraft.world.Container in && in.isEmpty();
            case FluidSenderBE sender -> player.serverLevel().getBlockEntity(POS.west()) instanceof FluidReceiverBE dest
                    && dest.getFluidTank().getFluidAmount() == 1000 && sender.getFluidTank().isEmpty();
            case FluidReceiverBE receiver -> receiver.getFluidTank().getFluidAmount() == 1000;
            case GlueActivatorBE activator -> {
                var goo = player.serverLevel().getBlockState(POS.west());
                yield goo.is(JDTEBlocks.ROCKMARROW_GOO.get())
                        && goo.getValue(com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base.ALIVE);
            }
            case FluidStabilizerBE stabilizer -> player.serverLevel().getFluidState(POS.west().below()).is(fluid("time",1).getFluid());
            case InfusionMachineBE infuser -> contains(infuser.getMachineHandler(),1,JDTEItems.LIFE_APPLE.get());
            case LifeSynthesisVatBE vat -> vat.getLifeFluidTank().getFluidAmount() >= 250;
            case GelGeneratorBE gel -> contains(gel.getMachineHandler(),gel.outputStart(),
                    task == FERRICORE ? null : JDTEBlocks.MINERAL_MOTHER_ROCK.get().asItem());
            case LootFabricatorBE loot -> contains(loot.getMachineHandler(),LootFabricatorBE.INPUT_SLOTS,null);
            case CreativeEnergyCellBE cell -> cell.isInstantTransfer() && cell.isIgnoreTransferLimit();
            case SolarPanelBE solar -> solar.canGenerate();
            case CloneStationBE station -> station.tank.getFluidAmount() >= 1000
                    && (block() == JDTEBlocks.CLONE_CHAMBER.get() || station.energy.getEnergyStored() > 0);
            case BioFactoryBE factory -> factory.getProductFluidTank().getFluidAmount() >= 1000;
            case LifeBreederBE breeder -> breeder.getMode() == LifeBreederBE.Mode.BREED_ONLY
                    && !player.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cow.class,
                    breeder.getAABB(POS), cow -> cow.isAlive() && cow.isBaby()).isEmpty();
            case AdvancedPotionBrewerBE brewer -> {
                boolean brewed = false;
                for (int i = 0; i < brewer.getMachineHandler().getSlots(); i++) {
                    var potion = brewer.getMachineHandler().getStackInSlot(i).get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                    if (potion != null && potion.is(net.minecraft.world.item.alchemy.Potions.AWKWARD)) brewed = true;
                }
                yield brewed;
            }
            default -> false;
        };
    }
}
