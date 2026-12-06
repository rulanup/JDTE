package com.jdte.gametest;

import com.jdte.common.containers.PlayerCloneContainer;
import com.jdte.common.entities.PlayerCloneActor;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.manager.PlayerCloneManager;
import com.jdte.common.player.PlayerCloneAccessories;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.PlayerCloneRecording;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEEntities;
import com.jdte.setup.JDTEItems;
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
