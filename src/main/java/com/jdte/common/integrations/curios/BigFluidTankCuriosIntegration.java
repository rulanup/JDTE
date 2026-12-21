package com.jdte.common.integrations.curios;

import com.jdte.JDTE;
import com.jdte.common.containers.LargePortableContainerMenus;
import com.jdte.setup.JDTEItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

/**
 * 确保所有玩家（包括旧档）在登录时自动获得 Curios 的 "tank" 槽位。
 * Curios 的槽位注册（datapack）不会自动添加到已存在的玩家数据。
 */
public class BigFluidTankCuriosIntegration {
    public static final String TANK_SLOT_ID = "big_fluid_tank";
    private static final List<String> SLOT_IDS = List.of(
            TANK_SLOT_ID,
            LargePortableContainerMenus.LARGE_POCKET_GENERATOR_SLOT,
            LargePortableContainerMenus.LARGE_POTION_CANISTER_SLOT,
            LargePortableContainerMenus.LARGE_FUEL_CANISTER_SLOT
    );

    public static void registerCurioBehaviors() {
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        top.theillusivec4.curios.api.CuriosApi.registerCurio(
                JDTEItems.LARGE_POCKET_GENERATOR.get(),
                new top.theillusivec4.curios.api.type.capability.ICurioItem() {
                    @Override
                    public void curioTick(top.theillusivec4.curios.api.SlotContext slotContext, ItemStack stack) {
                        LivingEntity entity = slotContext.entity();
                        JDTEItems.LARGE_POCKET_GENERATOR.get()
                                .inventoryTick(stack, entity.level(), entity, -1, false);
                    }
                });
        top.theillusivec4.curios.api.CuriosApi.registerCurio(
                JDTEItems.BIG_FLUID_TANK.get(),
                new top.theillusivec4.curios.api.type.capability.ICurioItem() {
                    @Override
                    public void curioTick(top.theillusivec4.curios.api.SlotContext slotContext, ItemStack stack) {
                        LivingEntity entity = slotContext.entity();
                        JDTEItems.BIG_FLUID_TANK.get()
                                .inventoryTick(stack, entity.level(), entity, -1, false);
                    }
                });
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
            for (String slotId : SLOT_IDS) {
                if (top.theillusivec4.curios.api.CuriosApi.getSlot(slotId, player.level()).isPresent()
                        && inventory.getStacksHandler(slotId).map(handler -> handler.getSlots()).orElse(0) == 0) {
                    inventory.addPermanentSlotModifier(slotId, JDTE.id("legacy_slot/" + slotId), 1,
                            AttributeModifier.Operation.ADD_VALUE);
                }
            }
        });
    }
}
