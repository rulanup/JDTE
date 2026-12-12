package com.jdte.common.containers;

import com.jdte.common.manager.PlayerCloneManager;
import com.jdte.common.items.EntitySample;
import com.jdte.common.manager.PlayerCloneAutomationManager;
import com.jdte.common.entities.PlayerCloneEntity;
import com.jdte.common.player.CloneLaborHelper;
import com.jdte.common.player.PlayerCloneAccessories;
import com.jdte.common.player.PlayerCloneAccessories.Access;
import com.jdte.common.player.PlayerCloneAccessories.Key;
import com.jdte.common.player.PlayerCloneData;
import com.jdte.common.player.PlayerCloneRecording;
import com.jdte.setup.JDTEAttachments;
import com.jdte.setup.JDTEMenus;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PlayerCloneContainer extends AbstractContainerMenu {
    public static final int DEPLOY_BUTTON = 0;
    public static final int SWITCH_BUTTON = 1;
    public static final int STORE_BUTTON = 2;
    public static final int SCROLL_BUTTON = 3;
    public static final int CLONE_Y = 64;
    public static final int PLAYER_Y = 151;
    public static final int BACKPACK_X = 11;
    public static final int EQUIPMENT_X = 181;
    public static final int CURIO_OFFSET = 31;
    public static final int CURIO_COLUMNS = 5;
    private static final int CURIO_WINDOW = CURIO_COLUMNS * 2;
    private static final int PLAYER_STORAGE = Inventory.INVENTORY_SIZE;
    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };
    private static final List<ResourceLocation> EQUIPMENT_ICONS = List.of(
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD
    );

    public static final int PREVIOUS = 7;
    public static final int NEXT = 8;
    public static final int APPLY_FORM = 9;
    public static final int CLEAR_FORM = 10;
    private final DataSlot count = DataSlot.standalone();
    private final DataSlot target = DataSlot.standalone();
    private final DataSlot working = DataSlot.standalone();
    private final DataSlot deployed = DataSlot.standalone();

    public int cloneCount() { return count.get(); }
    public int cloneIndex() { return target.get(); }
    public boolean working(int i) { return (working.get() & (1 << i)) != 0; }
    public boolean deployed(int i) { return (deployed.get() & (1 << i)) != 0; }

    private final Player owner;
    private final View view;
    private final Inventory liveInventory;
    private final Inventory parkedInventory;
    @Nullable
    private final PlayerCloneData.Body parkedBody;
    @Nullable
    private final Access accessories;
    private final DataSlot clonePage = DataSlot.standalone();
    private final DataSlot playerPage = DataSlot.standalone();
    private final Set<Key> dirtyAccessories = new HashSet<>();
    private final SimpleContainer parkedAccessories;
    private final SimpleContainer liveAccessories;
    private final int playerStart;
    private int persistedInventoryChanges;
    private int inventoryRevision;
    private int accessoriesRevision;
    private final DataSlot automation = DataSlot.standalone();
    private final DataSlot progress = DataSlot.standalone();
    private final DataSlot total = DataSlot.standalone();
    private final DataSlot actions = DataSlot.standalone();
    private final DataSlot selected = DataSlot.standalone();
    private final DataSlot cloneHealth = DataSlot.standalone();
    private final DataSlot cloneHealthLimit = DataSlot.standalone();
    private final DataSlot cloneX = DataSlot.standalone();
    private final DataSlot cloneY = DataSlot.standalone();
    private final DataSlot cloneZ = DataSlot.standalone();
    private final DataSlot[] clipLengths = new DataSlot[PlayerCloneRecording.CLIPS];

    public PlayerCloneContainer(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, View.read(buffer), null, PlayerCloneAccessories.find(inventory.player));
    }

    private PlayerCloneContainer(int id, Inventory inventory, View view, @Nullable PlayerCloneData.Body parkedBody,
                                 @Nullable Access accessories) {
        super(JDTEMenus.PLAYER_CLONE.get(), id);
        owner = inventory.player;
        this.view = view;
        this.parkedBody = parkedBody;
        this.accessories = accessories;
        liveInventory = inventory;
        parkedInventory = new Inventory(owner);
        if (parkedBody != null) {
            parkedBody.loadInto(parkedInventory);
        }
        persistedInventoryChanges = parkedInventory.getTimesChanged();
        if (owner instanceof ServerPlayer serverPlayer) {
            var data = PlayerCloneData.current(serverPlayer);
            inventoryRevision = data.inventoryRevision();
            accessoriesRevision = data.accessoriesRevision();
        }
        parkedAccessories = new SimpleContainer(view.parkedKeys().size());
        liveAccessories = new SimpleContainer(view.liveKeys().size());
        if (parkedBody != null) {
            loadParkedAccessories();
        }

        addDataSlot(count);
        addDataSlot(target);
        addDataSlot(working);
        addDataSlot(deployed);
        addDataSlot(clonePage);
        addDataSlot(playerPage);
        addDataSlot(automation);
        addDataSlot(progress);
        addDataSlot(total);
        addDataSlot(actions);
        addDataSlot(selected);
        addDataSlot(cloneHealth);
        addDataSlot(cloneHealthLimit);
        addDataSlot(cloneX);
        addDataSlot(cloneY);
        addDataSlot(cloneZ);
        for (int i = 0; i < clipLengths.length; i++) {
            clipLengths[i] = addDataSlot(DataSlot.standalone());
        }
        selected.set(view.parkedSelected());
        updateClonePosition(view.position());
        addBody(true, CLONE_Y);
        playerStart = slots.size();
        addBody(false, PLAYER_Y);
        updateAutomation();
    }

    public static void open(ServerPlayer player) {
        if (!PlayerCloneManager.canOpenControls(player) || player.containerMenu instanceof PlayerCloneContainer) {
            return;
        }
        PlayerCloneAutomationManager.finishRecording(player);
        PlayerCloneData data = PlayerCloneData.current(player);
        var access = PlayerCloneAccessories.find(player);
        View view = View.of(player, data, access);
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new PlayerCloneContainer(id, inventory, view, data.parkedBody(), access),
                Component.translatable("jdte.screen.player_clone.title")), view::write);
    }

    private void addBody(boolean clone, int y) {
        boolean live = view.isLive(clone);
        boolean available = !clone || view.state() != State.UNDEPLOYED;
        Inventory inventory = live ? liveInventory : parkedInventory;
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 9; column++) {
                int index = row == 3 ? column : column + 9 + row * 9;
                addSlot(new BodySlot(inventory, index, BACKPACK_X + column * 18, y + row * 18 + (row == 3 ? 2 : 0),
                        available, live, -1));
            }
        }
        for (int i = 0; i < EQUIPMENT.length; i++) {
            EquipmentSlot equipment = EQUIPMENT[i];
            int index = equipment == EquipmentSlot.OFFHAND ? Inventory.SLOT_OFFHAND : PLAYER_STORAGE + equipment.getIndex();
            addSlot(new BodySlot(inventory, index, EQUIPMENT_X + i * 18, y, available, live, i));
        }
        List<Key> keys = view.keys(clone);
        for (int i = 0; i < keys.size(); i++) {
            int position = i % CURIO_WINDOW;
            addSlot(new AccessorySlot(keys.get(i), i, clone, live, EQUIPMENT_X + position % CURIO_COLUMNS * 18,
                    y + CURIO_OFFSET + position / CURIO_COLUMNS * 18));
        }
    }

    public View view() {
        return view;
    }

    public boolean hasModule() {
        return PlayerCloneManager.hasModule(owner) && !owner.isSpectator();
    }

    public int automation() { return automation.get(); }

    public int actionFlags() { return actions.get(); }

    public int playbackProgress() { return progress.get(); }

    public int playbackTotal() { return total.get(); }

    public int clipLength(int index) { return clipLengths[index].get(); }

    @Nullable
    public BlockPos clonePosition() {
        return view.position() == null ? null : new BlockPos(cloneX.get(), cloneY.get(), cloneZ.get());
    }

    private void updateClonePosition(@Nullable BlockPos position) {
        if (position != null) {
            cloneX.set(position.getX());
            cloneY.set(position.getY());
            cloneZ.set(position.getZ());
        }
    }

    private boolean running() {
        return owner instanceof ServerPlayer serverPlayer ? PlayerCloneAutomationManager.status(serverPlayer) != 0 : automation() != 0;
    }

    private void updateAutomation() {
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }
        var data = PlayerCloneData.current(player);
        var roster = player.getData(JDTEAttachments.PLAYER_CLONE);
        count.set(roster.size());
        target.set(roster.index());
        int active = 0;
        int placed = 0;
        for (int i = 0; i < roster.size(); i++) {
            var record = roster.at(i);
            if (record.deployed()) placed |= 1 << i;
            if (PlayerCloneAutomationManager.status(player, record) != 0) active |= 1 << i;
        }
        working.set(active);
        deployed.set(placed);
        automation.set(PlayerCloneAutomationManager.status(player));
        actions.set(PlayerCloneAutomationManager.heldActions(player));
        progress.set(PlayerCloneAutomationManager.progress(player));
        total.set(PlayerCloneAutomationManager.total(player));
        for (int i = 0; i < clipLengths.length; i++) {
            clipLengths[i].set(data.recording(i).length);
        }
        if (data.parkedBody() != null) {
            float limit = PlayerCloneManager.cloneMaxHealth(player);
            cloneHealthLimit.set(encodeHealth(limit));
            cloneHealth.set(encodeHealth(Math.min(data.cloneHealth(), limit)));
            selected.set(data.parkedBody().selectedSlot());
            if (view.state() == State.DEPLOYED) {
                updateClonePosition(data.parkedBody().position().blockPos());
            } else if (view.state() == State.CONTROLLING) {
                updateClonePosition(player.blockPosition());
            }
        }
    }

    private static int encodeHealth(float health) {
        return Math.round(health * 20);
    }

    public float cloneHealth() {
        return cloneHealth.get() / 20.0F;
    }

    public float cloneHealthLimit() {
        return cloneHealthLimit.get() / 20.0F;
    }

    public int page(boolean clone) {
        return pageSlot(clone).get();
    }

    public int pages(boolean clone) {
        return Math.max(1, (view.keys(clone).size() + CURIO_WINDOW - 1) / CURIO_WINDOW);
    }

    public int occupiedSlots(boolean clone) {
        int start = clone ? 0 : playerStart;
        int occupied = 0;
        for (int i = start; i < start + PLAYER_STORAGE + EQUIPMENT.length; i++) {
            if (slots.get(i).hasItem()) {
                occupied++;
            }
        }
        return occupied;
    }

    public ItemStack cloneEquipment(EquipmentSlot equipment) {
        Inventory inventory = view.isLive(true) ? liveInventory : displayedParkedInventory();
        if (equipment == EquipmentSlot.MAINHAND && !view.isLive(true)) {
            return inventory.getItem(selected.get());
        }
        return PlayerCloneEntity.equipmentFrom(inventory, equipment);
    }

    private Inventory displayedParkedInventory() {
        if (owner instanceof ServerPlayer player) {
            Inventory active = PlayerCloneAutomationManager.runtimeInventory(player);
            if (active != null) {
                return active;
            }
        }
        return parkedInventory;
    }

    private DataSlot pageSlot(boolean clone) {
        return clone ? clonePage : playerPage;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && player.isAlive() && (!(player instanceof ServerPlayer serverPlayer)
                || PlayerCloneManager.canOpenControls(serverPlayer)
                && sameInventory(PlayerCloneData.current(serverPlayer)));
    }

    private boolean sameInventory(PlayerCloneData data) {
        var current = data.parkedBody();
        return parkedBody == null ? current == null : current != null && current.items() == parkedBody.items()
                && data.stored() == (view.state() == State.STORED);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (player.isSpectator() || !stillValid(player) || slotId >= slots.size()
                || slotId >= 0 && !slots.get(slotId).isActive()) {
            return;
        }
        refreshParkedInventory();
        var before = idleModules();
        try {
            super.clicked(slotId, button, clickType, player);
        } finally {
            persistParked();
        }
        if (before != null) {
            var after = idleModules();
            if (after != null && (CloneLaborHelper.newlyBound(before.harvest(), after.harvest())
                    || CloneLaborHelper.newlyBound(before.recovery(), after.recovery()))) {
                PlayerCloneAutomationManager.command((ServerPlayer) owner, PlayerCloneAutomationManager.LABOR);
            }
        }
    }

    private @Nullable CloneLaborHelper.Modules idleModules() {
        if (!(owner instanceof ServerPlayer player) || view.state() != State.DEPLOYED || running()) return null;
        var data = PlayerCloneData.current(player);
        if (data.work.command != 0 || !PlayerCloneManager.hasModule(player)) return null;
        return CloneLaborHelper.modules(displayedParkedInventory(), data.coreTier());
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return slot.isActive();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.isActive();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (player.isSpectator() || !stillValid(player) || index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int destination = index < playerStart ? playerStart : 0;
        if (destination == 0 && view.state() == State.UNDEPLOYED
                || !moveItemStackTo(stack, destination, destination + PLAYER_STORAGE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, copy);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        persistParked();
        return copy;
    }

    @Override
    public void broadcastChanges() {
        updateAutomation();
        refreshParkedInventory();
        persistParked();
        super.broadcastChanges();
    }

    @Override
    public void removed(Player player) {
        persistParked();
        super.removed(player);
    }

    private void persistParked() {
        if (!(owner instanceof ServerPlayer serverPlayer) || parkedBody == null) {
            return;
        }
        var data = PlayerCloneData.current(serverPlayer);
        if (!sameInventory(data)) {
            return;
        }
        if (!PlayerCloneAutomationManager.saveRuntimeInventory(serverPlayer)
                && inventoryRevision == data.inventoryRevision()
                && persistedInventoryChanges != parkedInventory.getTimesChanged()) {
            data.saveParkedInventory(parkedInventory);
            inventoryRevision = data.inventoryRevision();
            persistedInventoryChanges = parkedInventory.getTimesChanged();
            PlayerCloneManager.updateParkedEquipment(serverPlayer, parkedInventory);
        }
        if (!running() && !dirtyAccessories.isEmpty()) {
            ListTag entries = parkedBody.accessories().copy();
            boolean runtime = false;
            for (Key key : dirtyAccessories) {
                ItemStack stack = parkedAccessories.getItem(view.parkedKeys().indexOf(key));
                if (PlayerCloneAutomationManager.editIdleAccessory(serverPlayer, key, stack)) {
                    runtime = true;
                } else {
                    entries.removeIf(entry -> entry instanceof CompoundTag compound && key.equals(Key.read(compound)));
                    if (!stack.isEmpty()) {
                        entries.add(key.save(stack, owner.registryAccess()));
                    }
                }
            }
            if (runtime) {
                PlayerCloneAutomationManager.saveRuntimeAccessories(serverPlayer);
            } else {
                data.saveParkedAccessories(entries);
            }
            dirtyAccessories.clear();
        }
    }

    private void refreshParkedInventory() {
        if (owner instanceof ServerPlayer serverPlayer && parkedBody != null) {
            var data = PlayerCloneData.current(serverPlayer);
            if (!sameInventory(data)) {
                return;
            }
            if (inventoryRevision != data.inventoryRevision()) {
                data.parkedBody().loadInto(parkedInventory);
                persistedInventoryChanges = parkedInventory.getTimesChanged();
                inventoryRevision = data.inventoryRevision();
            }
            if (accessoriesRevision != data.accessoriesRevision()) {
                loadParkedAccessories();
                accessoriesRevision = data.accessoriesRevision();
            }
        }
    }

    private void loadParkedAccessories() {
        parkedAccessories.clearContent();
        ListTag entries = parkedBody.accessories();
        for (int i = 0; i < entries.size(); i++) {
            var tag = entries.getCompound(i);
            Key key = Key.read(tag);
            int slot = view.parkedKeys().indexOf(key);
            if (slot >= 0) {
                parkedAccessories.setItem(slot, key.load(tag, owner.registryAccess()));
            }
        }
        dirtyAccessories.clear();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)) {
            return false;
        }
        if (button >= SCROLL_BUTTON && button < SCROLL_BUTTON + 4) {
            int scroll = button - SCROLL_BUTTON;
            boolean clone = scroll < 2;
            int next = page(clone) + (scroll % 2 == 0 ? -1 : 1);
            if (next >= 0 && next < pages(clone)) {
                pageSlot(clone).set(next);
                resetQuickCraft();
                return true;
            }
            return false;
        }
        persistParked();
        if (button == PREVIOUS || button == NEXT) {
            var roster = serverPlayer.getData(JDTEAttachments.PLAYER_CLONE);
            if (roster.size() < 2) return false;
            int index = Math.floorMod(roster.index() + (button == NEXT ? 1 : -1), roster.size());
            if (!PlayerCloneManager.select(serverPlayer, index)) return false;
            open(serverPlayer);
            return true;
        }
        if (button >= PlayerCloneAutomationManager.STOP) {
            resetQuickCraft();
            return PlayerCloneAutomationManager.command(serverPlayer, button);
        }
        if (button == APPLY_FORM || button == CLEAR_FORM) {
            if (!PlayerCloneManager.changeAppearance(serverPlayer, button == CLEAR_FORM)) return false;
            serverPlayer.closeContainer();
            open(serverPlayer);
            return true;
        }
        int result = switch (button) {
            case DEPLOY_BUTTON -> PlayerCloneManager.place(serverPlayer);
            case SWITCH_BUTTON -> view.state() == State.CONTROLLING
                    ? PlayerCloneManager.leave(serverPlayer) : PlayerCloneManager.enter(serverPlayer);
            case STORE_BUTTON -> PlayerCloneManager.store(serverPlayer);
            default -> 0;
        };
        if (result == 1 && button != SWITCH_BUTTON) {
            serverPlayer.closeContainer();
            open(serverPlayer);
        }
        return result == 1;
    }

    private final class BodySlot extends Slot {
        private final boolean available;
        private final boolean live;
        private final int equipment;

        private BodySlot(Inventory inventory, int index, int x, int y, boolean available, boolean live, int equipment) {
            super(inventory, index, x, y);
            this.available = available;
            this.live = live;
            this.equipment = equipment;
        }

        @Override
        public boolean isActive() {
            return available;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return available && (!isArmor() || stack.canEquip(EQUIPMENT[equipment], inventory().player));
        }

        @Override
        public boolean mayPickup(Player player) {
            return available && (!isArmor() || player.isCreative()
                    || !EnchantmentHelper.has(getItem(), EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE));
        }

        @Override
        public int getMaxStackSize() {
            return isArmor() ? 1 : super.getMaxStackSize();
        }

        @Override
        public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
            if (live && equipment >= 0) {
                owner.onEquipItem(EQUIPMENT[equipment], oldStack, newStack);
            }
            super.setByPlayer(newStack, oldStack);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return equipment >= 0 ? Pair.of(InventoryMenu.BLOCK_ATLAS, EQUIPMENT_ICONS.get(equipment)) : null;
        }

        private boolean isArmor() {
            return equipment >= 0 && EQUIPMENT[equipment] != EquipmentSlot.OFFHAND;
        }

        private Inventory inventory() {
            return live ? liveInventory : displayedParkedInventory();
        }

        @Override
        public ItemStack getItem() {
            return inventory().getItem(getContainerSlot());
        }

        @Override
        public void set(ItemStack stack) {
            inventory().setItem(getContainerSlot(), stack);
            setChanged();
        }

        @Override
        public ItemStack remove(int amount) {
            ItemStack removed = inventory().removeItem(getContainerSlot(), amount);
            if (!removed.isEmpty()) {
                setChanged();
            }
            return removed;
        }

        @Override
        public void setChanged() {
            inventory().setChanged();
        }
    }

    public final class AccessorySlot extends Slot {
        private final Key key;
        private final boolean clone;
        private final boolean live;
        private final int index;
        @Nullable
        private final ResourceLocation icon;

        private AccessorySlot(Key key, int index, boolean clone, boolean live, int x, int y) {
            super(live ? liveAccessories : parkedAccessories, index, x, y);
            this.key = key;
            this.clone = clone;
            this.live = live;
            this.index = index;
            this.icon = accessories == null ? null : accessories.icon(key);
        }

        public Key key() {
            return key;
        }

        public boolean locked() {
            return !live && running();
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return icon == null ? null : Pair.of(InventoryMenu.BLOCK_ATLAS, icon);
        }

        @Override
        public boolean isActive() {
            return index / CURIO_WINDOW == page(clone);
        }

        @Override
        public ItemStack getItem() {
            return live && owner instanceof ServerPlayer && accessories != null ? accessories.get(key) : super.getItem();
        }

        @Override
        public void set(ItemStack stack) {
            if (live && owner instanceof ServerPlayer && accessories != null) {
                accessories.set(key, stack);
                return;
            }
            super.set(stack);
        }

        @Override
        public ItemStack remove(int amount) {
            ItemStack current = getItem();
            ItemStack removed = current.split(amount);
            set(current.isEmpty() ? ItemStack.EMPTY : current);
            return removed;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!live && owner instanceof ServerPlayer) {
                dirtyAccessories.add(key);
            }
        }

        @Override
        public boolean mayPickup(Player player) {
            return isActive() && !locked() && (!(owner instanceof ServerPlayer) || (accessories == null ? !live
                    : live ? accessories.mayTake(key) : key.type().isEmpty() || accessories.mayTakeParked(key, getItem())));
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive() && !locked() && accessories != null
                    && (live ? accessories.mayPlace(key, stack) : accessories.mayPlaceParked(key, stack));
        }

        @Override
        public int getMaxStackSize() {
            return live && accessories != null ? Math.max(1, accessories.limit(key)) : 1;
        }
    }

    public enum State {
        UNDEPLOYED, STORED, DEPLOYED, CONTROLLING
    }

    public record View(State state, @Nullable ResourceLocation dimension, @Nullable BlockPos position,
                       int parkedSelected, boolean curiosInstalled, List<Key> parkedKeys, List<Key> liveKeys,
                       @Nullable EntitySample appearance) {
        public boolean isLive(boolean clone) {
            return clone == (state == State.CONTROLLING);
        }

        public List<Key> keys(boolean clone) {
            return isLive(clone) ? liveKeys : parkedKeys;
        }

        private static View of(ServerPlayer player, PlayerCloneData data, @Nullable Access access) {
            PlayerCloneData.Body parked = data.parkedBody();
            List<Key> equipped = access == null ? List.of() : access.equippedKeys();
            var saved = new LinkedHashSet<Key>();
            if (parked != null) {
                if (access != null) {
                    saved.addAll(access.baseKeys());
                }
                for (int i = 0; i < parked.accessories().size(); i++) {
                    saved.add(Key.read(parked.accessories().getCompound(i)));
                }
            }
            State state = parked == null ? State.UNDEPLOYED : data.stored() ? State.STORED
                    : data.controllingClone() ? State.CONTROLLING : State.DEPLOYED;
            var position = switch (state) {
                case UNDEPLOYED, STORED -> null;
                case DEPLOYED -> parked.position();
                case CONTROLLING -> PlayerCloneData.Position.of(player);
            };
            return new View(state, position == null ? null : position.dimension().location(),
                    position == null ? null : position.blockPos(), parked == null ? 0 : parked.selectedSlot(),
                    access != null, List.copyOf(saved), equipped, data.appearance());
        }

        private static View read(RegistryFriendlyByteBuf buffer) {
            State state = buffer.readEnum(State.class);
            boolean hasPosition = buffer.readBoolean();
            ResourceLocation dimension = hasPosition ? buffer.readResourceLocation() : null;
            BlockPos pos = hasPosition ? buffer.readBlockPos() : null;
            int selected = buffer.readVarInt();
            boolean curios = buffer.readBoolean();
            return new View(state, dimension, pos, selected, curios,
                    buffer.readList(Key::read), buffer.readList(Key::read),
                    buffer.readBoolean() ? EntitySample.STREAM_CODEC.decode(buffer) : null);
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeEnum(state);
            buffer.writeBoolean(position != null);
            if (position != null && dimension != null) {
                buffer.writeResourceLocation(dimension);
                buffer.writeBlockPos(position);
            }
            buffer.writeVarInt(parkedSelected);
            buffer.writeBoolean(curiosInstalled);
            buffer.writeCollection(parkedKeys, (target, key) -> key.write(target));
            buffer.writeCollection(liveKeys, (target, key) -> key.write(target));
            buffer.writeBoolean(appearance != null);
            if (appearance != null) EntitySample.STREAM_CODEC.encode(buffer, appearance);
        }
    }
}
