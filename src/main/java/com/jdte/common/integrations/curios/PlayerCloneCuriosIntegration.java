package com.jdte.common.integrations.curios;

import com.jdte.common.player.PlayerCloneAccessories.Access;
import com.jdte.common.player.PlayerCloneAccessories.Key;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;
import top.theillusivec4.curios.api.event.CurioCanUnequipEvent;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;

public final class PlayerCloneCuriosIntegration {
    private PlayerCloneCuriosIntegration() {
    }

    public static Access find(Player player) {
        return CuriosApi.getCuriosInventory(player).map(handler -> new InventoryAccess(player, handler)).orElse(null);
    }

    private record InventoryAccess(Player player, ICuriosItemHandler handler) implements Access {
        @Override
        public List<Key> equippedKeys() {
            List<Key> keys = new ArrayList<>();
            handler.getCurios().forEach((type, slots) -> append(keys, type, slots.getStacks().getSlots(), false));
            handler.getCurios().forEach((type, slots) -> {
                if (slots.hasCosmetic()) {
                    append(keys, type, slots.getCosmeticStacks().getSlots(), true);
                }
            });
            return keys;
        }

        @Override
        public List<Key> baseKeys() {
            List<Key> keys = new ArrayList<>();
            var types = CuriosApi.getEntitySlots(player).values().stream().sorted().toList();
            types.forEach(type -> append(keys, type.getIdentifier(), type.getSize(), false));
            types.stream().filter(type -> type.hasCosmetic())
                    .forEach(type -> append(keys, type.getIdentifier(), type.getSize(), true));
            return keys;
        }

        private static void append(List<Key> keys, String type, int size, boolean cosmetic) {
            for (int i = 0; i < size; i++) {
                keys.add(new Key(type, i, cosmetic));
            }
        }

        private IDynamicStackHandler stacks(Key key) {
            var group = handler.getCurios().get(key.type());
            if (group == null || key.cosmetic() && !group.hasCosmetic()) {
                return null;
            }
            var stacks = key.cosmetic() ? group.getCosmeticStacks() : group.getStacks();
            return key.index() >= 0 && key.index() < stacks.getSlots() ? stacks : null;
        }

        @Override
        public boolean exists(Key key) {
            return stacks(key) != null;
        }

        @Override
        public ItemStack get(Key key) {
            var stacks = stacks(key);
            return stacks == null ? ItemStack.EMPTY : stacks.getStackInSlot(key.index());
        }

        @Override
        public void set(Key key, ItemStack stack) {
            var stacks = stacks(key);
            if (stacks != null) {
                stacks.setStackInSlot(key.index(), stack);
            }
        }

        @Override
        public int limit(Key key) {
            var stacks = stacks(key);
            return stacks == null ? 0 : stacks.getSlotLimit(key.index());
        }

        @Override
        public boolean mayPlace(Key key, ItemStack stack) {
            var stacks = stacks(key);
            return stacks != null && stacks.isItemValid(key.index(), stack);
        }

        @Override
        public boolean mayPlaceParked(Key key, ItemStack stack) {
            if (CuriosApi.getSlot(key.type(), player.level()).isEmpty()) {
                return false;
            }
            var context = new SlotContext(key.type(), player, key.index(), key.cosmetic(), true);
            boolean valid = CuriosApi.isStackValid(context, stack)
                    && CuriosApi.getCurio(stack).map(curio -> curio.canEquip(context)).orElse(true);
            var event = new CurioCanEquipEvent(stack, context, valid ? TriState.TRUE : TriState.FALSE);
            return NeoForge.EVENT_BUS.post(event).getEquipResult() != TriState.FALSE;
        }

        @Override
        public boolean mayTake(Key key) {
            var stacks = stacks(key);
            return stacks != null && !stacks.extractItem(key.index(), 1, true).isEmpty();
        }

        @Override
        public boolean mayTakeParked(Key key, ItemStack item) {
            var context = new SlotContext(key.type(), player, key.index(), key.cosmetic(), true);
            var result = NeoForge.EVENT_BUS.post(new CurioCanUnequipEvent(item, context)).getUnequipResult();
            return result == TriState.TRUE || result != TriState.FALSE && (player.isCreative()
                    || !EnchantmentHelper.has(item, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                    && CuriosApi.getCurio(item).map(curio -> curio.canUnequip(context)).orElse(true);
        }

        @Override
        public ResourceLocation icon(Key key) {
            return CuriosApi.getSlot(key.type(), player.level()).map(slot -> slot.getIcon()).orElse(null);
        }

        @Override
        public void flushInvalidStacks() {
            handler.handleInvalidStacks();
        }

        @Override
        public void release() {
            // Only notify items that Curios has equipped on this temporary wearer.
            for (var entry : handler.getCurios().entrySet()) {
                var group = entry.getValue();
                var stacks = group.getStacks();
                var renders = group.getRenders();
                for (int index = 0; index < stacks.getSlots(); index++) {
                    var context = new SlotContext(entry.getKey(), player, index, false,
                            renders.size() > index && renders.get(index));
                    ItemStack previous = stacks.getPreviousStackInSlot(index);
                    try {
                        CuriosApi.getCurio(previous).ifPresent(curio -> curio.onUnequip(context, ItemStack.EMPTY));
                    } catch (RuntimeException exception) {
                        LogUtils.getLogger().error("Could not release clone curio in {}", context, exception);
                    }
                }
            }
            handler.reset();
        }
    }
}
