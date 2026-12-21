package com.jdte.common.manager;

import com.jdte.JDTE;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = JDTE.MODID)
public final class WorkshopEvents {
    private WorkshopEvents() {}

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) { WorkshopManager.tick(); }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) { WorkshopDimension.recover(event.getServer()); }

    @SubscribeEvent
    public static void travel(EntityTravelToDimensionEvent event) {
        var destination = event.getDimension().location();
        boolean workshop = destination.getNamespace().equals(JDTE.MODID) && destination.getPath().startsWith("workshop/brush_");
        if (event.getEntity() instanceof ServerPlayer player) {
            if ((workshop || WorkshopManager.inside(player)) && !WorkshopManager.allowed(player)) event.setCanceled(true);
        } else if (workshop) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && WorkshopManager.inside(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void toss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && WorkshopManager.inside(p)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) WorkshopManager.logout(p);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && WorkshopReturn.pending(p)) WorkshopReturn.restore(p, null);
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) { WorkshopManager.stopping(); }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { WorkshopManager.stopped(); }
}
