package com.jdte.gametest;

import com.jdte.JDTE;
import com.jdte.common.journal.BrushClassroom;
import com.jdte.common.manager.WorkshopManager;
import com.jdte.common.manager.WorkshopEvents;
import com.jdte.common.network.data.WorkshopPayload;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@GameTestHolder(JDTE.MODID)
@PrefixGameTestTemplate(false)
public final class WorkshopGameTests {
    private static ServerPlayer visitor(ServerLevel level, String name) {
        var profile = new GameProfile(UUID.randomUUID(), name);
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.connection = new ServerGamePacketListenerImpl(player.server, connection, player,
                CommonListenerCookie.createInitial(profile, false)) {
            @Override public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        return player;
    }

    private static void remove(ServerPlayer player) {
        player.serverLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        ((EmbeddedChannel) player.connection.getConnection().channel()).finishAndReleaseAll();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 400)
    public static void resumeMachineLesson(GameTestHelper helper) {
        var home = helper.getLevel();
        var p = visitor(home, "WorkshopResume");
        p.setPos(helper.absolutePos(BlockPos.ZERO.above()).getCenter());
        home.addNewPlayer(p);
        var machine = com.jdte.common.journal.MachineCourse.find("large_greenhouse");
        WorkshopManager.request(p, new WorkshopPayload(15, WorkshopPayload.ENTER, machine.id(), WorkshopPayload.PLACED));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(p.serverLevel() != home, "Could not resume"))
                .thenExecute(() -> {
                    helper.assertTrue(p.level().getBlockState(BrushClassroom.WALL).is(machine.block()), "Missing controller");
                    helper.assertTrue(!machine.matches(p) && p.getInventory().getItem(1).isEmpty()
                            && p.level().getBlockEntity(BrushClassroom.WALL.west(2)) instanceof net.minecraft.world.Container input
                            && input.countItem(Items.WHEAT_SEEDS) == 8, "Checkpoint contains completed work");
                    WorkshopManager.request(p, new WorkshopPayload(15,WorkshopPayload.LEAVE));
                }).thenWaitUntil(() -> helper.assertTrue(p.serverLevel() == home, "Did not leave checkpoint"))
                .thenExecute(() -> remove(p)).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 400)
    public static void machineLessons(GameTestHelper helper) {
        var home = helper.getLevel();
        var p = visitor(home, "WorkshopTech");
        p.setPos(helper.absolutePos(BlockPos.ZERO.above()).getCenter());
        home.addNewPlayer(p);
        var pos = com.jdte.common.journal.MachineCourse.POS;
        var survey = com.jdte.common.journal.MachineCourse.find("mineral_extractor");
        WorkshopManager.request(p, new WorkshopPayload(12, WorkshopPayload.ENTER,survey.id(),WorkshopPayload.PRACTICE));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(p.serverLevel() != home, "Machine workshop not ready"))
                .thenExecute(() -> {
                    var level = p.serverLevel();
                    var invalid = new java.util.ArrayList<String>();
                    helper.assertTrue(com.jdte.common.journal.MachineCourse.all().stream()
                            .filter(com.jdte.common.journal.MachineCourse::card).count() == 1, "Duplicate upgrade lessons");
                    for (var course : com.jdte.common.journal.MachineCourse.all()) {
                        if (!course.enabled()) { invalid.add(course.id()); continue; }
                        if (!course.card()) continue;
                        level.setBlockAndUpdate(pos,course.block().defaultBlockState());
                        if (!(level.getBlockEntity(pos) instanceof com.direwolf20.justdirethings.common.blockentities.basebe.BaseMachineBE machine)
                                || course.inputs() != 1 || !com.jdte.common.upgrades.UpgradeHelper.getUpgradeHandler(machine)
                                .isItemValid(0,new ItemStack(course.material(0)))) invalid.add(course.id());
                        level.removeBlock(pos,false);
                    }
                    helper.assertTrue(invalid.isEmpty(), "Invalid machine courses " + invalid);
                    helper.assertTrue(p.getInventory().getItem(1).is(survey.block().asItem()),"Wrong machine in slot 2");
                    p.getInventory().selected = 2;
                    var stack = p.getMainHandItem();
                    stack.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND);
                    level.setBlockAndUpdate(pos,survey.block().defaultBlockState());
                    var extractor = (com.jdte.common.blockentities.MineralExtractorBE)level.getBlockEntity(pos);
                    helper.assertTrue(!survey.matches(p),"Unstarted machine passed");
                    helper.assertTrue(extractor.getMachineHandler().insertItem(0,stack.copy(),false).isEmpty(),"Survey rejected");
                }).thenWaitUntil(() -> helper.assertTrue(survey.matches(p),"No FE-only output with survey"))
                .thenExecute(() -> WorkshopManager.request(p, new WorkshopPayload(12,WorkshopPayload.LEAVE)))
                .thenWaitUntil(() -> helper.assertTrue(p.serverLevel() == home, "Did not return from machine workshop"))
                .thenExecute(() -> remove(p)).thenSucceed();
    }

    @GameTest(template = "solar_empty", timeoutTicks = 400)
    public static void independentVisits(GameTestHelper helper) {
        var home = helper.getLevel();
        var first = visitor(home, "WorkshopA");
        var second = visitor(home, "WorkshopB");
        var start = helper.absolutePos(BlockPos.ZERO.above()).getCenter();
        first.setPos(start);
        second.setPos(start);
        home.addNewPlayer(first);
        home.addNewPlayer(second);
        first.getInventory().selected = 4;
        first.getInventory().setItem(9, new ItemStack(Items.AMETHYST_SHARD, 37));
        second.getInventory().setItem(1, new ItemStack(Items.APPLE, 8));
        var enter = new WorkshopPayload(1, WorkshopPayload.ENTER);
        var leave = new WorkshopPayload(1, WorkshopPayload.LEAVE);
        WorkshopManager.request(first, enter);
        WorkshopManager.request(second, enter);
        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(first.serverLevel() != home && second.serverLevel() != home, "Rooms did not load");
        }).thenExecute(() -> {
            var a = first.serverLevel();
            var b = second.serverLevel();
            helper.assertTrue(a != b && a.players().size() == 1 && b.players().size() == 1, "Shared workshop");
            helper.assertTrue(first.getInventory().getItem(9).isEmpty(), "Original materials leaked");
            first.teleportTo(b, 8, -59, 5, 0, 0);
            helper.assertTrue(first.serverLevel() == a, "Entered another visitor's workshop");
            a.setBlockAndUpdate(BrushClassroom.FIRST, Blocks.GOLD_BLOCK.defaultBlockState());
            helper.assertTrue(b.getBlockState(BrushClassroom.FIRST).is(Blocks.STONE_BRICKS), "Shared wall");
            WorkshopManager.request(second, new WorkshopPayload(0, WorkshopPayload.LEAVE));
            WorkshopManager.request(first, leave);
        }).thenWaitUntil(() -> helper.assertTrue(first.serverLevel() == home, "First visitor did not return"))
          .thenExecute(() -> {
              helper.assertTrue(second.serverLevel() != home, "Other visit was interrupted");
              helper.assertTrue(first.getInventory().selected == 4 && first.getInventory().getItem(9).getCount() == 37
                      && first.getInventory().getItem(1).isEmpty(), "First visitor's inventory changed");
              var saved = second.getPersistentData().copy();
              second.disconnect();
              WorkshopEvents.logout(new PlayerEvent.PlayerLoggedOutEvent(second));
              helper.assertTrue(second.serverLevel() == home && second.getInventory().getItem(1).is(Items.APPLE),
                      "Disconnect did not return the visitor before save");
              var recovered = visitor(home, "WorkshopRecovery");
              home.addNewPlayer(recovered);
              try {
                  recovered.getPersistentData().merge(saved);
                  WorkshopEvents.login(new PlayerEvent.PlayerLoggedInEvent(recovered));
                  helper.assertTrue(recovered.getInventory().getItem(1).is(Items.APPLE)
                          && recovered.getInventory().getItem(1).getCount() == 8, "Saved inventory not recovered");
                  recovered.getInventory().getItem(1).shrink(1);
                  WorkshopEvents.login(new PlayerEvent.PlayerLoggedInEvent(recovered));
                  helper.assertTrue(recovered.getInventory().getItem(1).getCount() == 7, "Recovery applied twice");
              } finally {
                  remove(recovered);
              }
          }).thenWaitUntil(() -> {
              helper.assertTrue(second.serverLevel() == home, "Second visitor did not return");
              helper.assertTrue(home.getServer().levelKeys().stream().noneMatch(k ->
                      k.location().toString().startsWith("jdte:workshop/brush_")), "Workshop did not unload");
          }).thenExecute(() -> {
              helper.assertTrue(second.getInventory().getItem(1).is(Items.APPLE), "Second inventory changed");
              remove(first);
              remove(second);
          }).thenSucceed();
    }
}
