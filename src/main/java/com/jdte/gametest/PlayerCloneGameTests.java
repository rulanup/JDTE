package com.jdte.gametest;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.manager.CloneLaborManager;
import com.jdte.common.manager.PlayerCloneManager;
import com.jdte.common.player.PlayerCloneAccessories;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.CloneLaborHelper;
import com.jdte.common.items.CloneLaborModuleItem;
import com.jdte.common.items.CloneLaborModuleItem.Action;
import com.jdte.setup.JDTEDataComponents;
import net.minecraft.core.Direction;
import com.jdte.common.player.PlayerCloneRecording;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEItems;
import com.jdte.setup.JDTEBlocks;
import com.jdte.setup.JDTEFluids;
import com.jdte.common.blockentities.CloneStationBE;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("jdte")
@PrefixGameTestTemplate(false)
public final class PlayerCloneGameTests {
    private static final BlockPos FEET = new BlockPos(1, 2, 1);
    private static final BlockPos CROP = FEET.east();

    private PlayerCloneGameTests() {}

    @GameTest(template = "solar_empty")
    public static void cloneAdvancesHeldItemUseOnce(GameTestHelper helper) {
        var shell = shell(helper);
        var actor = actor(helper, shell);
        try {
            actor.getInventory().setItem(0, new ItemStack(Items.APPLE));
            actor.getFoodData().setFoodLevel(10);
            actor.act(PlayerCloneRecording.USE, shell);
            helper.assertTrue(actor.isUsingItem(), "Clone started eating");
            int remaining = actor.getUseItemRemainingTicks();
            actor.act(PlayerCloneRecording.USE, shell);
            helper.assertTrue(actor.getUseItemRemainingTicks() == remaining - 1, "Held use advanced exactly once");
            actor.act(0, shell);
            helper.assertTrue(!actor.isUsingItem(), "Releasing use stopped eating");
        } finally {
            actor.dispose();
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneLaborModules(GameTestHelper helper) {
        var shell = shell(helper);
        var actor = actor(helper, shell);
        try {
            plant(helper);
            helper.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
            var bag = actor.getInventory();
            bag.setItem(1, new ItemStack(JDTEItems.RECOVERY_MODULE.get()));
            bag.setItem(2, new ItemStack(JDTEItems.HARVEST_MODULE.get()));
            bag.setItem(9, new ItemStack(Items.WHEAT_SEEDS, 4));
            var drop = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(), actor.getX(), actor.getY(),
                    actor.getZ(), new ItemStack(Items.DIAMOND));
            helper.getLevel().addFreshEntity(drop);
            CloneLaborHelper.work(actor, CloneLaborHelper.modules(actor, 0), 2, false);
            helper.assertTrue(bag.countItem(Items.DIAMOND) == 1 && cropAge(helper) == 7, "One module on entry clone");
            CloneLaborHelper.work(actor, CloneLaborHelper.modules(actor, 1), 2, false);
            helper.assertTrue(cropAge(helper) == 0 && bag.countItem(Items.WHEAT_SEEDS) == 3, "Harvest and replant with one seed");
        } finally {
            actor.dispose();
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneLaborArea(GameTestHelper helper) {
        var shell = shell(helper);
        var actor = actor(helper, shell);
        try {
            helper.setBlock(FEET.below(), Blocks.FARMLAND);
            actor.setPos(actor.position().add(0, -.0625, 0));
            plant(helper);
            helper.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
            var module = new ItemStack(JDTEItems.HARVEST_MODULE.get());
            actor.getInventory().setItem(0, module);
            actor.getInventory().setItem(9, new ItemStack(Items.WHEAT_SEEDS, 4));
            var floor = helper.absolutePos(FEET.below());
            CloneLaborModuleItem.select(actor, Action.PICK, floor, Direction.UP);
            CloneLaborModuleItem.select(actor, Action.PICK, floor, Direction.UP);
            var area = module.copy().get(JDTEDataComponents.LABOR_AREA.get());
            helper.assertTrue(area != null && area.complete() && area.min().equals(floor), "Bound module retains its selection");
            CloneLaborHelper.work(actor, CloneLaborHelper.modules(actor, 0), 2, false);
            helper.assertTrue(cropAge(helper) == 7, "Crop outside selection was untouched");
            CloneLaborModuleItem.select(actor, Action.EXPAND, BlockPos.ZERO, Direction.EAST);
            CloneLaborHelper.work(actor, CloneLaborHelper.modules(actor, 0), 2, false);
            helper.assertTrue(cropAge(helper) == 0, "Single-layer farmland selection includes the crop");
            CloneLaborModuleItem.select(actor, Action.CLEAR, BlockPos.ZERO, Direction.UP);
            helper.assertTrue(!module.has(JDTEDataComponents.LABOR_AREA.get()), "Cleared area");
        } finally {
            actor.dispose();
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 320)
    public static void cloneWorksAroundWall(GameTestHelper helper) {
        var shell = shell(helper);
        var actor = actor(helper, shell);
        for (var floor : BlockPos.betweenClosed(1, 1, 1, 5, 1, 5)) helper.setBlock(floor.immutable(), Blocks.STONE);
        for (var wall : BlockPos.betweenClosed(3, 2, 1, 3, 3, 3)) helper.setBlock(wall.immutable(), Blocks.STONE);
        var mature = FEET.east(4);
        var empty = mature.south();
        helper.setBlock(mature.below(), Blocks.FARMLAND);
        helper.setBlock(mature, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        helper.setBlock(empty.below(), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
        var level = helper.getLevel();
        var area = new CloneLaborModuleItem.Area(level.dimension().location(), helper.absolutePos(FEET.below()),
                helper.absolutePos(mature.south(4).below()), true);
        var harvest = new ItemStack(JDTEItems.HARVEST_MODULE.get());
        harvest.set(JDTEDataComponents.LABOR_AREA.get(), area);
        var bag = actor.getInventory();
        bag.setItem(1, harvest);
        bag.setItem(9, new ItemStack(Items.WHEAT_SEEDS, 8));
        var labor = new CloneLaborManager(actor);
        helper.startSequence().thenExecuteFor(130, () -> {
            var modules = CloneLaborHelper.modules(actor, 1);
            actor.setPickupModule(modules.harvest());
            actor.act(labor.tick(modules), shell, true);
        }).thenExecute(() -> {
            helper.assertTrue(helper.getBlockState(mature).is(Blocks.WHEAT) && helper.getBlockState(mature).getValue(CropBlock.AGE) < 7,
                    "Worker failed to walk around wall and replant, position " + actor.position());
            helper.assertBlockPresent(Blocks.WHEAT, empty);
            helper.assertTrue(bag.countItem(Items.WHEAT) >= 1, "Harvest module retrieved its crop without Recovery");
            var recovery = new ItemStack(JDTEItems.RECOVERY_MODULE.get());
            recovery.set(JDTEDataComponents.LABOR_AREA.get(), area);
            bag.setItem(1, recovery);
            for (var pos : new BlockPos[]{FEET.south(4), FEET.south(4).west()}) {
                var target = Vec3.atBottomCenterOf(helper.absolutePos(pos));
                var drop = new net.minecraft.world.entity.item.ItemEntity(level, target.x, target.y, target.z,
                        new ItemStack(pos.getX() == 1 ? Items.DIAMOND : Items.EMERALD));
                drop.setNoGravity(true);
                drop.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(drop);
            }
        }).thenExecuteFor(130, () -> {
            var modules = CloneLaborHelper.modules(actor, 1);
            actor.setPickupModule(modules.recovery());
            actor.act(labor.tick(modules), shell, true);
        }).thenExecute(() -> {
            try {
                helper.assertTrue(bag.countItem(Items.DIAMOND) == 1 && bag.countItem(Items.EMERALD) == 0,
                        "Worker must collect only in-range drops, position " + actor.position());
            } finally {
                actor.dispose();
            }
        }).thenSucceed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneTriggersSquatGrow(GameTestHelper helper) {
        if (ModList.get().isLoaded("squatgrow")) {
            var shell = shell(helper);
            var actor = actor(helper, shell);
            try {
                plant(helper);
                for (int i = 0; i < 32 && cropAge(helper) == 0; i++) {
                    actor.act(0, shell);
                    actor.act(PlayerCloneRecording.SNEAK, shell);
                }
                helper.assertTrue(cropAge(helper) > 0, "Repeated crouch edges grew the crop");
                plant(helper);
                actor.act(PlayerCloneRecording.SNEAK, shell);
                helper.assertTrue(cropAge(helper) == 0, "Holding crouch did not retrigger growth");
            } finally {
                actor.dispose();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneTicksProjectEHarvestBandInOffhand(GameTestHelper helper) {
        if (ModList.get().isLoaded("projecte")) {
            var shell = shell(helper);
            var actor = actor(helper, shell);
            try {
                var band = projectEItem("harvest_goddess_band");
                plant(helper);
                actor.getInventory().setItem(9, band);
                for (int i = 0; i < 8; i++) {
                    actor.act(0, shell);
                }
                helper.assertTrue(cropAge(helper) == 0, "Harvest band is inactive in the main backpack");
                actor.getInventory().setItem(9, ItemStack.EMPTY);
                actor.getInventory().setItem(Inventory.SLOT_OFFHAND, band);
                for (int i = 0; i < 512 && cropAge(helper) == 0; i++) {
                    actor.act(0, shell);
                }
                helper.assertTrue(cropAge(helper) > 0, "Harvest band grew the crop from the offhand");
            } finally {
                actor.dispose();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneRestoresTicksAndSavesProjectECurio(GameTestHelper helper) {
        if (ModList.get().isLoaded("curios") && ModList.get().isLoaded("projecte")) {
            var shell = shell(helper);
            var actor = actor(helper, shell);
            try {
                checkProjectECurio(helper, actor, shell);
            } finally {
                actor.dispose();
            }
        }
        helper.succeed();
    }

    private static void checkProjectECurio(GameTestHelper helper, PlayerCloneActor actor, PlayerCloneEntity shell) {
        PlayerCloneData data = new PlayerCloneData();
        data.place(PlayerCloneData.Position.of(actor));
        var key = new PlayerCloneAccessories.Key("belt", 0, false);
        var unavailable = new PlayerCloneAccessories.Key("belt", 50, false);
        data.parkedBody().accessories().add(key.save(projectEItem("repair_talisman"), actor.registryAccess()));
        data.parkedBody().accessories().add(unavailable.save(new ItemStack(Items.DIAMOND), actor.registryAccess()));

        var equipment = PlayerCloneAccessories.loadAutomation(actor, data.parkedBody().accessories());
        helper.assertTrue(equipment != null, "Clone has a Curios inventory");
        try {
            var pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
            pickaxe.setDamageValue(20);
            actor.getInventory().setItem(0, pickaxe);
            actor.act(0, shell);
            helper.assertTrue(pickaxe.getDamageValue() < 20, "Equipped ProjectE Curio repaired a tool");

            PlayerCloneAccessories.find(actor).set(key, ItemStack.EMPTY);
            equipment.save(data);
            var saved = data.parkedBody().accessories();
            helper.assertTrue(saved.size() == 1 && PlayerCloneAccessories.Key.read(saved.getCompound(0)).equals(unavailable),
                    "The saved inventory retained only the unavailable accessory");
        } finally {
            equipment.release();
        }
    }

    @GameTest(template = "solar_empty")
    public static void cloneBackpackAcceptsItemsDuringAndAfterPlayback(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "CloneMenuTest");
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        player.connection = new ServerGamePacketListenerImpl(player.server, connection, player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        var data = player.getData(JDTEAttachments.PLAYER_CLONE);
        var pos = shell(helper).position();
        player.setPos(pos.add(0, 0, 1));
        player.getInventory().setItem(0, new ItemStack(JDTEItems.PLAYER_CLONE_MODULE.get()));
        var stack = ModList.get().isLoaded("projecte") ? projectEItem("harvest_goddess_band") : new ItemStack(Items.DIAMOND);
        var expected = stack.copy();
        player.getInventory().setItem(9, stack);
        data.place(new PlayerCloneData.Position(helper.getLevel().dimension(), pos.x, pos.y, pos.z, 0, 0));
        try {
            PlayerCloneContainer.open(player);
            helper.assertTrue(player.containerMenu instanceof PlayerCloneContainer, "Clone panel opened");
            var menu = (PlayerCloneContainer) player.containerMenu;
            int source = menu.slots.stream().filter(slot -> slot.container == player.getInventory()
                            && slot.getContainerSlot() == 9).findFirst().orElseThrow().index;
            helper.assertTrue(menu.clickMenuButton(player, PlayerCloneAutomationManager.STANCE + 4),
                    "Clone began a sustained action");
            menu.clicked(source, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(player.getInventory().getItem(9).isEmpty()
                            && ItemStack.matches(PlayerCloneAutomationManager.runtimeInventory(player).getItem(9), expected),
                    "Shift-click put a live stack in the executing clone's backpack");
            menu.clickMenuButton(player, PlayerCloneAutomationManager.STOP);
            menu.broadcastChanges();
            helper.assertTrue(menu.getSlot(0).hasItem(), "Stopped clone showed the saved stack");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            helper.assertTrue(ItemStack.matches(menu.getCarried(), expected) && !menu.getSlot(0).hasItem(),
                    "Idle clone can return the item with a regular click");
            menu.clicked(0, 0, ClickType.PICKUP, player);
            var saved = new Inventory(player);
            data.parkedBody().loadInto(saved);
            helper.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(saved.getItem(9), expected),
                    "A regular click put the item back and persisted it");
            if (ModList.get().isLoaded("projecte")) {
                int offhand = menu.slots.stream().filter(slot -> slot.container != player.getInventory()
                                && slot.getContainerSlot() == Inventory.SLOT_OFFHAND).findFirst().orElseThrow().index;
                menu.clicked(0, 0, ClickType.PICKUP, player);
                menu.clicked(offhand, 0, ClickType.PICKUP, player);
                plant(helper);
                for (int i = 0; i < 512 && cropAge(helper) == 0; i++) {
                    PlayerCloneAutomationManager.tickBodies();
                }
                helper.assertTrue(PlayerCloneAutomationManager.status(player) == 0 && cropAge(helper) > 0,
                        "A deployed, idle clone's offhand Harvest Goddess Band grew the crop");
            }
            var recovery = new ItemStack(JDTEItems.RECOVERY_MODULE.get());
            var floor = helper.absolutePos(FEET.below());
            recovery.set(JDTEDataComponents.LABOR_AREA.get(), new CloneLaborModuleItem.Area(
                    level.dimension().location(), floor, floor.east(4), true));
            player.getInventory().setItem(9, recovery);
            menu.clicked(source, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(data.work.command == PlayerCloneAutomationManager.LABOR, "Bound module starts an idle worker");
            menu.clickMenuButton(player, PlayerCloneAutomationManager.STOP);
            menu.broadcastChanges();
            menu.clicked(source, 0, ClickType.PICKUP, player);
            helper.assertTrue(data.work.command == 0, "Unrelated inventory clicks respect manual stop");
        } finally {
            player.closeContainer();
            PlayerCloneManager.store(player);
            channel.finishAndReleaseAll();
        }
        helper.succeed();
    }

    private static ItemStack projectEItem(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("projecte", path)));
    }

    @GameTest(template = "solar_empty")
    public static void independentClones(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "CloneRosterTest");
        var owner = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        owner.connection = new ServerGamePacketListenerImpl(owner.server, connection, owner,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        var position = shell(helper).position();
        owner.setPos(position.add(0, 0, 1));
        owner.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24);
        owner.getAttribute(Attributes.ARMOR).setBaseValue(20);
        owner.setHealth(24);
        owner.getInventory().setItem(0, new ItemStack(JDTEItems.PLAYER_CLONE_MODULE.get()));
        for (int i = 0; i < 60; i++) {
            owner.tick();
        }
        var data = owner.getData(JDTEAttachments.PLAYER_CLONE);
        data.place(new PlayerCloneData.Position(level.dimension(), position.x(), position.y(), position.z(), 0, 0));
        var pos = helper.absolutePos(CROP);
        level.setBlockAndUpdate(pos, JDTEBlocks.CLONE_CHAMBER.get().defaultBlockState());
        var chamber = (CloneStationBE) level.getBlockEntity(pos);
        var core = new ItemStack(JDTEItems.CONSCIOUSNESS_CORE.get());
        owner.getInventory().setItem(1, core);
        owner.getInventory().setItem(3, new ItemStack(JDTEItems.ASHBLOOM_GOLD_INGOT.get(), 4));
        chamber.tank.fill(new FluidStack(JDTEFluids.LIFE_FLUID_SOURCE.get(), 1000), FluidAction.EXECUTE);
        chamber.interact(owner, core);
        helper.assertTrue(data.size() == 1 && !core.isEmpty(), "Reject unbound core");
        owner.getInventory().selected = 1;
        core.use(level, owner, net.minecraft.world.InteractionHand.MAIN_HAND);
        chamber.interact(owner, core);
        helper.assertTrue(data.size() == 2 && core.isEmpty() && chamber.tank.isEmpty()
                && owner.getInventory().getItem(3).isEmpty(), "Consume chamber inputs once");
        owner.getInventory().selected = 0;
        var second = data.at(1);
        level.setBlockAndUpdate(pos, JDTEBlocks.CLONE_LIFE_SUPPORT.get().defaultBlockState());
        var station = (CloneStationBE) level.getBlockEntity(pos);
        station.energy.receiveEnergy(200, false);
        second.place(data.parkedBody().position());
        try {
            var first = PlayerCloneManager.parkedShell(owner, data);
            var other = PlayerCloneManager.parkedShell(owner, second);
            helper.assertTrue(first != null && other != null && first != other, "Independent shells");
            var blue = new com.jdte.common.items.EntitySample(ResourceLocation.withDefaultNamespace("sheep"),
                    java.util.Optional.of(net.minecraft.world.item.DyeColor.BLUE));
            var fox = new com.jdte.common.items.EntitySample(ResourceLocation.withDefaultNamespace("fox"), java.util.Optional.empty());
            owner.getMainHandItem().set(com.jdte.setup.JDTEDataComponents.ENTITY_SAMPLE.get(), blue);
            helper.assertTrue(PlayerCloneManager.changeAppearance(owner, false) && blue.equals(first.appearance()), "Blue sheep shell");
            helper.assertTrue(PlayerCloneAutomationManager.command(owner, PlayerCloneAutomationManager.STANCE + 4), "First worker");
            var one = PlayerCloneAutomationManager.runtimeInventory(owner);
            one.setItem(2, new ItemStack(Items.DIAMOND));
            var chip = new ItemStack(JDTEItems.MEMORY_CHIP.get());
            owner.getInventory().setItem(1, chip);
            owner.getInventory().selected = 1;
            data.setRecording(0, new long[]{0});
            data.setRecording(3, new long[]{PlayerCloneRecording.SNEAK});
            chip.use(level, owner, net.minecraft.world.InteractionHand.MAIN_HAND);
            owner.getInventory().selected = 0;
            one.setItem(4, owner.getInventory().removeItemNoUpdate(1));
            helper.assertTrue(PlayerCloneAutomationManager.command(owner, PlayerCloneAutomationManager.CHIP), "Play memory chip");
            PlayerCloneAutomationManager.tickBodies();
            PlayerCloneAutomationManager.stopAll(owner);
            var snapshot = new PlayerCloneData();
            snapshot.deserializeNBT(level.registryAccess(), data.serializeNBT(level.registryAccess()));
            helper.assertTrue(snapshot.work.cursor == 1 && snapshot.work.command == PlayerCloneAutomationManager.CHIP, "Save work cursor");
            PlayerCloneAutomationManager.prepareIdle(owner, first);
            PlayerCloneAutomationManager.tickBodies();
            helper.assertTrue(data.work.cursor == 0 && (first.animation() & 1) != 0, "Resume final frame and loop");
            helper.assertTrue(PlayerCloneManager.select(owner, 1), "Select second");
            owner.getMainHandItem().set(com.jdte.setup.JDTEDataComponents.ENTITY_SAMPLE.get(), fox);
            helper.assertTrue(PlayerCloneManager.changeAppearance(owner, false) && fox.equals(other.appearance()), "Fox shell");
            station.interact(owner, owner.getMainHandItem());
            helper.assertTrue(PlayerCloneAutomationManager.command(owner, PlayerCloneAutomationManager.STANCE + 4), "Second worker");
            var two = PlayerCloneAutomationManager.runtimeInventory(owner);
            helper.assertTrue(!two.player.getUUID().equals(one.player.getUUID()), "Independent profiles");
            two.setItem(2, new ItemStack(Items.GOLD_INGOT));
            two.setItem(3, new ItemStack(JDTEFluids.LIFE_FLUID_BUCKET.get()));
            level.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            PlayerCloneAutomationManager.tickBodies();
            helper.assertTrue(station.energy.getEnergyStored() == 200, "Redstone pauses work and billing");
            level.removeBlock(pos.above(), false);
            PlayerCloneAutomationManager.tickBodies();
            helper.assertTrue(PlayerCloneAutomationManager.status(owner, data) != 0 && PlayerCloneAutomationManager.status(owner, second) != 0, "Concurrent workers");
            helper.assertTrue(station.energy.getEnergyStored() == 0 && station.tank.getFluidAmount() == 995
                    && two.getItem(3).is(Items.BUCKET), "Use station power and carried Life Fluid");
            second.setOutage(59);
            for (int tick = 0; tick < 20; tick++) PlayerCloneAutomationManager.tickBodies();
            helper.assertTrue(second.stored(), "Recall after supply failure");
            helper.assertTrue(first.isAlive() && other.isRemoved(), "Store only selected shell");
            PlayerCloneManager.select(owner, 0);
            PlayerCloneManager.store(owner);
            var restored = new PlayerCloneData();
            restored.deserializeNBT(level.registryAccess(), data.serializeNBT(level.registryAccess()));
            helper.assertTrue(blue.equals(restored.appearance()) && fox.equals(restored.at(1).appearance()), "Independent saved forms");
            var inventory = new Inventory(owner);
            restored.at(1).parkedBody().loadInto(inventory);
            helper.assertTrue(inventory.getItem(2).is(Items.GOLD_INGOT) && restored.at(1).id().equals(second.id()), "Second inventory");
            restored.parkedBody().loadInto(inventory);
            helper.assertTrue(inventory.getItem(2).is(Items.DIAMOND) && restored.id().equals(data.id()), "First inventory");
        } finally {
            PlayerCloneAutomationManager.stopAll(owner);
            channel.finishAndReleaseAll();
        }
        helper.succeed();
    }

    @GameTest(template = "solar_empty")
    public static void cloneDamageSharesHalfAndRecallsWithoutLosingItems(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "CloneDamageTest");
        var owner = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        owner.connection = new ServerGamePacketListenerImpl(owner.server, connection, owner,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override
            public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        var position = shell(helper).position();
        owner.setPos(position.add(0, 0, 1));
        owner.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24);
        owner.getAttribute(Attributes.ARMOR).setBaseValue(20);
        owner.setHealth(24);
        owner.getInventory().setItem(0, new ItemStack(JDTEItems.PLAYER_CLONE_MODULE.get()));
        for (int i = 0; i < 60; i++) {
            owner.tick();
        }
        var data = owner.getData(JDTEAttachments.PLAYER_CLONE);
        data.place(new PlayerCloneData.Position(level.dimension(), position.x(), position.y(), position.z(), 0, 0));
        data.setCloneHealth(PlayerCloneManager.cloneMaxHealth(owner));
        var inventory = new Inventory(owner);
        inventory.setItem(0, new ItemStack(Items.DIAMOND));
        data.saveParkedInventory(inventory);
        var shell = PlayerCloneManager.parkedShell(owner, data);
        try {
            helper.assertTrue(shell != null && data.cloneHealth() == 12, "Clone starts with half the owner's max health");
            var damage = level.damageSources().generic();
            helper.assertTrue(PlayerCloneManager.hurtClone(owner, shell, damage, 6), "Parked clone took damage");
            helper.assertTrue(data.cloneHealth() == 6 && owner.getHealth() == 21, "Clone lost six and owner lost three");
            var reloaded = new PlayerCloneData();
            reloaded.deserializeNBT(level.registryAccess(), data.serializeNBT(level.registryAccess()));
            helper.assertTrue(reloaded.cloneHealth() == 6, "Remaining clone health survived saving and loading");
            helper.assertTrue(!PlayerCloneManager.hurtClone(owner, shell, damage, 6),
                    "Clone's own damage cooldown rejected the repeated hit");
            helper.assertTrue(PlayerCloneManager.hurtClone(owner, shell, damage, 30),
                    "A larger hit defeated the clone");
            helper.assertTrue(data.stored() && data.cloneHealth() == 0 && owner.getHealth() == 18,
                    "Lethal overkill shared only half the remaining health and recalled the clone");
            data.parkedBody().loadInto(inventory);
            helper.assertTrue(inventory.getItem(0).is(Items.DIAMOND), "Recalled clone retained its inventory");
        } finally {
            PlayerCloneManager.store(owner);
            channel.finishAndReleaseAll();
        }
        helper.succeed();
    }

    private static PlayerCloneEntity shell(GameTestHelper helper) {
        helper.setBlock(FEET.below(), Blocks.STONE);
        var shell = new PlayerCloneEntity(JDTEEntities.PLAYER_CLONE.get(), helper.getLevel());
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(FEET));
        shell.setPos(pos);
        return shell;
    }

    private static PlayerCloneActor actor(GameTestHelper helper, PlayerCloneEntity shell) {
        var owner = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CloneGameTest"));
        var actor = new PlayerCloneActor(owner, helper.getLevel());
        actor.setPos(shell.position());
        actor.setOnGround(true);
        return actor;
    }

    private static void plant(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, Blocks.WHEAT);
    }

    private static int cropAge(GameTestHelper helper) {
        return helper.getBlockState(CROP).getValue(CropBlock.AGE);
    }
}
